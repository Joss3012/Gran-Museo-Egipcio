package com.museo.egipcio.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.museo.egipcio.model.AccionBitacora;
import com.museo.egipcio.model.HorarioVisita;
import com.museo.egipcio.model.ReservaSala;
import com.museo.egipcio.model.Sala;
import com.museo.egipcio.model.TipoEntrada;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.DetalleCompraRepository;
import com.museo.egipcio.repository.HorarioVisitaRepository;
import com.museo.egipcio.repository.ReservaSalaRepository;
import com.museo.egipcio.repository.SalaRepository;
import com.museo.egipcio.repository.TipoEntradaRepository;
import com.museo.egipcio.service.GestionContenidosService.NoEncontradoException;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Gestión de salas, tipos de entrada y horarios de visita por el EMPLEADO.
 *
 * Regla general: un cambio nunca puede invalidar compras o reservas existentes.
 * Por eso salas y horarios se modifican bloqueando su fila (el mismo bloqueo que
 * usan las compras y reservas): una compra o reserva simultánea espera su turno.
 * Precios: compras y reservas guardan su propio precio histórico, así que un
 * cambio de precio solo afecta a operaciones nuevas.
 */
@Service
public class GestionOperacionesService {

    public static final int MAX_DIAS_GENERACION = 30;
    public static final int TAMANO_PAGINA = 10;
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final SalaRepository salaRepository;
    private final ReservaSalaRepository reservaRepository;
    private final TipoEntradaRepository tipoEntradaRepository;
    private final HorarioVisitaRepository horarioRepository;
    private final DetalleCompraRepository detalleRepository;
    private final RecursosMultimedia recursos;
    private final EmpleadoService empleadoService;
    private final BitacoraService bitacoraService;
    private final Clock reloj;

    public GestionOperacionesService(SalaRepository salaRepository, ReservaSalaRepository reservaRepository,
            TipoEntradaRepository tipoEntradaRepository, HorarioVisitaRepository horarioRepository,
            DetalleCompraRepository detalleRepository, RecursosMultimedia recursos,
            EmpleadoService empleadoService, BitacoraService bitacoraService, Clock reloj) {
        this.salaRepository = salaRepository;
        this.reservaRepository = reservaRepository;
        this.tipoEntradaRepository = tipoEntradaRepository;
        this.horarioRepository = horarioRepository;
        this.detalleRepository = detalleRepository;
        this.recursos = recursos;
        this.empleadoService = empleadoService;
        this.bitacoraService = bitacoraService;
        this.reloj = reloj;
    }

    // =====================================================================
    // Salas
    // =====================================================================

    @Transactional(readOnly = true)
    public List<Sala> listarSalas() {
        return salaRepository.findAllByOrderByNombreAsc();
    }

    @Transactional(readOnly = true)
    public Sala sala(Long id) {
        return salaRepository.findById(id).orElseThrow(NoEncontradoException::new);
    }

    @Transactional
    public Sala guardarSala(Long id, Sala datos, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        String nombre = datos.getNombre().strip();
        if (!datos.getHoraCierre().isAfter(datos.getHoraApertura())) {
            throw new ReglaNegocioException("La hora de cierre debe ser posterior a la de apertura.");
        }
        if (datos.getRutaImagen() != null && !recursos.esImagenPermitida(datos.getRutaImagen())) {
            throw new ReglaNegocioException("Selecciona una imagen de la lista de recursos disponibles.");
        }
        if (datos.getRutaImagen() != null && datos.getTextoAlternativo() == null) {
            throw new ReglaNegocioException("Si eliges una imagen, escribe también su texto alternativo.");
        }
        boolean nombreRepetido = id == null ? salaRepository.existsByNombreIgnoreCase(nombre)
                : salaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id);
        if (nombreRepetido) {
            throw new ReglaNegocioException("Ya existe una sala con ese nombre.");
        }

