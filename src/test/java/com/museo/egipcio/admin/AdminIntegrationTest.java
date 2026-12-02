package com.museo.egipcio.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import com.museo.egipcio.model.Bitacora;
import com.museo.egipcio.model.Compra;
import com.museo.egipcio.model.EstadoCompra;
import com.museo.egipcio.model.EstadoReserva;
import com.museo.egipcio.model.HorarioVisita;
import com.museo.egipcio.model.ReservaSala;
import com.museo.egipcio.model.Rol;
import com.museo.egipcio.model.Sala;
import com.museo.egipcio.model.TipoEntrada;
import com.museo.egipcio.model.TipoEvento;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.BitacoraRepository;
import com.museo.egipcio.repository.CompraRepository;
import com.museo.egipcio.repository.HorarioVisitaRepository;
import com.museo.egipcio.repository.ReservaSalaRepository;
import com.museo.egipcio.repository.SalaRepository;
import com.museo.egipcio.repository.TipoEntradaRepository;
import com.museo.egipcio.repository.UsuarioRepository;
import com.museo.egipcio.security.UsuarioAutenticado;
import com.museo.egipcio.service.AdminService;
import com.museo.egipcio.service.HorarioVisitaService;
import com.museo.egipcio.service.RevisionService;
import com.museo.egipcio.service.RolService;

/** Panel del administrador contra H2 en memoria (nunca PostgreSQL real). */
@SpringBootTest
@AutoConfigureMockMvc
class AdminIntegrationTest {

    private static final String CLAVE = "clave-segura-123";

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private CompraRepository compraRepository;
    @Autowired private ReservaSalaRepository reservaRepository;
    @Autowired private SalaRepository salaRepository;
    @Autowired private HorarioVisitaRepository horarioRepository;
    @Autowired private TipoEntradaRepository tipoRepository;
    @Autowired private BitacoraRepository bitacoraRepository;
    @Autowired private HorarioVisitaService horarioVisitaService;
    @Autowired private AdminService adminService;
    @Autowired private RevisionService revisionService;
    @Autowired private RolService rolService;
    @Autowired private PasswordEncoder passwordEncoder;

    private Usuario admin;
    private Usuario cliente;
    private LocalDate manana;

    @BeforeEach
    void preparar() {
        limpiar();
        admin = crearUsuario("admin@ejemplo.com", Rol.ADMINISTRADOR);
        cliente = crearUsuario("cliente@ejemplo.com", Rol.CLIENTE);
        manana = LocalDate.now(ZoneId.of("Africa/Cairo")).plusDays(1);
    }

    @AfterEach
    void limpiar() {
        bitacoraRepository.deleteAll();
        reservaRepository.deleteAll();
        compraRepository.deleteAll();
        horarioRepository.deleteAll();
        tipoRepository.deleteAll();
        salaRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    // ---------- Acceso ----------

    @Test
    void soloElAdministradorEntraYLosDemasNoPuedenDecidir() throws Exception {
        Usuario empleado = crearUsuario("empleado@ejemplo.com", Rol.EMPLEADO);
        // Todas las páginas del panel responden (sin filtros, como al entrar desde el menú).
        for (String ruta : List.of("/admin", "/admin/usuarios", "/admin/usuarios/nuevo", "/admin/roles",
                "/admin/compras", "/admin/reservas", "/admin/usuarios/" + cliente.getId(),
                "/admin/usuarios/" + cliente.getId() + "/editar")) {
            mvc.perform(get(ruta).with(user(principal(admin)))).andExpect(status().isOk());
        }
        mvc.perform(get("/admin/compras").param("estado", "").with(user(principal(admin)))).andExpect(status().isOk());
        mvc.perform(get("/admin/usuarios").param("rol", "CLIENTE").param("texto", "cliente")
                        .with(user(principal(admin))))
                .andExpect(content().string(Matchers.containsString("cliente@ejemplo.com")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("admin@ejemplo.com</td>"))));
        mvc.perform(get("/admin/usuarios").with(user(principal(cliente)))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/usuarios").with(user(principal(empleado)))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/compras/GME-X/aprobar").with(user(principal(empleado))).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/usuarios/" + cliente.getId() + "/bloquear").with(user(principal(admin))))
                .andExpect(status().isForbidden()); // sin CSRF
        assertThat(usuarioRepository.findById(cliente.getId()).orElseThrow().isBloqueado()).isFalse();
    }

