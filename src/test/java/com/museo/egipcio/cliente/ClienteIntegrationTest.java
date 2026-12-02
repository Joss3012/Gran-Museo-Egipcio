package com.museo.egipcio.cliente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.museo.egipcio.dto.CompraHistorialDTO;
import com.museo.egipcio.dto.ResumenClienteDTO;
import com.museo.egipcio.model.Bitacora;
import com.museo.egipcio.model.Compra;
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
import com.museo.egipcio.service.RolService;

/** Panel del cliente contra H2 en memoria (nunca PostgreSQL real). */
@SpringBootTest
@AutoConfigureMockMvc
class ClienteIntegrationTest {

    private static final String CLAVE = "clave-segura-123";

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private CompraRepository compraRepository;
    @Autowired private ReservaSalaRepository reservaRepository;
    @Autowired private SalaRepository salaRepository;
    @Autowired private HorarioVisitaRepository horarioRepository;
    @Autowired private TipoEntradaRepository tipoRepository;
    @Autowired private BitacoraRepository bitacoraRepository;
    @Autowired private RolService rolService;
    @Autowired private PasswordEncoder passwordEncoder;

    private Usuario ana;
    private Usuario beto;
    private String compraDeBeto;

    @BeforeEach
    void preparar() {
        limpiar();
        ana = crearUsuario("ana@ejemplo.com", Rol.CLIENTE);
        beto = crearUsuario("beto@ejemplo.com", Rol.CLIENTE);

        LocalDate manana = LocalDate.now(ZoneId.of("Africa/Cairo")).plusDays(1);
        TipoEntrada adulto = tipoRepository.save(new TipoEntrada("Adulto", "General", new BigDecimal("20.00")));
        HorarioVisita horario = horarioRepository.save(new HorarioVisita(manana, LocalTime.of(10, 0), 50));
        crearCompra("GME-ANA-1", ana, horario, adulto, 2);
        crearCompra("GME-ANA-2", ana, horario, adulto, 1);
        compraDeBeto = crearCompra("GME-BETO-1", beto, horario, adulto, 3);

        // Una reserva de Ana aprobada y futura: debe aparecer en "Próximas reservas".
        Sala sala = salaRepository.save(new Sala("Sala de conferencias", "Charlas", 50, new BigDecimal("40.00"),
                "Proyector", LocalTime.of(9, 0), LocalTime.of(18, 0)));
        ReservaSala reserva = new ReservaSala("GME-RES-ANA", ana, sala, manana, LocalTime.of(10, 0),
                LocalTime.of(12, 0), 20, TipoEvento.values()[0], "Charla", null, UUID.randomUUID());
        reserva.registrarRevision(EstadoReserva.APROBADA, null, "Aprobada en prueba");
        reservaRepository.save(reserva);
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

    // ---------- Dashboard e históricos ----------

    @Test
    void elDashboardSoloCuentaLosRegistrosDelCliente() throws Exception {
        MvcResult resultado = mvc.perform(get("/cliente").with(user(principal(ana))))
                .andExpect(status().isOk()).andReturn();
        ResumenClienteDTO resumen = (ResumenClienteDTO) resultado.getModelAndView().getModel().get("resumen");

        assertThat(resumen.totalCompras()).isEqualTo(2);      // no cuenta la compra de Beto
        assertThat(resumen.totalReservas()).isEqualTo(1);
        assertThat(resumen.totalPendientes()).isEqualTo(2);   // las dos compras
        assertThat(resumen.totalAprobadas()).isEqualTo(1);    // la reserva
        assertThat(resumen.actividadReciente()).hasSize(3);
        assertThat(resumen.proximasReservas()).hasSize(1);
        assertThat(resumen.proximasVisitas()).isEmpty();      // las compras pendientes no son visitas confirmadas
    }

    @Test
    void elHistorialMuestraSoloComprasPropiasYFiltraPorEstado() throws Exception {
        assertThat(codigos(mvc.perform(get("/cliente/compras").with(user(principal(ana)))).andReturn()))
                .containsExactlyInAnyOrder("GME-ANA-1", "GME-ANA-2");
        assertThat(codigos(mvc.perform(get("/cliente/compras").param("estado", "APROBADA")
                .with(user(principal(ana)))).andReturn())).isEmpty();
        assertThat(codigos(mvc.perform(get("/cliente/compras").param("estado", "PENDIENTE")
                .with(user(principal(ana)))).andReturn())).hasSize(2);
    }

    @Test
    void lasFechasInvertidasMuestranUnErrorSinConsultar() throws Exception {
        mvc.perform(get("/cliente/compras").param("desde", "2026-05-10").param("hasta", "2026-05-01")
                        .with(user(principal(ana))))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("errorFiltro"))
                .andExpect(model().attributeDoesNotExist("pagina"));
    }

    @Test
    void unClienteNoPuedeVerElComprobanteDeOtro() throws Exception {
        mvc.perform(get("/cliente/compras/" + compraDeBeto).with(user(principal(ana))))
                .andExpect(status().isNotFound());
    }

    @Test
    void unEmpleadoNoEntraAlPanelDelCliente() throws Exception {
        Usuario empleado = crearUsuario("empleado@ejemplo.com", Rol.EMPLEADO);
        mvc.perform(get("/cliente/compras").with(user(principal(empleado)))).andExpect(status().isForbidden());
    }

    // ---------- Cambio de contraseña ----------

