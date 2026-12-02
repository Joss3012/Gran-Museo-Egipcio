package com.museo.egipcio.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.museo.egipcio.model.Rol;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.CompraRepository;
import com.museo.egipcio.repository.ExposicionRepository;
import com.museo.egipcio.repository.HorarioVisitaRepository;
import com.museo.egipcio.repository.ImagenGaleriaRepository;
import com.museo.egipcio.repository.ReservaSalaRepository;
import com.museo.egipcio.repository.SalaRepository;
import com.museo.egipcio.repository.ServicioMuseoRepository;
import com.museo.egipcio.repository.TipoEntradaRepository;
import com.museo.egipcio.repository.UsuarioRepository;
import com.museo.egipcio.service.UsuarioService.CuentaNoHabilitadaException;

/** Empleado autenticado y datos del dashboard del empleado. */
@Service
public class EmpleadoService {

    private static final DateTimeFormatter FORMATO_DIA = DateTimeFormatter.ofPattern("EEE dd/MM", Locale.forLanguageTag("es"));
    private static final DateTimeFormatter FORMATO_TABLA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final UsuarioRepository usuarioRepository;
    private final ExposicionRepository exposicionRepository;
    private final ImagenGaleriaRepository imagenRepository;
    private final ServicioMuseoRepository servicioRepository;
    private final SalaRepository salaRepository;
    private final TipoEntradaRepository tipoEntradaRepository;
    private final HorarioVisitaRepository horarioRepository;
    private final CompraRepository compraRepository;
    private final ReservaSalaRepository reservaRepository;
    private final Clock reloj;

    public EmpleadoService(UsuarioRepository usuarioRepository, ExposicionRepository exposicionRepository,
            ImagenGaleriaRepository imagenRepository, ServicioMuseoRepository servicioRepository,
            SalaRepository salaRepository, TipoEntradaRepository tipoEntradaRepository,
            HorarioVisitaRepository horarioRepository, CompraRepository compraRepository,
            ReservaSalaRepository reservaRepository, Clock reloj) {
        this.usuarioRepository = usuarioRepository;
        this.exposicionRepository = exposicionRepository;
        this.imagenRepository = imagenRepository;
        this.servicioRepository = servicioRepository;
        this.salaRepository = salaRepository;
        this.tipoEntradaRepository = tipoEntradaRepository;
        this.horarioRepository = horarioRepository;
        this.compraRepository = compraRepository;
        this.reservaRepository = reservaRepository;
        this.reloj = reloj;
    }

    /**
     * Relee al empleado desde PostgreSQL en cada operación: si fue bloqueado o ya
     * no es EMPLEADO, la operación se rechaza aunque su sesión siga abierta.
     */
    @Transactional(readOnly = true)
    public Usuario empleadoActivo(String correo) {
        Usuario usuario = usuarioRepository.findByCorreo(Usuario.normalizarCorreo(correo))
                .orElseThrow(CuentaNoHabilitadaException::new);
        if (usuario.isBloqueado() || !Rol.EMPLEADO.equals(usuario.getRol().getNombre())) {
            throw new CuentaNoHabilitadaException();
        }
        return usuario;
    }

    /** Indicadores del dashboard: todos son consultas COUNT en PostgreSQL. */
    @Transactional(readOnly = true)
    public Map<String, Long> estadisticas() {
        Map<String, Long> datos = new LinkedHashMap<>();
        datos.put("Exposiciones activas", exposicionRepository.countByActivoTrue());
        datos.put("Imágenes activas", imagenRepository.countByActivoTrue());
        datos.put("Servicios activos", servicioRepository.countByActivoTrue());
        datos.put("Salas activas", salaRepository.countByActivoTrue());
        datos.put("Tipos de entrada activos", tipoEntradaRepository.countByActivoTrue());
        datos.put("Horarios futuros activos", horarioRepository.countByFechaGreaterThanEqualAndActivoTrue(LocalDate.now(reloj)));
        datos.put("Compras registradas", compraRepository.count());
        datos.put("Reservas registradas", reservaRepository.count());
        return datos;
    }

    /** Compras por día de los últimos 7 días (hora del museo), con datos reales. */
    @Transactional(readOnly = true)
    public List<ComprasDelDia> comprasUltimosSieteDias() {
        ZoneId zona = reloj.getZone();
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate primerDia = hoy.minusDays(6);
        Map<LocalDate, Long> conteo = new LinkedHashMap<>();
        for (LocalDate dia = primerDia; !dia.isAfter(hoy); dia = dia.plusDays(1)) {
            conteo.put(dia, 0L);
        }
        Instant desde = primerDia.atStartOfDay(zona).toInstant();
        for (Instant fecha : compraRepository.fechasDeCompraDesde(desde)) {
            conteo.merge(fecha.atZone(zona).toLocalDate(), 1L, Long::sum);
        }
        long maximo = conteo.values().stream().mapToLong(Long::longValue).max().orElse(0);
        List<ComprasDelDia> dias = new ArrayList<>();
        conteo.forEach((dia, cantidad) -> dias.add(new ComprasDelDia(FORMATO_DIA.format(dia), cantidad,
                maximo == 0 ? 0 : (int) (cantidad * 100 / maximo))));
        return dias;
    }

    /** Últimas 5 compras de cualquier cliente (solo lectura). */
    @Transactional(readOnly = true)
    public List<CompraReciente> comprasRecientes() {
        return compraRepository.findTop5ByOrderByFechaCompraDesc().stream()
                .map(c -> new CompraReciente(c.getCodigo(), c.getUsuario().getNombreCompleto(),
                        FORMATO_TABLA.format(c.getFechaCompra().atZone(reloj.getZone())), c.getEstado().name()))
                .toList();
    }

    public record CompraReciente(String codigo, String cliente, String fecha, String estado) {
    }

    /** Barra del gráfico: porcentaje respecto al día con más compras. */
    public record ComprasDelDia(String dia, long cantidad, int porcentaje) {
    }
}