    // ---------- Gestión de usuarios ----------

    @Test
    void crearUsuariosConValidacionesYAuditoria() throws Exception {
        Long rolEmpleado = rolService.obtenerPorNombre(Rol.EMPLEADO).getId();
        Long rolAdmin = rolService.obtenerPorNombre(Rol.ADMINISTRADOR).getId();

        mvc.perform(crear("nuevo@ejemplo.com", "nueva-clave-1", rolEmpleado, null))
                .andExpect(redirectedUrlPattern("/admin/usuarios/*"));
        Usuario nuevo = usuarioRepository.findByCorreo("nuevo@ejemplo.com").orElseThrow();
        assertThat(nuevo.getRol().getNombre()).isEqualTo(Rol.EMPLEADO);
        assertThat(passwordEncoder.matches("nueva-clave-1", nuevo.getPasswordHash())).isTrue();

        mvc.perform(crear("nuevo@ejemplo.com", "nueva-clave-1", rolEmpleado, null))       // correo duplicado
                .andExpect(model().attributeHasErrors("nuevo"));
        mvc.perform(crear("otro@ejemplo.com", "corta", rolEmpleado, null))                 // contraseña inválida
                .andExpect(model().attributeHasFieldErrors("nuevo", "password"));
        mvc.perform(crear("otro@ejemplo.com", "nueva-clave-1", 999L, null))                // rol inexistente
                .andExpect(model().attributeHasErrors("nuevo"));
        mvc.perform(crear("jefe@ejemplo.com", "nueva-clave-1", rolAdmin, "incorrecta"))   // crear admin sin confirmar identidad
                .andExpect(model().attributeHasErrors("nuevo"));
        assertThat(usuarioRepository.findByCorreo("jefe@ejemplo.com")).isEmpty();
        mvc.perform(crear("jefe@ejemplo.com", "nueva-clave-1", rolAdmin, CLAVE))
                .andExpect(redirectedUrlPattern("/admin/usuarios/*"));

        List<Bitacora> eventos = bitacoraRepository.findAll();
        assertThat(eventos).filteredOn(b -> b.getAccion().equals("USUARIO_CREADO_ADMIN")).hasSize(2)
                .allSatisfy(b -> {
                    assertThat(b.getUsuario().getId()).isEqualTo(admin.getId()); // responsable: el admin
                    assertThat(b.getDetalle()).doesNotContain("nueva-clave-1");
                });
    }

    @Test
    void cambiarElRolCierraLasSesionesYQuedaAuditado() throws Exception {
        MockHttpSession sesionCliente = iniciarSesion("cliente@ejemplo.com");
        mvc.perform(get("/cliente").session(sesionCliente)).andExpect(status().isOk());

        Long rolEmpleado = rolService.obtenerPorNombre(Rol.EMPLEADO).getId();
        mvc.perform(post("/admin/usuarios/" + cliente.getId() + "/actualizar").with(user(principal(admin))).with(csrf())
                        .param("nombres", "Cliente").param("apellidos", "Ascendido").param("correo", "cliente@ejemplo.com")
                        .param("rolId", rolEmpleado.toString()))
                .andExpect(redirectedUrl("/admin/usuarios/" + cliente.getId()));

        assertThat(usuarioRepository.findById(cliente.getId()).orElseThrow().getRol().getNombre()).isEqualTo(Rol.EMPLEADO);
        // La sesión anterior (con privilegios de CLIENTE) ya no sirve.
        mvc.perform(get("/cliente").session(sesionCliente)).andExpect(redirectedUrl("/login?expirada"));
        assertThat(bitacoraRepository.findAll()).anySatisfy(b -> {
            assertThat(b.getAccion()).isEqualTo("ROL_USUARIO_MODIFICADO");
            assertThat(b.getDetalle()).contains("CLIENTE → EMPLEADO");
            assertThat(b.getUsuario().getId()).isEqualTo(admin.getId());
        });
    }

