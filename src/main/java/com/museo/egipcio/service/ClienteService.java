package com.museo.egipcio.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.museo.egipcio.dto.ActividadDTO;
import com.museo.egipcio.dto.CompraHistorialDTO;
import com.museo.egipcio.dto.FiltroHistorialDTO;
import com.museo.egipcio.dto.PerfilClienteDTO;
import com.museo.egipcio.dto.ReservaHistorialDTO;
import com.museo.egipcio.dto.ResumenClienteDTO;
import com.museo.egipcio.model.EstadoCompra;
import com.museo.egipcio.model.EstadoReserva;
import com.museo.egipcio.model.Rol;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.UsuarioRepository;
import com.museo.egipcio.service.UsuarioService.CuentaNoHabilitadaException;

/**
 * Prepara los datos del panel del cliente usando los servicios que ya existen.
 * El cliente siempre se identifica con el correo de la sesión, nunca con un id
 * enviado por el navegador.
 */
@Service
public class ClienteService {

    /** Registros por página (fijo en el servidor). */
    public static final int TAMANO_PAGINA = 10;

    // Límites usados cuando el cliente no elige fechas (así la consulta no necesita valores nulos).
    private static final LocalDate FECHA_MINIMA = LocalDate.of(2000, 1, 1);
    private static final LocalDate FECHA_MAXIMA = LocalDate.of(2100, 1, 1);
    private static final DateTimeFormatter FORMATO_REGISTRO =
            DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es"));

    private final UsuarioRepository usuarioRepository;
    private final CompraService compraService;
    private final ReservaService reservaService;
    private final Clock reloj;

    public ClienteService(UsuarioRepository usuarioRepository, CompraService compraService,
            ReservaService reservaService, Clock reloj) {
        this.usuarioRepository = usuarioRepository;
        this.compraService = compraService;
        this.reservaService = reservaService;
        this.reloj = reloj;
    }

    /** Datos personales del cliente (sin id ni hash de contraseña). */
    @Transactional(readOnly = true)
    public PerfilClienteDTO perfil(String correo) {
        Usuario u = clienteActivo(correo);
        return new PerfilClienteDTO(u.getNombres(), u.getApellidos(), u.getCorreo(), u.getRol().getNombre(),
                FORMATO_REGISTRO.format(u.getFechaRegistro().atZone(reloj.getZone())), "Activa");
    }

    /** Estadísticas, actividad reciente y próximos eventos, calculados en PostgreSQL. */
    @Transactional(readOnly = true)
    public ResumenClienteDTO resumen(String correo) {
        Long id = clienteActivo(correo).getId();
        Map<EstadoCompra, Long> compras = compraService.conteoPorEstado(id);
        Map<EstadoReserva, Long> reservas = reservaService.conteoPorEstado(id);

        long totalCompras = compras.values().stream().mapToLong(Long::longValue).sum();
        long totalReservas = reservas.values().stream().mapToLong(Long::longValue).sum();
        long pendientes = compras.getOrDefault(EstadoCompra.PENDIENTE, 0L)
                + reservas.getOrDefault(EstadoReserva.PENDIENTE, 0L);
        long aprobadas = compras.getOrDefault(EstadoCompra.APROBADA, 0L)
                + reservas.getOrDefault(EstadoReserva.APROBADA, 0L);

        // Se juntan las últimas compras y reservas y se dejan las 5 más recientes.
        List<ActividadDTO> actividad = Stream.concat(
                        compraService.actividadReciente(id).stream(),
                        reservaService.actividadReciente(id).stream())
                .sorted(Comparator.comparing(ActividadDTO::momento).reversed())
                .limit(5)
                .toList();

        return new ResumenClienteDTO(totalCompras, totalReservas, pendientes, aprobadas, actividad,
                compraService.proximasVisitas(id, 3), reservaService.proximasReservas(id, 3));
    }

    @Transactional(readOnly = true)
    public Page<CompraHistorialDTO> historialCompras(String correo, FiltroHistorialDTO filtro) {
        Long id = clienteActivo(correo).getId();
        EnumSet<EstadoCompra> estados = esEstadoValido(filtro.getEstado())
                ? EnumSet.of(EstadoCompra.valueOf(filtro.getEstado()))
                : EnumSet.allOf(EstadoCompra.class);
        return compraService.historial(id, estados, inicio(filtro), fin(filtro), pagina(filtro), TAMANO_PAGINA);
    }

    @Transactional(readOnly = true)
    public Page<ReservaHistorialDTO> historialReservas(String correo, FiltroHistorialDTO filtro) {
        Long id = clienteActivo(correo).getId();
        EnumSet<EstadoReserva> estados = esEstadoValido(filtro.getEstado())
                ? EnumSet.of(EstadoReserva.valueOf(filtro.getEstado()))
                : EnumSet.allOf(EstadoReserva.class);
        return reservaService.historial(id, estados, inicio(filtro), fin(filtro), pagina(filtro), TAMANO_PAGINA);
    }

    /** Mensaje de error del filtro, o null si es correcto. */
    public String validarFiltro(FiltroHistorialDTO filtro) {
        if (filtro.getDesde() != null && filtro.getHasta() != null && filtro.getDesde().isAfter(filtro.getHasta())) {
            return "La fecha inicial no puede ser posterior a la fecha final.";
        }
        if (filtro.getEstado() != null && !filtro.getEstado().isBlank() && !esEstadoValido(filtro.getEstado())) {
            return "Selecciona un estado válido.";
        }
        return null;
    }

    // La fecha inicial empieza a las 00:00 (incluida) y la final termina al comenzar el día
    // siguiente (excluido): así no se pierden las compras hechas durante el último día.
    private Instant inicio(FiltroHistorialDTO filtro) {
        LocalDate desde = filtro.getDesde() != null ? filtro.getDesde() : FECHA_MINIMA;
        return desde.atStartOfDay(zona()).toInstant();
    }

    private Instant fin(FiltroHistorialDTO filtro) {
        LocalDate hasta = filtro.getHasta() != null ? filtro.getHasta() : FECHA_MAXIMA;
        return hasta.plusDays(1).atStartOfDay(zona()).toInstant();
    }

    private static int pagina(FiltroHistorialDTO filtro) {
        return Math.max(filtro.getPagina(), 0);
    }

    private ZoneId zona() {
        return reloj.getZone();
    }

    private static boolean esEstadoValido(String estado) {
        return "PENDIENTE".equals(estado) || "APROBADA".equals(estado) || "RECHAZADA".equals(estado);
    }

    /** Relee el usuario: si no existe, está bloqueado o no es CLIENTE, se corta el acceso. */
    private Usuario clienteActivo(String correo) {
        Usuario usuario = usuarioRepository.findByCorreo(Usuario.normalizarCorreo(correo))
                .orElseThrow(CuentaNoHabilitadaException::new);
        if (usuario.isBloqueado() || !Rol.CLIENTE.equals(usuario.getRol().getNombre())) {
            throw new CuentaNoHabilitadaException();
        }
        return usuario;
    }
}
