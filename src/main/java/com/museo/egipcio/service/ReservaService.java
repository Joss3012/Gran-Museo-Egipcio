package com.museo.egipcio.service;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.museo.egipcio.dto.ActividadDTO;
import com.museo.egipcio.dto.ComprobanteReservaDTO;
import com.museo.egipcio.dto.DisponibilidadSalaDTO;
import com.museo.egipcio.dto.ReservaHistorialDTO;
import com.museo.egipcio.dto.SolicitudReservaDTO;
import com.museo.egipcio.model.AccionBitacora;
import com.museo.egipcio.model.EstadoReserva;
import com.museo.egipcio.model.ReservaSala;
import com.museo.egipcio.model.Rol;
import com.museo.egipcio.model.Sala;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.ReservaSalaRepository;
import com.museo.egipcio.repository.SalaRepository;
import com.museo.egipcio.repository.UsuarioRepository;

import jakarta.servlet.http.HttpServletRequest;

/** Reglas de negocio de la reserva simulada de salas. */
@Service
public class ReservaService {

    /** Estados que ocupan el horario. Las reservas RECHAZADAS lo liberan. */
    public static final Set<EstadoReserva> ESTADOS_QUE_OCUPAN = EnumSet.of(EstadoReserva.PENDIENTE, EstadoReserva.APROBADA);

    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final Locale ESPANOL = Locale.forLanguageTag("es");
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", ESPANOL);
    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy, HH:mm", ESPANOL);
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FORMATO_FECHA_CORTA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_TABLA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ReservaSalaRepository reservaRepository;
    private final SalaRepository salaRepository;
    private final UsuarioRepository usuarioRepository;
    private final BitacoraService bitacoraService;
    private final ReglasReserva reglas;
    private final Clock reloj;

    public ReservaService(
            ReservaSalaRepository reservaRepository,
            SalaRepository salaRepository,
            UsuarioRepository usuarioRepository,
            BitacoraService bitacoraService,
            ReglasReserva reglas,
            Clock reloj) {
        this.reservaRepository = reservaRepository;
        this.salaRepository = salaRepository;
        this.usuarioRepository = usuarioRepository;
        this.bitacoraService = bitacoraService;
        this.reglas = reglas;
        this.reloj = reloj;
    }

    public LocalDate hoy() {
        return LocalDate.now(reloj);
    }

    public LocalDate ultimoDiaReservable() {
        return hoy().plusDays(reglas.getHorizonteDias() - 1L);
    }

    /** Bloques de una hora entre apertura y cierre, marcados como DISPONIBLE, OCUPADO o PASADO. */
    @Transactional(readOnly = true)
    public Optional<DisponibilidadSalaDTO> disponibilidad(Long salaId, LocalDate fecha) {
        Optional<Sala> sala = salaRepository.findByIdAndActivoTrue(salaId);
        if (sala.isEmpty()) {
            return Optional.empty();
        }
        Sala s = sala.get();
        boolean fechaValida = !fecha.isBefore(hoy()) && !fecha.isAfter(ultimoDiaReservable());
        List<ReservaSala> ocupadas = fechaValida
                ? reservaRepository.findBySalaIdAndFechaEventoAndEstadoInOrderByHoraInicio(salaId, fecha, ESTADOS_QUE_OCUPAN)
                : List.of();

        List<DisponibilidadSalaDTO.Bloque> bloques = new ArrayList<>();
        for (LocalTime inicio = s.getHoraApertura(); inicio.isBefore(s.getHoraCierre()); inicio = inicio.plusHours(1)) {
            LocalTime fin = inicio.plusHours(1);
            if (fin.isAfter(s.getHoraCierre()) || fin.equals(LocalTime.MIDNIGHT)) {
                break;
            }
            LocalTime inicioBloque = inicio;
            String estado;
            if (!fechaValida || yaComenzo(fecha, inicioBloque)) {
                estado = "PASADO";
            } else if (ocupadas.stream().anyMatch(r ->
                    ReservaSala.seSuperponen(r.getHoraInicio(), r.getHoraFin(), inicioBloque, fin))) {
                estado = "OCUPADO";
            } else {
                estado = "DISPONIBLE";
            }
            bloques.add(new DisponibilidadSalaDTO.Bloque(inicio.format(FORMATO_HORA), fin.format(FORMATO_HORA),
                    "DISPONIBLE".equals(estado), estado));
        }
        return Optional.of(new DisponibilidadSalaDTO(salaId, fecha.toString(),
                s.getHoraApertura().format(FORMATO_HORA), s.getHoraCierre().format(FORMATO_HORA), bloques));
    }

