package com.museo.egipcio.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.museo.egipcio.dto.CrearUsuarioDTO;
import com.museo.egipcio.dto.EditarUsuarioDTO;
import com.museo.egipcio.dto.FiltroUsuariosDTO;
import com.museo.egipcio.dto.UsuarioListadoDTO;
import com.museo.egipcio.model.AccionBitacora;
import com.museo.egipcio.model.EstadoCompra;
import com.museo.egipcio.model.EstadoReserva;
import com.museo.egipcio.model.Rol;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.BitacoraRepository;
import com.museo.egipcio.repository.CompraRepository;
import com.museo.egipcio.repository.ReservaSalaRepository;
import com.museo.egipcio.repository.RolRepository;
import com.museo.egipcio.repository.UsuarioRepository;
import com.museo.egipcio.service.GestionContenidosService.NoEncontradoException;
import com.museo.egipcio.service.UsuarioService.CuentaNoHabilitadaException;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Panel del administrador: dashboard, roles y gestión de usuarios.
 *
 * Eliminación lógica: un usuario nunca se borra (perdería sus compras, reservas
 * y su rastro en la bitácora); "eliminar" equivale a bloquearlo.
 * Todas las modificaciones registran su evento de bitácora en la misma transacción,
 * con el ADMINISTRADOR como responsable y el usuario afectado en el detalle.
 */
@Service
public class AdminService {

    public static final int TAMANO_PAGINA = 10;
    private static final LocalDate FECHA_MINIMA = LocalDate.of(2000, 1, 1);
    private static final LocalDate FECHA_MAXIMA = LocalDate.of(2100, 1, 1);
    private static final Set<String> ROLES = Set.of(Rol.CLIENTE, Rol.EMPLEADO, Rol.ADMINISTRADOR);
    private static final DateTimeFormatter FORMATO_TABLA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Map<String, String> RESPONSABILIDADES = Map.of(
            Rol.CLIENTE, "Comprar tickets, reservar salas, consultar sus compras y reservas, cambiar su contraseña.",
            Rol.EMPLEADO, "Gestionar exposiciones, galería, historia, servicios, información, salas, tipos de entrada y "
                    + "horarios; consultar los históricos generales de compras y reservas.",
            Rol.ADMINISTRADOR, "Gestionar usuarios y roles, bloquear y desbloquear cuentas, aprobar o rechazar compras "
                    + "y reservas, consultar los históricos generales.");

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final CompraRepository compraRepository;
    private final ReservaSalaRepository reservaRepository;
    private final BitacoraRepository bitacoraRepository;
    private final BitacoraService bitacoraService;
    private final PasswordEncoder passwordEncoder;
    private final Clock reloj;

