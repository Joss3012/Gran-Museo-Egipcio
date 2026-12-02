package com.museo.egipcio.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.museo.egipcio.dto.BitacoraFiltroDTO;
import com.museo.egipcio.model.AccionBitacora;
import com.museo.egipcio.model.Bitacora;
import com.museo.egipcio.model.ModuloAuditoria;
import com.museo.egipcio.model.ResultadoAuditoria;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.BitacoraRepository;
import com.museo.egipcio.repository.UsuarioRepository;
import com.museo.egipcio.service.GestionContenidosService.NoEncontradoException;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Punto único de la auditoría: registra los eventos y permite consultarlos.
 *
 * Registro: los servicios llaman a registrar(...) dentro de su propia transacción
 * (propagación REQUIRED), así el cambio y su evento se confirman juntos o ninguno.
 * Los eventos de login fallido, logout y acceso denegado se registran desde los
 * manejadores de seguridad, fuera de cualquier transacción: se guardan solos.
 * Nunca recibe contraseñas, hashes, cookies, tokens ni identificadores de sesión.
 */
@Service
public class BitacoraService {

    private static final int MAX_IP = 45;
    private static final LocalDate FECHA_MINIMA = LocalDate.of(2000, 1, 1);
    private static final LocalDate FECHA_MAXIMA = LocalDate.of(2100, 1, 1);
    private static final Set<String> ROLES = Set.of("CLIENTE", "EMPLEADO", "ADMINISTRADOR", "ANONIMO", "NO_REGISTRADO");
    private static final Set<Integer> TAMANIOS = Set.of(20, 50, 100);
    private static final Pattern PATRON_IP = Pattern.compile("^[0-9A-Fa-f:.]{1,45}$");
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final BitacoraRepository bitacoraRepository;
    private final UsuarioRepository usuarioRepository;
    private final ZoneId zonaAuditoria;
    private final int limiteExportacion;

    public BitacoraService(BitacoraRepository bitacoraRepository, UsuarioRepository usuarioRepository,
            @Value("${museo.auditoria.zona-horaria:America/Guayaquil}") String zonaAuditoria,
            @Value("${museo.auditoria.limite-exportacion:5000}") int limiteExportacion) {
        this.bitacoraRepository = bitacoraRepository;
        this.usuarioRepository = usuarioRepository;
        this.zonaAuditoria = ZoneId.of(zonaAuditoria);
        this.limiteExportacion = limiteExportacion;
    }

    // =====================================================================
    // Registro (lo usan todos los módulos)
    // =====================================================================

    /** Se une a la transacción actual si existe (por ejemplo, la del registro de usuario). */
    @Transactional
    public void registrar(Usuario usuario, AccionBitacora accion, String detalle, HttpServletRequest request) {
        bitacoraRepository.save(new Bitacora(usuario, accion, detalle, obtenerIp(request)));
    }

    /** Variante para eventos donde solo se conoce el correo (login, logout, acceso denegado). */
    @Transactional
    public void registrarPorCorreo(String correo, AccionBitacora accion, String detalle, HttpServletRequest request) {
        Usuario usuario = correo == null ? null
                : usuarioRepository.findByCorreo(Usuario.normalizarCorreo(correo)).orElse(null);
        registrar(usuario, accion, detalle, request);
    }

    /**
     * IP directa de la conexión (IPv4 o IPv6). No se confía en X-Forwarded-For:
     * detrás de un proxy confiable debe configurarse server.forward-headers-strategy.
     */
    static String obtenerIp(HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        if (ip == null || ip.isBlank()) {
            return "desconocida";
        }
        return ip.length() <= MAX_IP ? ip : ip.substring(0, MAX_IP);
    }

    // =====================================================================
    // Consulta (solo el administrador, desde /admin/bitacora)
    // =====================================================================

    /** Fila de la bitácora ya preparada para la vista (fechas en la zona de auditoría). */
    public record FilaBitacora(Long id, String fecha, Long usuarioId, String responsable, String correo, String rol,
            String modulo, String accion, String ip, String resultado, String detalle) {
    }

    public ZoneId getZonaAuditoria() {
        return zonaAuditoria;
    }

    public int getLimiteExportacion() {
        return limiteExportacion;
    }