    /** Total que calcularía el servidor (para mostrarlo validado antes de confirmar). */
    @Transactional(readOnly = true)
    public Optional<BigDecimal> cotizar(Long salaId, LocalTime inicio, LocalTime fin) {
        if (inicio == null || fin == null || !fin.isAfter(inicio)) {
            return Optional.empty();
        }
        return salaRepository.findByIdAndActivoTrue(salaId)
                .map(s -> ReservaSala.calcularTotal(s.getPrecioHora(), inicio, fin));
    }

    /**
     * Crea la solicitud en una sola transacción: si algo falla no queda nada
     * guardado (ni reserva ni evento de bitácora).
     *
     * @throws ReservaException con un mensaje apto para el cliente
     */
    @Transactional
    public String crearReserva(SolicitudReservaDTO solicitud, String correoUsuario,
            boolean tokenEmitidoEnSesion, HttpServletRequest request) {
        // 1-2. Cliente autenticado, con rol CLIENTE y no bloqueado (se relee de la base).
        Usuario usuario = usuarioRepository.findByCorreo(Usuario.normalizarCorreo(correoUsuario))
                .orElseThrow(() -> new ReservaException("Debes iniciar sesión para solicitar una reserva"));
        if (!Rol.CLIENTE.equals(usuario.getRol().getNombre())) {
            throw new ReservaException("Solo las cuentas de cliente pueden solicitar reservas");
        }
        if (usuario.isBloqueado()) {
            throw new ReservaException("Tu cuenta no se encuentra habilitada para solicitar reservas");
        }

        // 3. Validaciones que no dependen de otras reservas.
        validarFechaYHorario(solicitud);

        // 5. Bloqueo de la sala: las solicitudes simultáneas de la misma sala se atienden de una en una.
        Sala sala = salaRepository.bloquearPorId(solicitud.getSalaId())
                .filter(Sala::isActivo)
                .orElseThrow(() -> new ReservaException("La sala seleccionada no está disponible"));

        // 4. Token de operación (tras el bloqueo, para que dos envíos simultáneos no dupliquen).
        Optional<ReservaSala> existente = reservaRepository.findByTokenOperacion(solicitud.getTokenOperacion());
        if (existente.isPresent()) {
            return reenvioIdempotente(existente.get(), usuario, solicitud);
        }
        if (!tokenEmitidoEnSesion) {
            throw new ReservaException("La solicitud no es válida o ya expiró. Revisa los datos y vuelve a confirmar.");
        }

        // 6. Capacidad y horario de funcionamiento.
        if (solicitud.getNumeroAsistentes() > sala.getCapacidad()) {
            throw new ReservaException("El número de asistentes supera la capacidad de la sala");
        }
        if (solicitud.getHoraInicio().isBefore(sala.getHoraApertura()) || solicitud.getHoraFin().isAfter(sala.getHoraCierre())) {
            throw new ReservaException("El horario debe estar entre las " + sala.getHoraApertura().format(FORMATO_HORA)
                    + " y las " + sala.getHoraCierre().format(FORMATO_HORA));
        }

        // 7-8. Cruces de horario, consultados de nuevo con la sala bloqueada.
        long superpuestas = reservaRepository.contarSuperpuestas(sala.getId(), solicitud.getFechaEvento(),
                solicitud.getHoraInicio(), solicitud.getHoraFin(), ESTADOS_QUE_OCUPAN);
        if (superpuestas > 0) {
            throw new ReservaException("El horario seleccionado ya no se encuentra disponible");
        }

        // 9-14. Precio desde PostgreSQL, total con BigDecimal y estado PENDIENTE (en el constructor).
        ReservaSala reserva = new ReservaSala(generarCodigoUnico(), usuario, sala, solicitud.getFechaEvento(),
                solicitud.getHoraInicio(), solicitud.getHoraFin(), solicitud.getNumeroAsistentes(),
                solicitud.getTipoEvento(), solicitud.getMotivoEvento(), solicitud.getObservaciones(),
                solicitud.getTokenOperacion());
        // Si el precio cambió desde que el cliente vio el resumen, no se registra en silencio otro total.
        if (solicitud.getTotalEsperado() != null && reserva.getTotal().compareTo(solicitud.getTotalEsperado()) != 0) {
            throw new ReservaException("El precio de la sala cambió. El nuevo total es USD " + reserva.getTotal()
                    + ". Revisa el resumen y vuelve a confirmar.");
        }
        reservaRepository.saveAndFlush(reserva);

        // 17. Bitácora en la misma transacción (sin el texto de motivo ni observaciones).
        bitacoraService.registrar(usuario, AccionBitacora.RESERVA_SALA_REGISTRADA,
                "Reserva " + reserva.getCodigo() + " registrada para la " + sala.getNombre() + " el "
                        + reserva.getFechaEvento() + " de " + reserva.getHoraInicio().format(FORMATO_HORA) + " a "
                        + reserva.getHoraFin().format(FORMATO_HORA) + " (" + reserva.getNumeroAsistentes()
                        + " asistentes, total USD " + reserva.getTotal() + ") con estado " + reserva.getEstado(),
                request);
        return reserva.getCodigo();
    }

