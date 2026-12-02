package com.museo.egipcio.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.museo.egipcio.model.Bitacora;
import com.museo.egipcio.model.Rol;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.BitacoraRepository;
import com.museo.egipcio.repository.UsuarioRepository;
import com.museo.egipcio.service.RolService;

/** Pruebas de extremo a extremo de seguridad contra H2 en memoria (nunca PostgreSQL real). */
@SpringBootTest
@AutoConfigureMockMvc
class AutenticacionIntegrationTest {

    private static final String PASSWORD = "clave-segura-123";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private BitacoraRepository bitacoraRepository;
    @Autowired
    private RolService rolService;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired private com.museo.egipcio.repository.ReservaSalaRepository reservaSalaRepository;
    @Autowired
    private com.museo.egipcio.repository.CompraRepository compraRepository;

    @BeforeEach
    void limpiar() {
        bitacoraRepository.deleteAll();
        reservaSalaRepository.deleteAll();
        compraRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    // ---------- Registro ----------

    @Test
    void registroValidoCreaClienteConHashBcryptYLoRegistraEnBitacora() throws Exception {
        mvc.perform(registro("Ana María", "Pérez", "  Ana@Ejemplo.COM ", PASSWORD, PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registrado="));

        Usuario usuario = usuarioRepository.findByCorreo("ana@ejemplo.com").orElseThrow();
        assertThat(usuario.getRol().getNombre()).isEqualTo(Rol.CLIENTE);
        assertThat(usuario.isBloqueado()).isFalse();
        assertThat(usuario.getFechaRegistro()).isNotNull();
        assertThat(usuario.getPasswordHash()).startsWith("$2").isNotEqualTo(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, usuario.getPasswordHash())).isTrue();
        assertThat(acciones()).containsExactly("REGISTRO_USUARIO");
    }

    @Test
    void parametrosExtraNoPermitenEscalarPrivilegios() throws Exception {
        mvc.perform(registro("Eva", "Ruiz", "eva@ejemplo.com", PASSWORD, PASSWORD)
                .param("rol", "ADMINISTRADOR")
                .param("rol.nombre", "ADMINISTRADOR")
                .param("bloqueado", "true")
                .param("id", "1"))
                .andExpect(status().is3xxRedirection());

        Usuario usuario = usuarioRepository.findByCorreo("eva@ejemplo.com").orElseThrow();
        assertThat(usuario.getRol().getNombre()).isEqualTo(Rol.CLIENTE);
        assertThat(usuario.isBloqueado()).isFalse();
    }

    @Test
    void rechazaCorreoDuplicadoAunqueCambienMayusculasYEspacios() throws Exception {
        crearUsuario("dup@ejemplo.com", Rol.CLIENTE, false);

        mvc.perform(registro("Otro", "Usuario", " DUP@ejemplo.com", PASSWORD, PASSWORD))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/registro"))
                .andExpect(model().attributeHasFieldErrors("registro", "correo"));
        assertThat(usuarioRepository.count()).isEqualTo(1);
    }

    @Test
    void rechazaCorreoInvalidoPasswordCortaYConfirmacionDistinta() throws Exception {
        mvc.perform(registro("Luis", "Mora", "no-es-correo", "corta", "otra"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registro", "correo", "password", "confirmarPassword"));
        assertThat(usuarioRepository.count()).isZero();
    }

    @Test
    void rechazaPasswordQueSuperaElLimiteDeBcrypt() throws Exception {
        String larga = "ñ".repeat(37); // 74 bytes en UTF-8
        mvc.perform(registro("Luis", "Mora", "luis@ejemplo.com", larga, larga))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registro", "password"));
        assertThat(usuarioRepository.count()).isZero();
    }

    @Test
    void respuestaDeVerificacionIncorrectaImpideElRegistro() throws Exception {
        mvc.perform(post("/registro").with(csrf())
                .sessionAttr("verificacionRegistro", 7).param("respuestaVerificacion", "8")
                .param("nombres", "Bot").param("apellidos", "Automatico").param("correo", "bot@ejemplo.com")
                .param("password", PASSWORD).param("confirmarPassword", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registro", "respuestaVerificacion"));
        assertThat(usuarioRepository.count()).isZero();
    }

    @Test
    void sinVerificacionNoSeRevelaSiUnCorreoExiste() throws Exception {
        crearUsuario("existe@ejemplo.com", Rol.CLIENTE, false);

        mvc.perform(post("/registro").with(csrf())
                .param("nombres", "Bot").param("apellidos", "Automatico").param("correo", "existe@ejemplo.com")
                .param("password", PASSWORD).param("confirmarPassword", PASSWORD).param("respuestaVerificacion", "1"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registro", "respuestaVerificacion"))
                .andExpect(result -> {
                    var errores = (org.springframework.validation.BindingResult) result.getModelAndView().getModel()
                            .get("org.springframework.validation.BindingResult.registro");
                    // El campo correo no recibe el aviso de "ya registrado".
                    assertThat(errores.hasFieldErrors("correo")).isFalse();
                });
    }

    @Test
    void registroSinTokenCsrfEsRechazado() throws Exception {
        mvc.perform(post("/registro")
                .param("nombres", "Sin").param("apellidos", "Token").param("correo", "csrf@ejemplo.com")
                .param("password", PASSWORD).param("confirmarPassword", PASSWORD))
                .andExpect(status().isForbidden());
        assertThat(usuarioRepository.count()).isZero();
    }

    // ---------- Inicio de sesión ----------

    @Test
    void loginRedirigeSegunElRolYRenuevaLaSesion() throws Exception {
        crearUsuario("cliente@ejemplo.com", Rol.CLIENTE, false);
        crearUsuario("empleado@ejemplo.com", Rol.EMPLEADO, false);
        crearUsuario("admin@ejemplo.com", Rol.ADMINISTRADOR, false);

        MockHttpSession sesion = new MockHttpSession();
        String idAntes = sesion.getId();
        MvcResult resultado = mvc.perform(login("Cliente@Ejemplo.com", PASSWORD).session(sesion))
                .andExpect(redirectedUrl("/cliente")).andReturn();
        assertThat(resultado.getRequest().getSession().getId()).isNotEqualTo(idAntes);

        mvc.perform(login("empleado@ejemplo.com", PASSWORD)).andExpect(redirectedUrl("/empleado"));
        mvc.perform(login("admin@ejemplo.com", PASSWORD)).andExpect(redirectedUrl("/admin"));
        assertThat(acciones()).containsOnly("LOGIN_EXITOSO").hasSize(3);
    }

    @Test
    void loginFallidoMuestraErrorGenericoYQuedaEnBitacora() throws Exception {
        crearUsuario("cliente@ejemplo.com", Rol.CLIENTE, false);

        mvc.perform(login("cliente@ejemplo.com", "incorrecta-123")).andExpect(redirectedUrl("/login?error"));
        mvc.perform(login("nadie@ejemplo.com", PASSWORD)).andExpect(redirectedUrl("/login?error"));

        List<Bitacora> eventos = bitacoraRepository.findAll();
        assertThat(eventos).extracting(Bitacora::getAccion).containsOnly("LOGIN_FALLIDO").hasSize(2);
        assertThat(eventos).extracting(Bitacora::getDetalle)
                .containsExactlyInAnyOrder("Contraseña incorrecta", "Correo no registrado");
        assertThat(eventos).allSatisfy(e -> {
            assertThat(e.getIpCliente()).isNotBlank();
            assertThat(e.getFechaHora()).isNotNull();
            assertThat(e.getDetalle()).doesNotContain(PASSWORD, "incorrecta-123");
        });
    }

    @Test
    void usuarioBloqueadoNoPuedeAutenticarse() throws Exception {
        crearUsuario("bloqueado@ejemplo.com", Rol.CLIENTE, true);

        mvc.perform(login("bloqueado@ejemplo.com", PASSWORD)).andExpect(redirectedUrl("/login?error"));
        assertThat(acciones()).containsExactly("ACCESO_CUENTA_BLOQUEADA");
    }

    // ---------- Autorización ----------

    @Test
    void rutasPublicasNoRequierenSesion() throws Exception {
        for (String ruta : List.of("/", "/galeria", "/historia", "/login", "/registro", "/tickets", "/reservas")) {
            mvc.perform(get(ruta)).andExpect(status().isOk());
        }
    }

    @Test
    void invitadoEsEnviadoAlLoginDesdeRutasPrivadas() throws Exception {
        for (String ruta : List.of("/cliente", "/empleado", "/admin")) {
            mvc.perform(get(ruta)).andExpect(redirectedUrl("/login"));
        }
    }

    @Test
    void cadaRolAccedeSoloASuPanel() throws Exception {
        UsuarioAutenticado cliente = new UsuarioAutenticado(crearUsuario("c@ejemplo.com", Rol.CLIENTE, false));
        UsuarioAutenticado empleado = new UsuarioAutenticado(crearUsuario("e@ejemplo.com", Rol.EMPLEADO, false));
        UsuarioAutenticado admin = new UsuarioAutenticado(crearUsuario("a@ejemplo.com", Rol.ADMINISTRADOR, false));

        mvc.perform(get("/cliente").with(user(cliente))).andExpect(status().isOk());
        mvc.perform(get("/empleado").with(user(cliente))).andExpect(status().isForbidden());
        mvc.perform(get("/admin").with(user(cliente))).andExpect(status().isForbidden())
                .andExpect(forwardedUrl("/acceso-denegado"));

        mvc.perform(get("/empleado").with(user(empleado))).andExpect(status().isOk());
        mvc.perform(get("/admin").with(user(empleado))).andExpect(status().isForbidden());
        mvc.perform(get("/cliente").with(user(empleado))).andExpect(status().isForbidden());

        mvc.perform(get("/admin").with(user(admin))).andExpect(status().isOk());
        mvc.perform(get("/cliente").with(user(admin))).andExpect(status().isForbidden());

        List<Bitacora> denegados = bitacoraRepository.findAll();
        assertThat(denegados).extracting(Bitacora::getAccion).containsOnly("ACCESO_DENEGADO").hasSize(5);
        assertThat(denegados).extracting(Bitacora::getDetalle).contains("GET /admin", "GET /empleado");
    }

    @Test
    void rutasNoClasificadasNoQuedanExpuestas() throws Exception {
        mvc.perform(get("/ruta-inexistente")).andExpect(redirectedUrl("/login"));
    }

    // ---------- Cierre de sesión ----------

    @Test
    void logoutInvalidaLaSesionYQuedaEnBitacora() throws Exception {
        UsuarioAutenticado cliente = new UsuarioAutenticado(crearUsuario("c@ejemplo.com", Rol.CLIENTE, false));

        mvc.perform(post("/logout").with(user(cliente)).with(csrf()))
                .andExpect(redirectedUrl("/login?logout"));
        assertThat(acciones()).containsExactly("LOGOUT");

        mvc.perform(get("/logout").with(user(cliente))).andExpect(status().isForbidden());
    }

    // ---------- Utilidades ----------

    private Usuario crearUsuario(String correo, String rol, boolean bloqueado) {
        Usuario usuario = new Usuario("Prueba", "Usuario", correo, passwordEncoder.encode(PASSWORD),
                rolService.obtenerPorNombre(rol));
        usuario.setBloqueado(bloqueado);
        return usuarioRepository.save(usuario);
    }

    private List<String> acciones() {
        return bitacoraRepository.findAll().stream().map(Bitacora::getAccion).toList();
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder registro(
            String nombres, String apellidos, String correo, String password, String confirmar) {
        return post("/registro").with(csrf())
                .sessionAttr("verificacionRegistro", 7).param("respuestaVerificacion", "7")
                .param("nombres", nombres).param("apellidos", apellidos).param("correo", correo)
                .param("password", password).param("confirmarPassword", confirmar);
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder login(
            String correo, String password) {
        return post("/login").with(csrf()).param("correo", correo).param("password", password);
    }
}
