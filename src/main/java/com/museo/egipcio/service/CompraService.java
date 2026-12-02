package com.museo.egipcio.service;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.museo.egipcio.dto.ActividadDTO;
import com.museo.egipcio.dto.CompraHistorialDTO;
import com.museo.egipcio.dto.ComprobanteDTO;
import com.museo.egipcio.dto.EntradaSeleccionadaDTO;
import com.museo.egipcio.dto.SolicitudCompraDTO;
import com.museo.egipcio.model.AccionBitacora;
import com.museo.egipcio.model.Compra;
import com.museo.egipcio.model.DetalleCompra;
import com.museo.egipcio.model.EstadoCompra;
import com.museo.egipcio.model.HorarioVisita;
import com.museo.egipcio.model.Rol;
import com.museo.egipcio.model.TipoEntrada;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.CompraRepository;
import com.museo.egipcio.repository.DetalleCompraRepository;
import com.museo.egipcio.repository.HorarioVisitaRepository;
import com.museo.egipcio.repository.TipoEntradaRepository;
import com.museo.egipcio.repository.UsuarioRepository;

import jakarta.servlet.http.HttpServletRequest;

/** Reglas de negocio de la compra simulada de tickets. */
@Service
public class CompraService {

    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final Locale ESPANOL = Locale.forLanguageTag("es");
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", ESPANOL);
    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy, HH:mm", ESPANOL);
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FORMATO_FECHA_CORTA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_TABLA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final CompraRepository compraRepository;
    private final DetalleCompraRepository detalleCompraRepository;
    private final HorarioVisitaRepository horarioRepository;
    private final TipoEntradaRepository tipoEntradaRepository;
    private final UsuarioRepository usuarioRepository;
    private final HorarioVisitaService horarioVisitaService;
    private final BitacoraService bitacoraService;
    private final Clock reloj;
    private final int maximoEntradas;

    public CompraService(
            CompraRepository compraRepository,
            DetalleCompraRepository detalleCompraRepository,
            HorarioVisitaRepository horarioRepository,
            TipoEntradaRepository tipoEntradaRepository,
            UsuarioRepository usuarioRepository,
            HorarioVisitaService horarioVisitaService,
            BitacoraService bitacoraService,
            Clock reloj,
            @Value("${museo.tickets.max-entradas:10}") int maximoEntradas) {
        this.compraRepository = compraRepository;
        this.detalleCompraRepository = detalleCompraRepository;
        this.horarioRepository = horarioRepository;
        this.tipoEntradaRepository = tipoEntradaRepository;
        this.usuarioRepository = usuarioRepository;
        this.horarioVisitaService = horarioVisitaService;
        this.bitacoraService = bitacoraService;
        this.reloj = reloj;
        this.maximoEntradas = maximoEntradas;
    }

    public int getMaximoEntradas() {
        return maximoEntradas;
    }

    @Transactional(readOnly = true)
    public List<TipoEntrada> tiposDeEntradaActivos() {
        return tipoEntradaRepository.findByActivoTrueOrderByPrecioDesc();
    }