        Sala sala;
        if (id == null) {
            sala = new Sala();
        } else {
            // Bloqueo de la sala: una reserva simultánea espera a que termine este cambio.
            sala = salaRepository.bloquearPorId(id).orElseThrow(NoEncontradoException::new);
            validarCambiosCompatibles(sala, datos);
        }
        Cambios cambios = new Cambios()
                .valor("nombre", sala.getNombre(), nombre)
                .valor("capacidad", sala.getCapacidad(), datos.getCapacidad())
                .valor("precio por hora", sala.getPrecioHora(), datos.getPrecioHora())
                .valor("apertura", sala.getHoraApertura(), datos.getHoraApertura())
                .valor("cierre", sala.getHoraCierre(), datos.getHoraCierre())
                .texto("descripción", sala.getDescripcion(), datos.getDescripcion())
                .texto("equipamiento", sala.getEquipamiento(), datos.getEquipamiento())
                .texto("imagen", sala.getRutaImagen(), datos.getRutaImagen());
        sala.setNombre(nombre);
        sala.setDescripcion(datos.getDescripcion().strip());
        sala.setCapacidad(datos.getCapacidad());
        sala.setPrecioHora(datos.getPrecioHora());
        sala.setEquipamiento(datos.getEquipamiento());
        sala.setRutaImagen(datos.getRutaImagen());
        sala.setTextoAlternativo(datos.getTextoAlternativo());
        sala.setHoraApertura(datos.getHoraApertura());
        sala.setHoraCierre(datos.getHoraCierre());
        salaRepository.save(sala);