    /** Mensaje de error del filtro, o null si es correcto. */
    public String validar(BitacoraFiltroDTO f) {
        if (f.getDesde() != null && f.getHasta() != null && f.getDesde().isAfter(f.getHasta())) {
            return "La fecha inicial no puede ser posterior a la fecha final.";
        }
        if (vacio(f.getRol()) != null && !ROLES.contains(f.getRol())) {
            return "Selecciona un rol válido.";
        }
        if (vacio(f.getModulo()) != null && Arrays.stream(ModuloAuditoria.values()).noneMatch(m -> m.name().equals(f.getModulo()))) {
            return "Selecciona un módulo válido.";
        }
        if (vacio(f.getAccion()) != null && AccionBitacora.desde(f.getAccion()) == null) {
            return "La acción seleccionada no es reconocida por el sistema.";
        }
        if (vacio(f.getResultado()) != null
                && Arrays.stream(ResultadoAuditoria.values()).noneMatch(r -> r.name().equals(f.getResultado()))) {
            return "Selecciona un resultado válido.";
        }
        if (vacio(f.getIp()) != null && !PATRON_IP.matcher(f.getIp().strip()).matches()) {
            return "La dirección IP solo puede contener números, letras A-F, puntos y dos puntos.";
        }
        if (f.getUsuario() != null && f.getUsuario().length() > 100) {
            return "El texto de usuario admite como máximo 100 caracteres.";
        }
        return null;
    }

    @Transactional(readOnly = true)
    public Page<FilaBitacora> buscar(BitacoraFiltroDTO f) {
        int tamanio = TAMANIOS.contains(f.getTamanio()) ? f.getTamanio() : 20;
        PageRequest pagina = PageRequest.of(Math.max(f.getPagina(), 0), tamanio,
                Sort.by(Sort.Order.desc("fechaHora"), Sort.Order.desc("id")));
        List<String> acciones = accionesDelFiltro(f);
        if (acciones.isEmpty()) {
            return Page.empty(pagina);
        }
        return bitacoraRepository.buscar(inicio(f), fin(f), acciones, rol(f), usuario(f), ip(f), pagina).map(this::aFila);
    }

    @Transactional(readOnly = true)
    public FilaBitacora detalle(Long id) {
        return aFila(bitacoraRepository.buscarConUsuario(id).orElseThrow(NoEncontradoException::new));
    }

    /** Indicadores globales (no dependen de los filtros), con consultas COUNT. */
    @Transactional(readOnly = true)
    public Map<String, Long> indicadores() {
        Instant hoy = LocalDate.now(zonaAuditoria).atStartOfDay(zonaAuditoria).toInstant();
        Map<String, Long> datos = new LinkedHashMap<>();
        datos.put("Eventos registrados", bitacoraRepository.count());
        datos.put("Eventos de hoy", bitacoraRepository.countByFechaHoraGreaterThanEqual(hoy));
        datos.put("Usuarios con actividad", bitacoraRepository.contarUsuariosConActividad());
        datos.put("Inicios de sesión fallidos hoy", bitacoraRepository.countByAccionInAndFechaHoraGreaterThanEqual(
                List.of(AccionBitacora.LOGIN_FALLIDO.name(), AccionBitacora.ACCESO_CUENTA_BLOQUEADA.name()), hoy));
        datos.put("Accesos denegados hoy", bitacoraRepository.countByAccionInAndFechaHoraGreaterThanEqual(
                List.of(AccionBitacora.ACCESO_DENEGADO.name()), hoy));
        return datos;
    }

    /**
     * Prepara el CSV de los eventos filtrados y registra BITACORA_EXPORTADA.
     * El evento se registra DESPUÉS de leer los datos, así no forma parte del archivo.
     *
     * @throws ReglaNegocioException si no hay registros o se supera el límite
     */
    @Transactional
    public String exportar(BitacoraFiltroDTO f, Usuario admin, HttpServletRequest request) {
        List<String> acciones = accionesDelFiltro(f);
        long total = acciones.isEmpty() ? 0
                : bitacoraRepository.buscar(inicio(f), fin(f), acciones, rol(f), usuario(f), ip(f), PageRequest.of(0, 1))
                        .getTotalElements();
        if (total == 0) {
            throw new ReglaNegocioException("No hay eventos para exportar con los filtros seleccionados.");
        }
        if (total > limiteExportacion) {
            throw new ReglaNegocioException("El resultado (" + total + " eventos) supera el máximo permitido para "
                    + "exportación (" + limiteExportacion + "). Reduce el rango de fechas o agrega filtros.");
        }
        List<Bitacora> eventos = bitacoraRepository.paraExportar(inicio(f), fin(f), acciones, rol(f), usuario(f), ip(f),
                PageRequest.of(0, limiteExportacion));

        StringBuilder csv = new StringBuilder("﻿"); // BOM: Excel reconoce UTF-8 (tildes)
        csv.append("ID,Fecha y hora,Zona horaria,Responsable,Correo,Rol histórico,Módulo,Acción,Resultado,IP,Detalle\r\n");
        for (Bitacora b : eventos) {
            FilaBitacora fila = aFila(b);
            csv.append(String.join(",", celda(String.valueOf(fila.id())), celda(fila.fecha()), celda(zonaAuditoria.getId()),
                    celda(fila.responsable()), celda(fila.correo()), celda(fila.rol()), celda(fila.modulo()),
                    celda(fila.accion()), celda(fila.resultado()), celda(fila.ip()), celda(fila.detalle()))).append("\r\n");
        }
        registrar(admin, AccionBitacora.BITACORA_EXPORTADA, eventos.size() + " eventos preparados para exportación. Filtros: "
                + descripcionFiltros(f), request);
        return csv.toString();
    }