    /**
     * Crea la compra en una sola transacción: si algo falla, no queda nada guardado
     * (ni compra, ni detalles, ni evento de bitácora).
     *
     * @param tokenEmitidoEnSesion si el servidor entregó este token a la sesión actual
     * @return el código de la compra (nueva o, si es un reenvío idéntico, la ya existente)
     * @throws CompraException con un mensaje apto para mostrar al cliente
     */
    @Transactional
    public String crearCompra(SolicitudCompraDTO solicitud, String correoUsuario,
            boolean tokenEmitidoEnSesion, HttpServletRequest request) {
        // 1-3. Usuario autenticado, rol CLIENTE y cuenta no bloqueada (se relee de la base).
        Usuario usuario = usuarioRepository.findByCorreo(Usuario.normalizarCorreo(correoUsuario))
                .orElseThrow(() -> new CompraException("Debes iniciar sesión para confirmar tu compra"));
        if (!Rol.CLIENTE.equals(usuario.getRol().getNombre())) {
            throw new CompraException("Solo las cuentas de cliente pueden comprar tickets");
        }
        if (usuario.isBloqueado()) {
            throw new CompraException("Tu cuenta no se encuentra habilitada para realizar compras");
        }

        // 4. Validación de la selección.
        Map<Long, Integer> cantidades = validarEntradas(solicitud.getEntradas());

        // 5. Bloqueo del horario: las compras simultáneas del mismo horario se atienden de una en una.
        HorarioVisita horario = horarioRepository.bloquearPorId(solicitud.getHorarioId())
                .filter(HorarioVisita::isActivo)
                .orElseThrow(() -> new CompraException("El horario seleccionado no está disponible"));

        // 6. Token de operación (comprobado tras el bloqueo para que dos envíos simultáneos no dupliquen).
        Optional<Compra> existente = compraRepository.findByTokenOperacion(solicitud.getTokenOperacion());
        if (existente.isPresent()) {
            return reenvioIdempotente(existente.get(), usuario, horario, cantidades);
        }
        if (!tokenEmitidoEnSesion) {
            throw new CompraException("La solicitud no es válida o ya expiró. Revisa tu selección y vuelve a confirmar.");
        }

        if (horarioVisitaService.yaPaso(horario)) {
            throw new CompraException("El horario seleccionado ya no está disponible");
        }

        // 7. Cupos con la fórmula única del sistema.
        int solicitadas = cantidades.values().stream().mapToInt(Integer::intValue).sum();
        if (solicitadas > horarioVisitaService.cuposDisponibles(horario)) {
            throw new CompraException("El horario seleccionado ya no tiene suficientes cupos");
        }

        // 8. Tipos y precios oficiales desde PostgreSQL (nunca desde el navegador).
        Map<Long, TipoEntrada> tipos = tipoEntradaRepository.findAllById(cantidades.keySet()).stream()
                .collect(Collectors.toMap(TipoEntrada::getId, Function.identity()));
        for (Long id : cantidades.keySet()) {
            TipoEntrada tipo = tipos.get(id);
            if (tipo == null || !tipo.isActivo()) {
                throw new CompraException("El tipo de entrada ya no se encuentra disponible");
            }
        }

        // 9-12. Compra PENDIENTE con detalles; subtotales y total con BigDecimal en el servidor.
        Compra compra = new Compra(generarCodigoUnico(), usuario, horario, solicitud.getTokenOperacion());
        cantidades.forEach((id, cantidad) -> compra.agregarDetalle(tipos.get(id), cantidad));
        // Si un empleado cambió un precio después de que el cliente vio el resumen, se pide confirmar de nuevo.
        if (solicitud.getTotalEsperado() != null && compra.getTotal().compareTo(solicitud.getTotalEsperado()) != 0) {
            throw new CompraException("Los precios cambiaron desde que preparaste tu selección. Revisa el nuevo total y confirma otra vez.");
        }
        compraRepository.saveAndFlush(compra);

        // 13. Bitácora en la misma transacción (BitacoraService usa propagación REQUIRED).
        bitacoraService.registrar(usuario, AccionBitacora.COMPRA_TICKET_REGISTRADA,
                "Compra " + compra.getCodigo() + " registrada con " + compra.getCantidadTotal()
                        + " entradas, total USD " + compra.getTotal() + " y estado " + compra.getEstado(),
                request);
        return compra.getCodigo();
    }

    /** Comprobante solo para su propietario; si no lo es, se responde como si no existiera. */
    @Transactional(readOnly = true)
    public ComprobanteDTO obtenerComprobante(String codigo, String correoUsuario) {
        return aComprobante(compraPropia(codigo, correoUsuario));
    }

    /**
     * Detalle de solo lectura para el histórico general del EMPLEADO (cualquier cliente).
     * Solo se usa desde /empleado/**; las rutas del cliente siguen exigiendo propiedad.
     */
    @Transactional(readOnly = true)
    public ComprobanteDTO obtenerComprobanteGeneral(String codigo) {
        return aComprobante(compraRepository.findByCodigo(codigo).orElseThrow(CompraNoEncontradaException::new));
    }