        if (id == null) {
            registrar(empleado, AccionBitacora.SALA_CREADA, "Sala ID " + sala.getId() + " creada: \"" + nombre
                    + "\", capacidad " + sala.getCapacidad() + ", USD " + sala.getPrecioHora() + " por hora", request);
        } else {
            registrar(empleado, AccionBitacora.SALA_ACTUALIZADA,
                    "Sala ID " + id + " actualizada: " + cambios.resumen(), request);
        }
        return sala;
    }

    /**
     * Una reserva futura PENDIENTE o APROBADA no puede quedar con más asistentes que
     * la nueva capacidad ni fuera del nuevo horario de funcionamiento.
     */
    private void validarCambiosCompatibles(Sala sala, Sala datos) {
        for (ReservaSala reserva : reservasActivasFuturas(sala.getId())) {
            if (reserva.getNumeroAsistentes() > datos.getCapacidad()) {
                throw new ReglaNegocioException("No se puede reducir la capacidad a " + datos.getCapacidad()
                        + ": la reserva " + reserva.getCodigo() + " tiene " + reserva.getNumeroAsistentes() + " asistentes.");
            }
            if (reserva.getHoraInicio().isBefore(datos.getHoraApertura())
                    || reserva.getHoraFin().isAfter(datos.getHoraCierre())) {
                throw new ReglaNegocioException("El nuevo horario deja fuera a la reserva " + reserva.getCodigo()
                        + " (" + reserva.getFechaEvento() + ", " + reserva.getHoraInicio() + "-" + reserva.getHoraFin() + ").");
            }
        }
    }

    @Transactional
    public void cambiarEstadoSala(Long id, boolean activo, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        Sala sala = salaRepository.bloquearPorId(id).orElseThrow(NoEncontradoException::new);
        if (!activo) {
            int pendientes = reservasActivasFuturas(id).size();
            if (pendientes > 0) {
                throw new ReglaNegocioException("No se puede desactivar la sala: tiene " + pendientes
                        + " reserva(s) futura(s) pendiente(s) o aprobada(s).");
            }
        }
        sala.setActivo(activo);
        registrar(empleado, activo ? AccionBitacora.SALA_ACTIVADA : AccionBitacora.SALA_DESACTIVADA,
                "Sala ID " + id + (activo ? " activada" : " desactivada") + ": \"" + sala.getNombre() + "\"", request);
    }

    private List<ReservaSala> reservasActivasFuturas(Long salaId) {
        return reservaRepository.findBySalaIdAndFechaEventoGreaterThanEqualAndEstadoIn(
                salaId, LocalDate.now(reloj), ReservaService.ESTADOS_QUE_OCUPAN);
    }

    // =====================================================================
    // Tipos de entrada
    // =====================================================================

    @Transactional(readOnly = true)
    public List<TipoEntrada> listarTipos() {
        return tipoEntradaRepository.findAllByOrderByNombreAsc();
    }

    @Transactional(readOnly = true)
    public TipoEntrada tipo(Long id) {
        return tipoEntradaRepository.findById(id).orElseThrow(NoEncontradoException::new);
    }

    @Transactional
    public TipoEntrada guardarTipo(Long id, TipoEntrada datos, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        String nombre = datos.getNombre().strip();
        boolean nombreRepetido = id == null ? tipoEntradaRepository.existsByNombreIgnoreCase(nombre)
                : tipoEntradaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id);
        if (nombreRepetido) {
            throw new ReglaNegocioException("Ya existe un tipo de entrada con ese nombre.");
        }
        TipoEntrada tipo = id == null ? new TipoEntrada() : tipo(id);
        Cambios cambios = new Cambios()
                .valor("nombre", tipo.getNombre(), nombre)
                .valor("precio", tipo.getPrecio(), datos.getPrecio())
                .texto("descripción", tipo.getDescripcion(), datos.getDescripcion());
        tipo.setNombre(nombre);
        tipo.setDescripcion(datos.getDescripcion());
        // Solo afecta a compras nuevas: DetalleCompra guarda el precio unitario histórico.
        tipo.setPrecio(datos.getPrecio());
        tipoEntradaRepository.save(tipo);

        if (id == null) {
            registrar(empleado, AccionBitacora.TIPO_ENTRADA_CREADO, "Tipo de entrada ID " + tipo.getId()
                    + " creado: \"" + nombre + "\", precio " + tipo.getPrecio(), request);
        } else {
            registrar(empleado, AccionBitacora.TIPO_ENTRADA_ACTUALIZADO,
                    "Tipo de entrada ID " + id + " actualizado: " + cambios.resumen(), request);
        }
        return tipo;
    }

    @Transactional
    public void cambiarEstadoTipo(Long id, boolean activo, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        TipoEntrada tipo = tipo(id);
        tipo.setActivo(activo);
        registrar(empleado, activo ? AccionBitacora.TIPO_ENTRADA_ACTIVADO : AccionBitacora.TIPO_ENTRADA_DESACTIVADO,
                "Tipo de entrada ID " + id + (activo ? " activado" : " desactivado") + ": \"" + tipo.getNombre() + "\"",
                request);
    }

    // =====================================================================
    // Horarios de visita
    // =====================================================================

    /** Fila del listado de horarios con sus cupos calculados (no hay contadores guardados). */
    public record HorarioFila(Long id, LocalDate fecha, String hora, int capacidad, long ocupados, long disponibles,
            boolean activo, boolean pasado) {
    }

    /** Listado paginado; estado: "activos", "inactivos" o vacío (todos). */
    @Transactional(readOnly = true)
    public Page<HorarioFila> buscarHorarios(LocalDate desde, LocalDate hasta, String estado, int pagina) {
        LocalDate inicio = desde != null ? desde : LocalDate.now(reloj);
        LocalDate fin = hasta != null ? hasta : inicio.plusYears(1);
        Set<Boolean> estados = "activos".equals(estado) ? Set.of(true)
                : "inactivos".equals(estado) ? Set.of(false) : Set.of(true, false);
        Page<HorarioVisita> horarios = horarioRepository.buscar(inicio, fin, estados,
                PageRequest.of(Math.max(pagina, 0), TAMANO_PAGINA));

        Map<Long, Long> ocupados = new HashMap<>();
        if (!horarios.isEmpty()) {
            List<Long> ids = horarios.getContent().stream().map(HorarioVisita::getId).toList();
            for (Object[] fila : detalleRepository.sumarEntradasOcupadasPorHorario(ids, HorarioVisitaService.ESTADOS_QUE_OCUPAN)) {
                ocupados.put((Long) fila[0], ((Number) fila[1]).longValue());
            }
        }
        return horarios.map(h -> {
            long usados = ocupados.getOrDefault(h.getId(), 0L);
            return new HorarioFila(h.getId(), h.getFecha(), h.getHora().format(FORMATO_HORA), h.getCapacidad(), usados,
                    Math.max(0, h.getCapacidad() - usados), h.isActivo(), yaPaso(h.getFecha(), h.getHora()));
        });
    }

    @Transactional
    public void crearHorario(LocalDate fecha, LocalTime hora, int capacidad, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        if (fecha == null || hora == null) {
            throw new ReglaNegocioException("Indica la fecha y la hora.");
        }
        validarCapacidad(capacidad);
        if (yaPaso(fecha, hora)) {
            throw new ReglaNegocioException("No se pueden crear horarios en fechas u horas ya transcurridas.");
        }
        if (horarioRepository.existsByFechaAndHora(fecha, hora)) {
            throw new ReglaNegocioException("Ya existe un horario para esa fecha y hora.");
        }
        HorarioVisita horario = horarioRepository.save(new HorarioVisita(fecha, hora, capacidad));
        registrar(empleado, AccionBitacora.HORARIO_CREADO, "Horario ID " + horario.getId() + " creado: " + fecha
                + " " + hora.format(FORMATO_HORA) + ", capacidad " + capacidad, request);
    }

    /** Solo se cambia la capacidad (la fecha y la hora de un horario no se editan). */
    @Transactional
    public void actualizarCapacidad(Long id, int capacidad, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        validarCapacidad(capacidad);
        // Mismo bloqueo que CompraService: una compra simultánea espera su turno.
        HorarioVisita horario = horarioRepository.bloquearPorId(id).orElseThrow(NoEncontradoException::new);
        long ocupados = detalleRepository.sumarEntradasOcupadas(id, HorarioVisitaService.ESTADOS_QUE_OCUPAN);
        if (capacidad < ocupados) {
            throw new ReglaNegocioException("No se puede reducir la capacidad a " + capacidad + ": ya hay "
                    + ocupados + " entradas ocupadas (pendientes o aprobadas).");
        }
        int anterior = horario.getCapacidad();
        horario.setCapacidad(capacidad);
        registrar(empleado, AccionBitacora.HORARIO_ACTUALIZADO, "Horario ID " + id + " actualizado: capacidad "
                + anterior + " → " + capacidad, request);
    }

    @Transactional
    public void cambiarEstadoHorario(Long id, boolean activo, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        HorarioVisita horario = horarioRepository.bloquearPorId(id).orElseThrow(NoEncontradoException::new);
        if (!activo && !yaPaso(horario.getFecha(), horario.getHora())
                && detalleRepository.sumarEntradasOcupadas(id, HorarioVisitaService.ESTADOS_QUE_OCUPAN) > 0) {
            throw new ReglaNegocioException("No se puede desactivar: el horario tiene compras pendientes o aprobadas.");
        }
        horario.setActivo(activo);
        registrar(empleado, activo ? AccionBitacora.HORARIO_ACTIVADO : AccionBitacora.HORARIO_DESACTIVADO,
                "Horario ID " + id + " (" + horario.getFecha() + " " + horario.getHora().format(FORMATO_HORA) + ")"
                        + (activo ? " activado" : " desactivado"), request);
    }

    /**
     * Crea los horarios que falten en un rango (máximo 30 días). No duplica, no
     * cambia capacidades existentes ni reactiva horarios desactivados. Se registra
     * UN evento con el rango, las horas pedidas y cuántos se crearon realmente.
     *
     * @return cantidad de horarios creados
     */
    @Transactional
    public int generarHorarios(LocalDate desde, LocalDate hasta, List<LocalTime> horas, int capacidad, String correo,
            HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        if (desde == null || hasta == null || horas == null || horas.isEmpty()) {
            throw new ReglaNegocioException("Indica el rango de fechas y al menos una hora.");
        }
        if (hasta.isBefore(desde)) {
            throw new ReglaNegocioException("La fecha final no puede ser anterior a la inicial.");
        }
        if (ChronoUnit.DAYS.between(desde, hasta) + 1 > MAX_DIAS_GENERACION) {
            throw new ReglaNegocioException("Puedes generar como máximo " + MAX_DIAS_GENERACION + " días por operación.");
        }
        validarCapacidad(capacidad);

        int creados = 0;
        for (LocalDate fecha = desde; !fecha.isAfter(hasta); fecha = fecha.plusDays(1)) {
            for (LocalTime hora : horas) {
                if (!yaPaso(fecha, hora) && !horarioRepository.existsByFechaAndHora(fecha, hora)) {
                    horarioRepository.save(new HorarioVisita(fecha, hora, capacidad));
                    creados++;
                }
            }
        }
        registrar(empleado, AccionBitacora.HORARIOS_GENERADOS, "Horarios generados del " + desde + " al " + hasta
                + " a las " + horas.stream().map(h -> h.format(FORMATO_HORA)).toList() + ", capacidad " + capacidad
                + ": " + creados + " creados", request);
        return creados;
    }

    private static void validarCapacidad(int capacidad) {
        if (capacidad <= 0 || capacidad > 10_000) {
            throw new ReglaNegocioException("La capacidad debe ser un número entre 1 y 10000.");
        }
    }

    private boolean yaPaso(LocalDate fecha, LocalTime hora) {
        return !LocalDateTime.of(fecha, hora).isAfter(LocalDateTime.now(reloj));
    }

    private void registrar(Usuario empleado, AccionBitacora accion, String detalle, HttpServletRequest request) {
        bitacoraService.registrar(empleado, accion, detalle, request);
    }
}