    // ---------- Ayudas ----------

    /** Acciones que cumplen los filtros de módulo, acción y resultado. */
    private static List<String> accionesDelFiltro(BitacoraFiltroDTO f) {
        return Arrays.stream(AccionBitacora.values())
                .filter(a -> vacio(f.getAccion()) == null || a.name().equals(f.getAccion()))
                .filter(a -> vacio(f.getModulo()) == null || a.getModulo().name().equals(f.getModulo()))
                .filter(a -> vacio(f.getResultado()) == null || a.getResultado().name().equals(f.getResultado()))
                .map(Enum::name)
                .toList();
    }

    // Fecha inicial desde las 00:00 (incluida) hasta el inicio del día siguiente a la final (excluido).
    private Instant inicio(BitacoraFiltroDTO f) {
        return (f.getDesde() != null ? f.getDesde() : FECHA_MINIMA).atStartOfDay(zonaAuditoria).toInstant();
    }

    private Instant fin(BitacoraFiltroDTO f) {
        return (f.getHasta() != null ? f.getHasta() : FECHA_MAXIMA).plusDays(1).atStartOfDay(zonaAuditoria).toInstant();
    }

    private static String rol(BitacoraFiltroDTO f) {
        return vacio(f.getRol()) == null ? "" : f.getRol();
    }

    /** Texto para LIKE sin comodines del usuario ('%' significa "sin filtro"). */
    private static String usuario(BitacoraFiltroDTO f) {
        String texto = vacio(f.getUsuario()) == null ? "" : f.getUsuario().strip().toLowerCase(Locale.ROOT);
        texto = texto.replaceAll("[%_\\\\]", "");
        return texto.isEmpty() ? "%" : "%" + texto + "%";
    }

    private static String ip(BitacoraFiltroDTO f) {
        return vacio(f.getIp()) == null ? "%" : "%" + f.getIp().strip() + "%";
    }

    private FilaBitacora aFila(Bitacora b) {
        AccionBitacora accion = AccionBitacora.desde(b.getAccion());
        Usuario u = b.getUsuario();
        return new FilaBitacora(b.getId(), FORMATO.format(b.getFechaHora().atZone(zonaAuditoria)),
                u == null ? null : u.getId(), u == null ? "Sin identificar" : u.getNombreCompleto(),
                u == null ? "" : u.getCorreo(), b.getRolResponsable() == null ? "No registrado" : b.getRolResponsable(),
                accion == null ? "No registrado" : accion.getModulo().getEtiqueta(), b.getAccion(), b.getIpCliente(),
                accion == null ? "No registrado" : accion.getResultado().name(), b.getDetalle());
    }

    private static String descripcionFiltros(BitacoraFiltroDTO f) {
        StringBuilder d = new StringBuilder();
        agregar(d, "desde", f.getDesde());
        agregar(d, "hasta", f.getHasta());
        agregar(d, "usuario", vacio(f.getUsuario()));
        agregar(d, "rol", vacio(f.getRol()));
        agregar(d, "módulo", vacio(f.getModulo()));
        agregar(d, "acción", vacio(f.getAccion()));
        agregar(d, "resultado", vacio(f.getResultado()));
        agregar(d, "IP", vacio(f.getIp()));
        return d.length() == 0 ? "ninguno" : d.toString();
    }

    private static void agregar(StringBuilder d, String nombre, Object valor) {
        if (valor != null) {
            d.append(d.length() == 0 ? "" : ", ").append(nombre).append('=').append(valor);
        }
    }

    /**
     * Celda CSV segura: entre comillas (con las comillas internas duplicadas) y con
     * un apóstrofo delante si empieza por = + - @ (evita la inyección de fórmulas en Excel).
     */
    static String celda(String valor) {
        String texto = valor == null ? "" : valor;
        if (!texto.isEmpty() && "=+-@\t\r".indexOf(texto.charAt(0)) >= 0) {
            texto = "'" + texto;
        }
        return "\"" + texto.replace("\"", "\"\"") + "\"";
    }

    private static String vacio(String texto) {
        return texto == null || texto.isBlank() ? null : texto;
    }
}