    private ComprobanteDTO aComprobante(Compra compra) {
        List<ComprobanteDTO.Linea> lineas = compra.getDetalles().stream()
                .map(d -> new ComprobanteDTO.Linea(d.getTipoEntrada().getNombre(), d.getCantidad(),
                        d.getPrecioUnitario(), d.getSubtotal()))
                .toList();
        return new ComprobanteDTO(
                compra.getCodigo(),
                compra.getUsuario().getNombreCompleto(),
                FORMATO_FECHA_HORA.format(compra.getFechaCompra().atZone(reloj.getZone())),
                FORMATO_FECHA.format(compra.getHorario().getFecha()),
                compra.getHorario().getHora().format(FORMATO_HORA),
                compra.getEstado(),
                lineas,
                compra.getCantidadTotal(),
                compra.getTotal(),
                compra.getObservacionRevision(),
                compra.getRevisadoPor() == null ? null : compra.getRevisadoPor().getNombreCompleto(),
                compra.getFechaRevision() == null ? null
                        : FORMATO_FECHA_HORA.format(compra.getFechaRevision().atZone(reloj.getZone())));
    }

    /** Comprueba la propiedad y devuelve el código (para el endpoint del QR). */
    @Transactional(readOnly = true)
    public String codigoPropio(String codigo, String correoUsuario) {
        return compraPropia(codigo, correoUsuario).getCodigo();
    }

    // ---------- Consultas del panel del cliente (siempre filtradas por el propietario) ----------

    /** Histórico paginado del cliente (más recientes primero). El propietario siempre forma parte de la consulta. */
    @Transactional(readOnly = true)
    public Page<CompraHistorialDTO> historial(Long usuarioId, Collection<EstadoCompra> estados,
            Instant desde, Instant hasta, int pagina, int tamanoPagina) {
        PageRequest solicitud = PageRequest.of(pagina, tamanoPagina, Sort.by(Sort.Direction.DESC, "fechaCompra"));
        Page<Compra> compras = compraRepository.buscarHistorial(usuarioId, estados, desde, hasta, solicitud);
        Map<Long, Integer> entradas = entradasPorCompra(compras.getContent());
        return compras.map(c -> aHistorial(c, entradas));
    }

    /** Cantidad de compras del cliente por estado, calculada con un GROUP BY. */
    @Transactional(readOnly = true)
    public Map<EstadoCompra, Long> conteoPorEstado(Long usuarioId) {
        Map<EstadoCompra, Long> conteo = new EnumMap<>(EstadoCompra.class);
        for (Object[] fila : compraRepository.contarPorEstado(usuarioId)) {
            conteo.put((EstadoCompra) fila[0], ((Number) fila[1]).longValue());
        }
        return conteo;
    }

    /** Últimas cinco compras del cliente como elementos de actividad. */
    @Transactional(readOnly = true)
    public List<ActividadDTO> actividadReciente(Long usuarioId) {
        List<Compra> compras = compraRepository.findTop5ByUsuarioIdOrderByFechaCompraDesc(usuarioId);
        Map<Long, Integer> entradas = entradasPorCompra(compras);
        return compras.stream()
                .map(c -> {
                    int cantidad = entradas.getOrDefault(c.getId(), 0);
                    return new ActividadDTO("Compra de tickets", c.getCodigo(),
                            FORMATO_TABLA.format(c.getFechaCompra().atZone(reloj.getZone())),
                            cantidad + (cantidad == 1 ? " entrada" : " entradas") + " · visita el "
                                    + FORMATO_FECHA_CORTA.format(c.getHorario().getFecha()) + " a las "
                                    + c.getHorario().getHora().format(FORMATO_HORA),
                            c.getEstado().name(), "/cliente/compras/" + c.getCodigo(), c.getFechaCompra());
                })
                .toList();
    }

    /** Próximas visitas APROBADAS (las pendientes no son visitas confirmadas). */
    @Transactional(readOnly = true)
    public List<CompraHistorialDTO> proximasVisitas(Long usuarioId, int limite) {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<Compra> compras = compraRepository.proximasVisitas(usuarioId, EstadoCompra.APROBADA,
                ahora.toLocalDate(), ahora.toLocalTime(), PageRequest.of(0, limite));
        Map<Long, Integer> entradas = entradasPorCompra(compras);
        return compras.stream().map(c -> aHistorial(c, entradas)).toList();
    }