    @Test
    void cambioDeContrasenaCorrecto() throws Exception {
        mvc.perform(post("/cliente/seguridad/password").with(user(principal(ana))).with(csrf())
                        .param("passwordActual", CLAVE)
                        .param("nuevaPassword", "nueva-clave-456")
                        .param("confirmarPassword", "nueva-clave-456"))
                .andExpect(redirectedUrl("/login?passwordActualizada"));

        String hash = usuarioRepository.findByCorreo("ana@ejemplo.com").orElseThrow().getPasswordHash();
        assertThat(passwordEncoder.matches("nueva-clave-456", hash)).isTrue();
        assertThat(passwordEncoder.matches(CLAVE, hash)).isFalse();

        List<Bitacora> eventos = bitacoraRepository.findAll().stream()
                .filter(b -> b.getAccion().equals("CAMBIO_PASSWORD")).toList();
        assertThat(eventos).hasSize(1);
        assertThat(eventos.get(0).getDetalle()).doesNotContain("nueva-clave-456", CLAVE);
    }

    @Test
    void contrasenaActualIncorrectaNoCambiaNada() throws Exception {
        String antes = usuarioRepository.findByCorreo("ana@ejemplo.com").orElseThrow().getPasswordHash();
        mvc.perform(post("/cliente/seguridad/password").with(user(principal(ana))).with(csrf())
                        .param("passwordActual", "otra-clave-999")
                        .param("nuevaPassword", "nueva-clave-456")
                        .param("confirmarPassword", "nueva-clave-456"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("cambio", "passwordActual"));

        assertThat(usuarioRepository.findByCorreo("ana@ejemplo.com").orElseThrow().getPasswordHash()).isEqualTo(antes);
        assertThat(bitacoraRepository.findAll()).extracting(Bitacora::getAccion).contains("CAMBIO_PASSWORD_FALLIDO");
    }

    @Test
    void validacionesDeLaNuevaContrasena() throws Exception {
        // Muy corta.
        mvc.perform(post("/cliente/seguridad/password").with(user(principal(ana))).with(csrf())
                        .param("passwordActual", CLAVE).param("nuevaPassword", "corta").param("confirmarPassword", "corta"))
                .andExpect(model().attributeHasFieldErrors("cambio", "nuevaPassword"));
        // No coinciden.
        mvc.perform(post("/cliente/seguridad/password").with(user(principal(ana))).with(csrf())
                        .param("passwordActual", CLAVE).param("nuevaPassword", "nueva-clave-456")
                        .param("confirmarPassword", "otra-cosa-789"))
                .andExpect(model().attributeHasFieldErrors("cambio", "confirmarPassword"));
        // Igual a la actual.
        mvc.perform(post("/cliente/seguridad/password").with(user(principal(ana))).with(csrf())
                        .param("passwordActual", CLAVE).param("nuevaPassword", CLAVE).param("confirmarPassword", CLAVE))
                .andExpect(model().attributeHasFieldErrors("cambio", "nuevaPassword"));

        String hash = usuarioRepository.findByCorreo("ana@ejemplo.com").orElseThrow().getPasswordHash();
        assertThat(passwordEncoder.matches(CLAVE, hash)).isTrue();
    }

    @Test
    void cambiarLaContrasenaCierraTambienLasOtrasSesiones() throws Exception {
        // Dos inicios de sesión reales (por ejemplo, dos navegadores).
        MockHttpSession sesionA = (MockHttpSession) mvc.perform(formLogin("/login").userParameter("correo")
                .user("ana@ejemplo.com").password(CLAVE)).andReturn().getRequest().getSession(false);
        MockHttpSession sesionB = (MockHttpSession) mvc.perform(formLogin("/login").userParameter("correo")
                .user("ana@ejemplo.com").password(CLAVE)).andReturn().getRequest().getSession(false);
        mvc.perform(get("/cliente").session(sesionB)).andExpect(status().isOk());

        mvc.perform(post("/cliente/seguridad/password").session(sesionA).with(csrf())
                        .param("passwordActual", CLAVE).param("nuevaPassword", "nueva-clave-456")
                        .param("confirmarPassword", "nueva-clave-456"))
                .andExpect(redirectedUrl("/login?passwordActualizada"));

        // La otra sesión ya no sirve: Spring Security la envía al login.
        mvc.perform(get("/cliente").session(sesionB)).andExpect(redirectedUrl("/login?expirada"));
    }

    @Test
    void sinTokenCsrfSeRechaza() throws Exception {
        mvc.perform(post("/cliente/seguridad/password").with(user(principal(ana)))
                        .param("passwordActual", CLAVE).param("nuevaPassword", "nueva-clave-456")
                        .param("confirmarPassword", "nueva-clave-456"))
                .andExpect(status().isForbidden());
    }

    // ---------- Utilidades ----------

    @SuppressWarnings("unchecked")
    private static List<String> codigos(MvcResult resultado) {
        Page<CompraHistorialDTO> pagina = (Page<CompraHistorialDTO>) resultado.getModelAndView().getModel().get("pagina");
        return pagina.getContent().stream().map(CompraHistorialDTO::codigo).toList();
    }

    private String crearCompra(String codigo, Usuario usuario, HorarioVisita horario, TipoEntrada tipo, int cantidad) {
        Compra compra = new Compra(codigo, usuario, horario, UUID.randomUUID());
        compra.agregarDetalle(tipo, cantidad);
        compraRepository.save(compra);
        return codigo;
    }

    private Usuario crearUsuario(String correo, String rol) {
        return usuarioRepository.save(new Usuario("Prueba", "Usuario", correo,
                passwordEncoder.encode(CLAVE), rolService.obtenerPorNombre(rol)));
    }

    private UsuarioAutenticado principal(Usuario usuario) {
        return new UsuarioAutenticado(usuarioRepository.findByCorreo(usuario.getCorreo()).orElseThrow());
    }
}