    /** Comprobante solo para su propietario; si no lo es, se responde como si no existiera. */
    @Transactional(readOnly = true)
    public ComprobanteReservaDTO obtenerComprobante(String codigo, String correoUsuario) {
        String correo = Usuario.normalizarCorreo(correoUsuario);
        return aComprobante(reservaRepository.findByCodigo(codigo)
                .filter(reserva -> reserva.getUsuario().getCorreo().equals(correo))
                .orElseThrow(ReservaNoEncontradaException::new));
    }

    /** Detalle de solo lectura para el histórico general del EMPLEADO (cualquier cliente). */
    @Transactional(readOnly = true)
    public ComprobanteReservaDTO obtenerComprobanteGeneral(String codigo) {
        return aComprobante(reservaRepository.findByCodigo(codigo).orElseThrow(ReservaNoEncontradaException::new));
    }

    private ComprobanteReservaDTO aComprobante(ReservaSala r) {
        return new ComprobanteReservaDTO(r.getCodigo(), r.getUsuario().getNombreCompleto(), r.getSala().getNombre(),
                FORMATO_FECHA.format(r.getFechaEvento()), r.getHoraInicio().format(FORMATO_HORA),
                r.getHoraFin().format(FORMATO_HORA), r.getHoras(), r.getNumeroAsistentes(),
                r.getTipoEvento().getEtiqueta(), r.getMotivoEvento(), r.getObservaciones(), r.getPrecioHora(),
                r.getTotal(), FORMATO_FECHA_HORA.format(r.getFechaSolicitud().atZone(reloj.getZone())), r.getEstado(),
                r.getObservacionRevision(),
                r.getRevisadoPor() == null ? null : r.getRevisadoPor().getNombreCompleto(),
                r.getFechaRevision() == null ? null
                        : FORMATO_FECHA_HORA.format(r.getFechaRevision().atZone(reloj.getZone())),
                r.getSala().getCapacidad());
    }

    // ---------- Consultas del panel del cliente (siempre filtradas por el propietario) ----------

    /** Histórico paginado del cliente (más recientes primero). El propietario siempre forma parte de la consulta. */
    @Transactional(readOnly = true)
    public Page<ReservaHistorialDTO> historial(Long usuarioId, Collection<EstadoReserva> estados,
            Instant desde, Instant hasta, int pagina, int tamanoPagina) {
        PageRequest solicitud = PageRequest.of(pagina, tamanoPagina, Sort.by(Sort.Direction.DESC, "fechaSolicitud"));
        return reservaRepository.buscarHistorial(usuarioId, estados, desde, hasta, solicitud).map(this::aHistorial);
    }

    /** Cantidad de reservas del cliente por estado, calculada con un GROUP BY. */
    @Transactional(readOnly = true)
    public Map<EstadoReserva, Long> conteoPorEstado(Long usuarioId) {
        Map<EstadoReserva, Long> conteo = new EnumMap<>(EstadoReserva.class);
        for (Object[] fila : reservaRepository.contarPorEstado(usuarioId)) {
            conteo.put((EstadoReserva) fila[0], ((Number) fila[1]).longValue());
        }
        return conteo;
    }

    /** Últimas cinco solicitudes del cliente como elementos de actividad. */
    @Transactional(readOnly = true)
    public List<ActividadDTO> actividadReciente(Long usuarioId) {
        return reservaRepository.findTop5ByUsuarioIdOrderByFechaSolicitudDesc(usuarioId).stream()
                .map(r -> new ActividadDTO("Reserva de sala", r.getCodigo(),
                        FORMATO_TABLA.format(r.getFechaSolicitud().atZone(reloj.getZone())),
                        r.getSala().getNombre() + " · " + FORMATO_FECHA_CORTA.format(r.getFechaEvento()) + ", "
                                + r.getHoraInicio().format(FORMATO_HORA) + "-" + r.getHoraFin().format(FORMATO_HORA),
                        r.getEstado().name(), "/cliente/reservas/" + r.getCodigo(), r.getFechaSolicitud()))
                .toList();
    }