    @Test
    void elAdministradorNoPuedeBloquearseNiCambiarSuPropioRol() throws Exception {
        mvc.perform(post("/admin/usuarios/" + admin.getId() + "/bloquear").with(user(principal(admin))).with(csrf()))
                .andExpect(flash().attribute("error", "No puedes bloquear tu propia cuenta."));
        Long rolCliente = rolService.obtenerPorNombre(Rol.CLIENTE).getId();
        mvc.perform(post("/admin/usuarios/" + admin.getId() + "/actualizar").with(user(principal(admin))).with(csrf())
                        .param("nombres", "Prueba").param("apellidos", "Usuario").param("correo", "admin@ejemplo.com")
                        .param("rolId", rolCliente.toString()).param("passwordAdmin", CLAVE))
                .andExpect(model().attributeHasErrors("edicion"));
        Usuario guardado = usuarioRepository.findById(admin.getId()).orElseThrow();
        assertThat(guardado.isBloqueado()).isFalse();
        assertThat(guardado.getRol().getNombre()).isEqualTo(Rol.ADMINISTRADOR);
    }

    @Test
    void bloquearCierraLaSesionImpideEntrarYDesbloquearLoPermite() throws Exception {
        MockHttpSession sesionCliente = iniciarSesion("cliente@ejemplo.com");

        mvc.perform(post("/admin/usuarios/" + cliente.getId() + "/bloquear").with(user(principal(admin))).with(csrf()))
                .andExpect(flash().attributeExists("exito"));
        mvc.perform(get("/cliente").session(sesionCliente)).andExpect(redirectedUrl("/login?expirada"));
        mvc.perform(formLogin("/login").userParameter("correo").user("cliente@ejemplo.com").password(CLAVE))
                .andExpect(redirectedUrl("/login?error"));

        mvc.perform(post("/admin/usuarios/" + cliente.getId() + "/desbloquear").with(user(principal(admin))).with(csrf()))
                .andExpect(flash().attributeExists("exito"));
        mvc.perform(formLogin("/login").userParameter("correo").user("cliente@ejemplo.com").password(CLAVE))
                .andExpect(redirectedUrl("/cliente"));
        assertThat(bitacoraRepository.findAll()).extracting(Bitacora::getAccion)
                .contains("USUARIO_BLOQUEADO", "USUARIO_DESBLOQUEADO");
    }

    @Test
    void dosAdministradoresQueSeBloqueanALaVezNoDejanElSistemaSinAdministradores() throws Exception {
        Usuario otro = crearUsuario("admin2@ejemplo.com", Rol.ADMINISTRADOR);
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        try {
            Callable<Boolean> aBloqueaB = () -> intentarBloquear(otro.getId(), "admin@ejemplo.com");
            Callable<Boolean> bBloqueaA = () -> intentarBloquear(admin.getId(), "admin2@ejemplo.com");
            List<Future<Boolean>> resultados = hilos.invokeAll(List.of(aBloqueaB, bBloqueaA));
            long exitos = 0;
            for (Future<Boolean> r : resultados) {
                exitos += r.get() ? 1 : 0;
            }
            assertThat(exitos).isEqualTo(1);
        } finally {
            hilos.shutdown();
        }
        assertThat(usuarioRepository.countByRolNombreAndBloqueadoFalse(Rol.ADMINISTRADOR)).isEqualTo(1);
    }

    // ---------- Revisión de compras ----------

    /** Añadida en la Fase 11: dos administradores deciden la misma compra en paralelo. */
    @Test
    void dosRevisionesSimultaneasDeLaMismaCompraSoloAplicanUnaDecision() throws Exception {
        crearUsuario("admin2@ejemplo.com", Rol.ADMINISTRADOR);
        TipoEntrada adulto = tipoRepository.save(new TipoEntrada("Adulto", "General", new BigDecimal("20.00")));
        HorarioVisita horario = horarioRepository.save(new HorarioVisita(manana, LocalTime.of(11, 0), 50));
        crearCompra("GME-C", horario, adulto, 2);
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        try {
            Callable<Boolean> aprueba = () -> intentar(() -> revisionService.aprobarCompra("GME-C", null,
                    "admin@ejemplo.com", new MockHttpServletRequest()));
            Callable<Boolean> rechaza = () -> intentar(() -> revisionService.rechazarCompra("GME-C",
                    "Prueba de concurrencia", "admin2@ejemplo.com", new MockHttpServletRequest()));
            long exitos = 0;
            for (Future<Boolean> r : hilos.invokeAll(List.of(aprueba, rechaza))) {
                exitos += r.get() ? 1 : 0;
            }
            assertThat(exitos).isEqualTo(1);
        } finally {
            hilos.shutdown();
        }
        long decisiones = bitacoraRepository.findAll().stream()
                .filter(b -> b.getAccion().equals("COMPRA_TICKET_APROBADA") || b.getAccion().equals("COMPRA_TICKET_RECHAZADA"))
                .count();
        assertThat(decisiones).isEqualTo(1); // una sola decisión auditada
    }