    /** Suma las entradas de varias compras en una sola consulta (evita N+1). */
    private Map<Long, Integer> entradasPorCompra(List<Compra> compras) {
        if (compras.isEmpty()) {
            return Map.of();
        }
        Map<Long, Integer> resultado = new HashMap<>();
        for (Object[] fila : detalleCompraRepository.sumarEntradasPorCompra(compras.stream().map(Compra::getId).toList())) {
            resultado.put((Long) fila[0], ((Number) fila[1]).intValue());
        }
        return resultado;
    }

    private CompraHistorialDTO aHistorial(Compra c, Map<Long, Integer> entradas) {
        return new CompraHistorialDTO(c.getCodigo(),
                FORMATO_TABLA.format(c.getFechaCompra().atZone(reloj.getZone())),
                FORMATO_FECHA_CORTA.format(c.getHorario().getFecha()),
                c.getHorario().getHora().format(FORMATO_HORA),
                entradas.getOrDefault(c.getId(), 0), c.getTotal(), c.getEstado());
    }

    private Compra compraPropia(String codigo, String correoUsuario) {
        String correo = Usuario.normalizarCorreo(correoUsuario);
        return compraRepository.findByCodigo(codigo)
                .filter(c -> c.getUsuario().getCorreo().equals(correo))
                .orElseThrow(CompraNoEncontradaException::new);
    }

    private Map<Long, Integer> validarEntradas(List<EntradaSeleccionadaDTO> entradas) {
        if (entradas == null || entradas.isEmpty()) {
            throw new CompraException("Debes seleccionar al menos una entrada");
        }
        Map<Long, Integer> cantidades = new HashMap<>();
        int total = 0;
        for (EntradaSeleccionadaDTO entrada : entradas) {
            if (entrada.getTipoEntradaId() == null || entrada.getCantidad() == null || entrada.getCantidad() <= 0) {
                throw new CompraException("Las cantidades deben ser números enteros mayores que cero");
            }
            if (cantidades.put(entrada.getTipoEntradaId(), entrada.getCantidad()) != null) {
                throw new CompraException("La solicitud contiene categorías repetidas");
            }
            total += entrada.getCantidad();
        }
        if (total > maximoEntradas) {
            throw new CompraException("Puedes comprar como máximo " + maximoEntradas + " entradas por compra");
        }
        return cantidades;
    }

    /** Reenvío del mismo token: si es la misma compra del mismo usuario, se devuelve; si no, se rechaza. */
    private static String reenvioIdempotente(Compra compra, Usuario usuario, HorarioVisita horario,
            Map<Long, Integer> cantidades) {
        Map<Long, Integer> guardadas = compra.getDetalles().stream()
                .collect(Collectors.toMap(d -> d.getTipoEntrada().getId(), DetalleCompra::getCantidad));
        boolean mismaOperacion = compra.getUsuario().getId().equals(usuario.getId())
                && compra.getHorario().getId().equals(horario.getId())
                && guardadas.equals(cantidades);
        if (!mismaOperacion) {
            throw new CompraException("La solicitud no es válida. Revisa tu selección y vuelve a confirmar.");
        }
        return compra.getCodigo();
    }

    /** Formato GME-XXXXXXXX-XXXX con 48 bits aleatorios; se reintenta ante una colisión. */
    private String generarCodigoUnico() {
        for (int intento = 0; intento < 5; intento++) {
            byte[] bytes = new byte[6];
            ALEATORIO.nextBytes(bytes);
            String hex = HexFormat.of().withUpperCase().formatHex(bytes);
            String codigo = "GME-" + hex.substring(0, 8) + "-" + hex.substring(8);
            if (!compraRepository.existsByCodigo(codigo)) {
                return codigo;
            }
        }
        throw new IllegalStateException("No se pudo generar un código de compra único");
    }

    /** Error de negocio con un mensaje apto para el cliente. */
    public static class CompraException extends RuntimeException {
        public CompraException(String mensaje) {
            super(mensaje);
        }
    }

    /** La compra no existe o pertenece a otro usuario (se trata igual para no revelar nada). */
    public static class CompraNoEncontradaException extends RuntimeException {
        public CompraNoEncontradaException() {
            super("Compra no encontrada");
        }
    }

    /** Genera un token de operación nuevo (lo guarda el controlador en la sesión). */
    public static UUID nuevoTokenOperacion() {
        return UUID.randomUUID();
    }
}