    public AdminService(UsuarioRepository usuarioRepository, RolRepository rolRepository,
            CompraRepository compraRepository, ReservaSalaRepository reservaRepository,
            BitacoraRepository bitacoraRepository, BitacoraService bitacoraService, PasswordEncoder passwordEncoder,
            Clock reloj) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.compraRepository = compraRepository;
        this.reservaRepository = reservaRepository;
        this.bitacoraRepository = bitacoraRepository;
        this.bitacoraService = bitacoraService;
        this.passwordEncoder = passwordEncoder;
        this.reloj = reloj;
    }

    /** Relee al administrador en cada operación: si fue bloqueado o ya no es ADMINISTRADOR, se rechaza. */
    @Transactional(readOnly = true)
    public Usuario adminActivo(String correo) {
        Usuario usuario = usuarioRepository.findByCorreo(Usuario.normalizarCorreo(correo))
                .orElseThrow(CuentaNoHabilitadaException::new);
        if (usuario.isBloqueado() || !Rol.ADMINISTRADOR.equals(usuario.getRol().getNombre())) {
            throw new CuentaNoHabilitadaException();
        }
        return usuario;
    }

    // =====================================================================
    // Dashboard
    // =====================================================================

    /** Indicadores: todos son consultas COUNT en PostgreSQL. */
    @Transactional(readOnly = true)
    public Map<String, Long> estadisticas() {
        Map<String, Long> datos = new LinkedHashMap<>();
        datos.put("Usuarios registrados", usuarioRepository.count());
        datos.put("Clientes", usuarioRepository.countByRolNombre(Rol.CLIENTE));
        datos.put("Empleados", usuarioRepository.countByRolNombre(Rol.EMPLEADO));
        datos.put("Administradores", usuarioRepository.countByRolNombre(Rol.ADMINISTRADOR));
        datos.put("Usuarios bloqueados", usuarioRepository.countByBloqueadoTrue());
        datos.put("Compras pendientes", compraRepository.countByEstado(EstadoCompra.PENDIENTE));
        datos.put("Reservas pendientes", reservaRepository.countByEstado(EstadoReserva.PENDIENTE));
        datos.put("Solicitudes aprobadas", compraRepository.countByEstado(EstadoCompra.APROBADA)
                + reservaRepository.countByEstado(EstadoReserva.APROBADA));
        datos.put("Eventos en bitácora", bitacoraRepository.count());
        return datos;
    }

    /** Solicitud pendiente del dashboard (compra o reserva). */
    public record SolicitudPendiente(String tipo, String codigo, String cliente, String fechaCreacion,
            String fechaPrevista, BigDecimal total, String enlace, Instant momento) {
    }

    /** Las 5 solicitudes pendientes más recientes, mezclando compras y reservas. */
    @Transactional(readOnly = true)
    public List<SolicitudPendiente> pendientesRecientes() {
        Stream<SolicitudPendiente> compras = compraRepository.findTop5ByEstadoOrderByFechaCompraDesc(EstadoCompra.PENDIENTE)
                .stream().map(c -> new SolicitudPendiente("Compra de tickets", c.getCodigo(),
                        c.getUsuario().getNombreCompleto(), formatear(c.getFechaCompra()),
                        FORMATO_FECHA.format(c.getHorario().getFecha()) + " " + c.getHorario().getHora(),
                        c.getTotal(), "/admin/compras/" + c.getCodigo(), c.getFechaCompra()));
        Stream<SolicitudPendiente> reservas = reservaRepository.findTop5ByEstadoOrderByFechaSolicitudDesc(EstadoReserva.PENDIENTE)
                .stream().map(r -> new SolicitudPendiente("Reserva de sala", r.getCodigo(),
                        r.getUsuario().getNombreCompleto(), formatear(r.getFechaSolicitud()),
                        FORMATO_FECHA.format(r.getFechaEvento()) + " " + r.getHoraInicio() + "-" + r.getHoraFin(),
                        r.getTotal(), "/admin/reservas/" + r.getCodigo(), r.getFechaSolicitud()));
        return Stream.concat(compras, reservas)
                .sorted(Comparator.comparing(SolicitudPendiente::momento).reversed())
                .limit(5)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UsuarioListadoDTO> usuariosRecientes() {
        return usuarioRepository.findTop5ByOrderByFechaRegistroDesc().stream().map(this::aListado).toList();
    }

    // =====================================================================
    // Roles
    // =====================================================================

    public record RolResumen(Long id, String nombre, String descripcion, long usuarios, String responsabilidades) {
    }

    @Transactional(readOnly = true)
    public List<Rol> roles() {
        return rolRepository.findAllByOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public List<RolResumen> resumenRoles() {
        return rolRepository.findAllByOrderByIdAsc().stream()
                .map(r -> new RolResumen(r.getId(), r.getNombre(), r.getDescripcion(),
                        usuarioRepository.countByRolNombre(r.getNombre()),
                        RESPONSABILIDADES.getOrDefault(r.getNombre(), "")))
                .toList();
    }

    // =====================================================================
    // Usuarios: consulta
    // =====================================================================

    @Transactional(readOnly = true)
    public Page<UsuarioListadoDTO> buscarUsuarios(FiltroUsuariosDTO filtro) {
        // Set.of(...).contains(null) lanza excepción: por eso se comprueba null primero.
        Set<String> roles = filtro.getRol() != null && ROLES.contains(filtro.getRol()) ? Set.of(filtro.getRol()) : ROLES;
        Set<Boolean> bloqueos = "bloqueados".equals(filtro.getEstado()) ? Set.of(true)
                : "activos".equals(filtro.getEstado()) ? Set.of(false) : Set.of(true, false);
        LocalDate desde = filtro.getDesde() != null ? filtro.getDesde() : FECHA_MINIMA;
        LocalDate hasta = filtro.getHasta() != null ? filtro.getHasta() : FECHA_MAXIMA;
        String texto = filtro.getTexto() == null ? "" : filtro.getTexto().strip().toLowerCase(Locale.ROOT);
        PageRequest pagina = PageRequest.of(Math.max(filtro.getPagina(), 0), TAMANO_PAGINA,
                Sort.by(Sort.Direction.DESC, "fechaRegistro"));
        return usuarioRepository.buscar(roles, bloqueos, desde.atStartOfDay(reloj.getZone()).toInstant(),
                hasta.plusDays(1).atStartOfDay(reloj.getZone()).toInstant(),
                "%" + texto.replaceAll("[%_\\\\]", "") + "%", pagina).map(this::aListado);
    }

    /** Mensaje de error del filtro, o null si es correcto. */
    public String validarFiltro(FiltroUsuariosDTO filtro) {
        if (filtro.getDesde() != null && filtro.getHasta() != null && filtro.getDesde().isAfter(filtro.getHasta())) {
            return "La fecha inicial no puede ser posterior a la fecha final.";
        }
        if (filtro.getTexto() != null && filtro.getTexto().length() > 100) {
            return "El texto de búsqueda admite como máximo 100 caracteres.";
        }
        return null;
    }

    @Transactional(readOnly = true)
    public UsuarioListadoDTO usuario(Long id) {
        return aListado(usuarioRepository.findById(id).orElseThrow(NoEncontradoException::new));
    }

    // =====================================================================
    // Usuarios: creación, edición, bloqueo
    // =====================================================================

    /** Crea un usuario con el rol elegido. Crear un ADMINISTRADOR exige la contraseña del administrador. */
    @Transactional
    public Long crearUsuario(CrearUsuarioDTO datos, String correoAdmin, HttpServletRequest request) {
        Usuario admin = adminActivo(correoAdmin);
        Rol rol = rolValido(datos.getRolId());
        if (Rol.ADMINISTRADOR.equals(rol.getNombre())) {
            verificarIdentidad(admin, datos.getPasswordAdmin());
        }
        String correo = Usuario.normalizarCorreo(datos.getCorreo());
        if (usuarioRepository.existsByCorreo(correo)) {
            throw new ReglaNegocioException("Ya existe una cuenta con ese correo electrónico.");
        }
        Usuario usuario;
        try {
            // saveAndFlush: si dos administradores crean el mismo correo a la vez, UNIQUE de PostgreSQL rechaza el segundo.
            usuario = usuarioRepository.saveAndFlush(new Usuario(datos.getNombres(), datos.getApellidos(), correo,
                    passwordEncoder.encode(datos.getPassword()), rol));
        } catch (DataIntegrityViolationException excepcion) {
            throw new ReglaNegocioException("Ya existe una cuenta con ese correo electrónico.");
        }
        bitacoraService.registrar(admin, AccionBitacora.USUARIO_CREADO_ADMIN, "Usuario ID " + usuario.getId()
                + " (" + correo + ") creado con rol " + rol.getNombre() + " por el administrador", request);
        return usuario.getId();
    }

    /**
     * Edita datos y rol. Devuelve el correo ANTERIOR si hay que cerrar las sesiones
     * del usuario (cambió su correo o su rol), o null si no es necesario.
     * El controlador las cierra después de que la transacción se confirma.
     */
    @Transactional
    public String actualizarUsuario(Long id, EditarUsuarioDTO datos, String correoAdmin, HttpServletRequest request) {
        Usuario admin = adminActivo(correoAdmin);
        Usuario usuario = usuarioRepository.findById(id).orElseThrow(NoEncontradoException::new);
        Rol rolNuevo = rolValido(datos.getRolId());
        String rolAnterior = usuario.getRol().getNombre();
        boolean cambiaRol = !rolAnterior.equals(rolNuevo.getNombre());

        if (cambiaRol) {
            if (usuario.getId().equals(admin.getId())) {
                throw new ReglaNegocioException("No puedes modificar tu propio rol.");
            }
            // Dar o quitar el rol ADMINISTRADOR exige confirmar la identidad del administrador.
            if (Rol.ADMINISTRADOR.equals(rolAnterior) || Rol.ADMINISTRADOR.equals(rolNuevo.getNombre())) {
                verificarIdentidad(admin, datos.getPasswordAdmin());
            }
            if (Rol.ADMINISTRADOR.equals(rolAnterior) && !usuario.isBloqueado()) {
                protegerUltimoAdministrador();
            }
        }
        String correoAnterior = usuario.getCorreo();
        String correoNuevo = Usuario.normalizarCorreo(datos.getCorreo());
        boolean cambiaCorreo = !correoAnterior.equals(correoNuevo);
        if (cambiaCorreo && usuarioRepository.existsByCorreoAndIdNot(correoNuevo, id)) {
            throw new ReglaNegocioException("Ya existe una cuenta con ese correo electrónico.");
        }

        Cambios cambios = new Cambios()
                .texto("nombres", usuario.getNombres(), datos.getNombres())
                .texto("apellidos", usuario.getApellidos(), datos.getApellidos())
                .valor("correo", correoAnterior, correoNuevo);
        usuario.actualizarDatos(datos.getNombres(), datos.getApellidos(), correoNuevo);
        if (cambiaRol) {
            usuario.cambiarRol(rolNuevo);
        }
        try {
            usuarioRepository.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException excepcion) {
            throw new ReglaNegocioException("Ya existe una cuenta con ese correo electrónico.");
        }

        bitacoraService.registrar(admin, AccionBitacora.USUARIO_ACTUALIZADO,
                "Usuario ID " + id + " actualizado por el administrador: " + cambios.resumen(), request);
        if (cambiaRol) {
            bitacoraService.registrar(admin, AccionBitacora.ROL_USUARIO_MODIFICADO,
                    "Usuario ID " + id + ": cambio de rol " + rolAnterior + " → " + rolNuevo.getNombre(), request);
        }
        return cambiaRol || cambiaCorreo ? correoAnterior : null;
    }

    /** Bloqueo lógico. Devuelve el correo del usuario para cerrar sus sesiones tras confirmar. */
    @Transactional
    public String bloquear(Long id, String correoAdmin, HttpServletRequest request) {
        Usuario admin = adminActivo(correoAdmin);
        Usuario usuario = usuarioRepository.findById(id).orElseThrow(NoEncontradoException::new);
        if (usuario.getId().equals(admin.getId())) {
            throw new ReglaNegocioException("No puedes bloquear tu propia cuenta.");
        }
        if (usuario.isBloqueado()) {
            throw new ReglaNegocioException("La cuenta ya está bloqueada.");
        }
        if (Rol.ADMINISTRADOR.equals(usuario.getRol().getNombre())) {
            protegerUltimoAdministrador();
        }
        usuario.setBloqueado(true);
        bitacoraService.registrar(admin, AccionBitacora.USUARIO_BLOQUEADO, "Usuario ID " + id + " ("
                + usuario.getCorreo() + ", " + usuario.getRol().getNombre() + ") bloqueado por el administrador", request);
        return usuario.getCorreo();
    }

    /** Desbloqueo: la persona vuelve a iniciar sesión con sus credenciales; rol y contraseña no cambian. */
    @Transactional
    public void desbloquear(Long id, String correoAdmin, HttpServletRequest request) {
        Usuario admin = adminActivo(correoAdmin);
        Usuario usuario = usuarioRepository.findById(id).orElseThrow(NoEncontradoException::new);
        if (!usuario.isBloqueado()) {
            throw new ReglaNegocioException("La cuenta no está bloqueada.");
        }
        usuario.setBloqueado(false);
        bitacoraService.registrar(admin, AccionBitacora.USUARIO_DESBLOQUEADO, "Usuario ID " + id + " ("
                + usuario.getCorreo() + ") desbloqueado por el administrador", request);
    }

    /**
     * Impide dejar el sistema sin administradores activos. Primero bloquea la fila
     * del rol ADMINISTRADOR (SELECT ... FOR UPDATE): así dos operaciones simultáneas
     * se atienden de una en una y la segunda ya ve el conteo actualizado.
     */
    private void protegerUltimoAdministrador() {
        rolRepository.bloquearPorNombre(Rol.ADMINISTRADOR);
        if (usuarioRepository.countByRolNombreAndBloqueadoFalse(Rol.ADMINISTRADOR) <= 1) {
            throw new ReglaNegocioException("No es posible deshabilitar al último administrador activo.");
        }
    }

    /** Verificación reciente de identidad para acciones sensibles (crear administradores, cambiar roles privilegiados). */
    private void verificarIdentidad(Usuario admin, String password) {
        if (password == null || password.isEmpty() || !passwordEncoder.matches(password, admin.getPasswordHash())) {
            throw new ReglaNegocioException("Para esta acción confirma tu contraseña de administrador (la escrita no es correcta).");
        }
    }

    private Rol rolValido(Long rolId) {
        return rolRepository.findById(rolId == null ? -1L : rolId)
                .filter(r -> ROLES.contains(r.getNombre()))
                .orElseThrow(() -> new ReglaNegocioException("Selecciona un rol válido."));
    }

    private UsuarioListadoDTO aListado(Usuario u) {
        return new UsuarioListadoDTO(u.getId(), u.getNombres(), u.getApellidos(), u.getCorreo(), u.getRol().getNombre(),
                u.getRol().getId(), formatear(u.getFechaRegistro()), u.isBloqueado());
    }

    private String formatear(Instant instante) {
        return FORMATO_TABLA.format(instante.atZone(reloj.getZone()));
    }
}