    private boolean intentar(Runnable accion) {
        try {
            accion.run();
            return true;
        } catch (RuntimeException excepcion) {
            return false;
        }
    }

    @Test
    void aprobarNoVuelveAOcuparCuposYRechazarLosLibera() throws Exception {
        TipoEntrada adulto = tipoRepository.save(new TipoEntrada("Adulto", "General", new BigDecimal("20.00")));
        HorarioVisita horario = horarioRepository.save(new HorarioVisita(manana, LocalTime.of(10, 0), 50));
        crearCompra("GME-A", horario, adulto, 4);
        crearCompra("GME-B", horario, adulto, 6);
        assertThat(cupos(horario)).isEqualTo(40);

        mvc.perform(post("/admin/compras/GME-A/aprobar").with(user(principal(admin))).with(csrf()))
                .andExpect(flash().attributeExists("exito"));
        assertThat(cupos(horario)).isEqualTo(40); // aprobar no descuenta otra vez

        mvc.perform(post("/admin/compras/GME-B/rechazar").with(user(principal(admin))).with(csrf()))
                .andExpect(flash().attributeExists("error")); // sin motivo
        mvc.perform(post("/admin/compras/GME-B/rechazar").with(user(principal(admin))).with(csrf())
                        .param("observacion", "Horario reservado para un grupo escolar"))
                .andExpect(flash().attributeExists("exito"));
        assertThat(cupos(horario)).isEqualTo(46); // rechazar libera sus 6 entradas

        // Una decisión es definitiva: no se puede volver a revisar ni se duplica el evento.
        mvc.perform(post("/admin/compras/GME-A/rechazar").with(user(principal(admin))).with(csrf())
                        .param("observacion", "Otro motivo"))
                .andExpect(flash().attribute("error", Matchers.containsString("ya fue revisada")));

        Compra a = compraRepository.findByCodigo("GME-A").orElseThrow();
        assertThat(a.getEstado()).isEqualTo(EstadoCompra.APROBADA);
        assertThat(a.getRevisadoPor().getId()).isEqualTo(admin.getId());
        assertThat(a.getFechaRevision()).isNotNull();
        Compra b = compraRepository.findByCodigo("GME-B").orElseThrow();
        assertThat(b.getTotal()).isEqualByComparingTo("120.00"); // el total no cambia
        assertThat(bitacoraRepository.findAll()).extracting(Bitacora::getAccion)
                .containsOnlyOnce("COMPRA_TICKET_APROBADA", "COMPRA_TICKET_RECHAZADA");

        // El cliente ve el estado y el motivo actualizados.
        mvc.perform(get("/cliente/compras/GME-B").with(user(principal(cliente))))
                .andExpect(content().string(Matchers.containsString("Tu solicitud no ha sido aprobada")))
                .andExpect(content().string(Matchers.containsString("Horario reservado para un grupo escolar")));
    }

    @Test
    void noSeApruebaUnaCompraCuyaVisitaYaPaso() throws Exception {
        TipoEntrada adulto = tipoRepository.save(new TipoEntrada("Adulto", "General", new BigDecimal("20.00")));
        HorarioVisita ayer = horarioRepository.save(new HorarioVisita(manana.minusDays(2), LocalTime.of(10, 0), 50));
        crearCompra("GME-VIEJA", ayer, adulto, 2);
        mvc.perform(post("/admin/compras/GME-VIEJA/aprobar").with(user(principal(admin))).with(csrf()))
                .andExpect(flash().attribute("error", Matchers.containsString("ha transcurrido")));
        assertThat(compraRepository.findByCodigo("GME-VIEJA").orElseThrow().getEstado()).isEqualTo(EstadoCompra.PENDIENTE);
    }