    /** Próximas reservas APROBADAS (las pendientes o rechazadas no son eventos confirmados). */
    @Transactional(readOnly = true)
    public List<ReservaHistorialDTO> proximasReservas(Long usuarioId, int limite) {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        return reservaRepository.proximasReservas(usuarioId, EstadoReserva.APROBADA, ahora.toLocalDate(),
                ahora.toLocalTime(), PageRequest.of(0, limite)).stream().map(this::aHistorial).toList();
    }

    private ReservaHistorialDTO aHistorial(ReservaSala r) {
        return new ReservaHistorialDTO(r.getCodigo(), r.getSala().getNombre(),
                FORMATO_TABLA.format(r.getFechaSolicitud().atZone(reloj.getZone())),
                FORMATO_FECHA_CORTA.format(r.getFechaEvento()), r.getHoraInicio().format(FORMATO_HORA),
                r.getHoraFin().format(FORMATO_HORA), r.getNumeroAsistentes(), r.getTotal(), r.getEstado());
    }

    private void validarFechaYHorario(SolicitudReservaDTO s) {
        LocalDate fecha = s.getFechaEvento();
        if (fecha.isBefore(hoy()) || fecha.isAfter(ultimoDiaReservable())) {
            throw new ReservaException("Selecciona una fecha válida (hasta " + reglas.getHorizonteDias() + " días de anticipación)");
        }
        LocalTime inicio = s.getHoraInicio();
        LocalTime fin = s.getHoraFin();
        if (inicio.getMinute() != 0 || fin.getMinute() != 0 || inicio.getSecond() != 0 || fin.getSecond() != 0) {
            throw new ReservaException("Los horarios deben comenzar y terminar en punto (bloques de una hora)");
        }
        if (!fin.isAfter(inicio)) {
            throw new ReservaException("La hora de finalización debe ser posterior a la hora de inicio");
        }
        long horas = ReservaSala.horasEntre(inicio, fin);
        if (horas < reglas.getDuracionMinimaHoras()) {
            throw new ReservaException("La duración mínima de una reserva es de " + reglas.getDuracionMinimaHoras() + " hora(s)");
        }
        if (horas > reglas.getDuracionMaximaHoras()) {
            throw new ReservaException("La duración máxima de una reserva es de " + reglas.getDuracionMaximaHoras() + " horas");
        }
        if (yaComenzo(fecha, inicio)) {
            throw new ReservaException("El horario seleccionado ya comenzó. Elige un horario posterior.");
        }
    }

    private boolean yaComenzo(LocalDate fecha, LocalTime inicio) {
        return !LocalDateTime.of(fecha, inicio).isAfter(LocalDateTime.now(reloj));
    }

    /** Mismo token: si es la misma solicitud del mismo cliente se devuelve; si no, se rechaza. */
    private static String reenvioIdempotente(ReservaSala r, Usuario usuario, SolicitudReservaDTO s) {
        boolean misma = r.getUsuario().getId().equals(usuario.getId())
                && r.getSala().getId().equals(s.getSalaId())
                && r.getFechaEvento().equals(s.getFechaEvento())
                && r.getHoraInicio().equals(s.getHoraInicio())
                && r.getHoraFin().equals(s.getHoraFin())
                && r.getNumeroAsistentes() == s.getNumeroAsistentes()
                && r.getTipoEvento() == s.getTipoEvento()
                && Objects.equals(r.getMotivoEvento(), s.getMotivoEvento());
        if (!misma) {
            throw new ReservaException("La solicitud no es válida. Revisa los datos y vuelve a confirmar.");
        }
        return r.getCodigo();
    }

    /** Formato GME-RES-XXXXXXXX con 32 bits aleatorios; se reintenta ante una colisión. */
    private String generarCodigoUnico() {
        for (int intento = 0; intento < 5; intento++) {
            byte[] bytes = new byte[4];
            ALEATORIO.nextBytes(bytes);
            String codigo = "GME-RES-" + HexFormat.of().withUpperCase().formatHex(bytes);
            if (!reservaRepository.existsByCodigo(codigo)) {
                return codigo;
            }
        }
        throw new IllegalStateException("No se pudo generar un código de reserva único");
    }

    /** Error de negocio con un mensaje apto para el cliente. */
    public static class ReservaException extends RuntimeException {
        public ReservaException(String mensaje) {
            super(mensaje);
        }
    }

    /** La reserva no existe o pertenece a otro usuario (se trata igual para no revelar nada). */
    public static class ReservaNoEncontradaException extends RuntimeException {
        public ReservaNoEncontradaException() {
            super("Reserva no encontrada");
        }
    }
}