    // ---------- Revisión de reservas ----------

    @Test
    void aprobarYRechazarReservasLiberandoElIntervalo() throws Exception {
        Sala sala = salaRepository.save(new Sala("Sala de conferencias", "Charlas", 50, new BigDecimal("40.00"),
                "Proyector", LocalTime.of(9, 0), LocalTime.of(18, 0)));
        crearReserva("GME-RES-A", sala, 10, 12);
        crearReserva("GME-RES-B", sala, 14, 16);

        mvc.perform(post("/admin/reservas/GME-RES-A/aprobar").with(user(principal(admin))).with(csrf())
                        .param("observacion", "Aprobada, los esperamos"))
                .andExpect(flash().attributeExists("exito"));
        mvc.perform(post("/admin/reservas/GME-RES-B/rechazar").with(user(principal(admin))).with(csrf())
                        .param("observacion", "Sala en mantenimiento"))
                .andExpect(flash().attributeExists("exito"));

        assertThat(reservaRepository.findByCodigo("GME-RES-A").orElseThrow().getEstado()).isEqualTo(EstadoReserva.APROBADA);
        // 10:00 sigue ocupado (aprobada) y 14:00 vuelve a estar libre (rechazada).
        mvc.perform(get("/api/reservas/disponibilidad").param("salaId", sala.getId().toString())
                        .param("fecha", manana.toString()))
                .andExpect(jsonPath("$.bloques[?(@.inicio == '10:00')].estado").value("OCUPADO"))
                .andExpect(jsonPath("$.bloques[?(@.inicio == '14:00')].estado").value("DISPONIBLE"));
        assertThat(bitacoraRepository.findAll()).extracting(Bitacora::getAccion)
                .contains("RESERVA_SALA_APROBADA", "RESERVA_SALA_RECHAZADA");
    }

    // ---------- Utilidades ----------

    private boolean intentarBloquear(Long id, String correoAdmin) {
        try {
            adminService.bloquear(id, correoAdmin, new MockHttpServletRequest());
            return true;
        } catch (RuntimeException excepcion) {
            return false;
        }
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder crear(String correo,
            String password, Long rolId, String passwordAdmin) {
        var peticion = post("/admin/usuarios").with(user(principal(admin))).with(csrf())
                .param("nombres", "Nuevo").param("apellidos", "Usuario").param("correo", correo)
                .param("password", password).param("confirmarPassword", password).param("rolId", rolId.toString());
        return passwordAdmin == null ? peticion : peticion.param("passwordAdmin", passwordAdmin);
    }

    private MockHttpSession iniciarSesion(String correo) throws Exception {
        return (MockHttpSession) mvc.perform(formLogin("/login").userParameter("correo").user(correo).password(CLAVE))
                .andReturn().getRequest().getSession(false);
    }

    private int cupos(HorarioVisita horario) {
        return horarioVisitaService.cuposDisponibles(horarioRepository.findById(horario.getId()).orElseThrow());
    }

    private void crearCompra(String codigo, HorarioVisita horario, TipoEntrada tipo, int cantidad) {
        Compra compra = new Compra(codigo, cliente, horario, UUID.randomUUID());
        compra.agregarDetalle(tipo, cantidad);
        compraRepository.save(compra);
    }

    private void crearReserva(String codigo, Sala sala, int inicio, int fin) {
        reservaRepository.save(new ReservaSala(codigo, cliente, sala, manana, LocalTime.of(inicio, 0),
                LocalTime.of(fin, 0), 20, TipoEvento.values()[0], "Charla", null, UUID.randomUUID()));
    }

    private Usuario crearUsuario(String correo, String rol) {
        return usuarioRepository.save(new Usuario("Prueba", "Usuario", correo,
                passwordEncoder.encode(CLAVE), rolService.obtenerPorNombre(rol)));
    }

    private UsuarioAutenticado principal(Usuario usuario) {
        return new UsuarioAutenticado(usuarioRepository.findByCorreo(usuario.getCorreo()).orElseThrow());
    }
}
