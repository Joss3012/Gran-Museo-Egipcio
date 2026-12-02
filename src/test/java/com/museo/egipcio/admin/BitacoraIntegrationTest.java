package com.museo.egipcio.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.museo.egipcio.model.AccionBitacora;
import com.museo.egipcio.model.Bitacora;
import com.museo.egipcio.model.ModuloAuditoria;
import com.museo.egipcio.model.ResultadoAuditoria;
import com.museo.egipcio.model.Rol;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.BitacoraRepository;
import com.museo.egipcio.repository.UsuarioRepository;
import com.museo.egipcio.security.UsuarioAutenticado;
import com.museo.egipcio.service.BitacoraService;
import com.museo.egipcio.service.BitacoraService.FilaBitacora;
import com.museo.egipcio.service.RolService;

/** Interfaz de bitácora contra H2 en memoria (nunca PostgreSQL real). */
@SpringBootTest
@AutoConfigureMockMvc
class BitacoraIntegrationTest {

    private static final String CLAVE = "clave-segura-123";

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private BitacoraRepository bitacoraRepository;
    @Autowired private BitacoraService bitacoraService;
    @Autowired private RolService rolService;
    @Autowired private PasswordEncoder passwordEncoder;

    private Usuario admin;
    private Usuario cliente;
    private Usuario empleado;

    @BeforeEach
    void preparar() {
        limpiar();
        admin = crearUsuario("admin@ejemplo.com", Rol.ADMINISTRADOR);
        cliente = crearUsuario("cliente@ejemplo.com", Rol.CLIENTE);
        empleado = crearUsuario("empleado@ejemplo.com", Rol.EMPLEADO);
        registrar(cliente, AccionBitacora.COMPRA_TICKET_REGISTRADA, "Compra GME-1 registrada", "192.0.2.10");
        registrar(empleado, AccionBitacora.EXPOSICION_ACTUALIZADA, "Exposición ID 5 actualizada: nombre", "192.0.2.20");
        registrar(admin, AccionBitacora.USUARIO_BLOQUEADO, "Usuario ID 9 bloqueado por el administrador", "192.0.2.30");
        registrar(null, AccionBitacora.ACCESO_DENEGADO, "GET /admin", "192.0.2.40");
    }

    @AfterEach
    void limpiar() {
        bitacoraRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    @Test
    void soloElAdministradorConsultaYExportaLaBitacora() throws Exception {
        mvc.perform(get("/admin/bitacora").with(user(principal(admin)))).andExpect(status().isOk());
        mvc.perform(get("/admin/bitacora").with(user(principal(empleado)))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/bitacora").with(user(principal(cliente)))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/bitacora")).andExpect(status().is3xxRedirection());
        mvc.perform(post("/admin/bitacora/exportar").with(user(principal(admin)))).andExpect(status().isForbidden()); // sin CSRF
        mvc.perform(post("/admin/bitacora/exportar").with(user(principal(empleado))).with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    void losFiltrosSeCombinanYSeAplicanEnLaBase() throws Exception {
        assertThat(filas("modulo", "COMPRAS")).extracting(FilaBitacora::accion).containsExactly("COMPRA_TICKET_REGISTRADA");
        assertThat(filas("rol", "EMPLEADO")).extracting(FilaBitacora::accion).containsExactly("EXPOSICION_ACTUALIZADA");
        assertThat(filas("resultado", "DENEGADO")).extracting(FilaBitacora::accion).containsExactly("ACCESO_DENEGADO");
        assertThat(filas("usuario", "cliente@")).hasSize(1);
        assertThat(filas("ip", "192.0.2.30")).extracting(FilaBitacora::accion).containsExactly("USUARIO_BLOQUEADO");
        assertThat(filas("accion", "USUARIO_BLOQUEADO")).hasSize(1);
        assertThat(filas("desde", "2020-01-01", "hasta", "2020-01-31")).isEmpty();
        // La operación administrativa es EXITOSA aunque el usuario afectado quede bloqueado.
        assertThat(filas("accion", "USUARIO_BLOQUEADO").get(0).resultado()).isEqualTo("EXITOSO");

        mvc.perform(get("/admin/bitacora").param("ip", "<script>").with(user(principal(admin))))
                .andExpect(model().attributeExists("errorFiltro"));
        mvc.perform(get("/admin/bitacora").param("desde", "2026-05-10").param("hasta", "2026-05-01").with(user(principal(admin))))
                .andExpect(model().attributeExists("errorFiltro"));
    }

    @Test
    void elRolHistoricoNoCambiaAunqueCambieElRolDelUsuario() throws Exception {
        cliente.cambiarRol(rolService.obtenerPorNombre(Rol.EMPLEADO));
        usuarioRepository.save(cliente);
        FilaBitacora compra = filas("accion", "COMPRA_TICKET_REGISTRADA").get(0);
        assertThat(compra.rol()).isEqualTo("CLIENTE");
    }

    @Test
    void unLoginFallidoQuedaComoAnonimoYFallido() throws Exception {
        mvc.perform(formLogin("/login").userParameter("correo").user("cliente@ejemplo.com").password("clave-equivocada-77"));
        Bitacora evento = bitacoraRepository.findAll().stream()
                .filter(b -> b.getAccion().equals("LOGIN_FALLIDO")).findFirst().orElseThrow();
        assertThat(evento.getRolResponsable()).isEqualTo("ANONIMO");
        assertThat(evento.getIpCliente()).isNotBlank();
        assertThat(evento.getDetalle()).doesNotContain("clave-equivocada-77");
        assertThat(AccionBitacora.LOGIN_FALLIDO.getResultado()).isEqualTo(ResultadoAuditoria.FALLIDO);
        assertThat(AccionBitacora.LOGIN_FALLIDO.getModulo()).isEqualTo(ModuloAuditoria.AUTENTICACION);
    }

    @Test
    void laExportacionRespetaLosFiltrosEscapaElCsvYQuedaAuditada() throws Exception {
        registrar(cliente, AccionBitacora.COMPRA_TICKET_REGISTRADA, "=HYPERLINK(\"http://x\") con \"comillas\" y tildes áé", "192.0.2.10");
        MvcResult resultado = mvc.perform(post("/admin/bitacora/exportar").with(user(principal(admin))).with(csrf())
                        .param("modulo", "COMPRAS"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
                .andReturn();
        String csv = new String(resultado.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        List<String> lineas = csv.lines().toList();
        assertThat(lineas).hasSize(3); // encabezado + 2 compras (el filtro excluye los demás módulos)
        assertThat(csv).contains("\"'=HYPERLINK(\"\"http://x\"\") con \"\"comillas\"\" y tildes áé\"");
        assertThat(csv).doesNotContain("BITACORA_EXPORTADA"); // el propio evento no entra en el archivo

        List<Bitacora> exportaciones = bitacoraRepository.findAll().stream()
                .filter(b -> b.getAccion().equals("BITACORA_EXPORTADA")).toList();
        assertThat(exportaciones).hasSize(1);
        assertThat(exportaciones.get(0).getDetalle()).contains("2 eventos").contains("módulo=COMPRAS");
        assertThat(exportaciones.get(0).getUsuario().getId()).isEqualTo(admin.getId());
    }

    @Test
    void exportarSinResultadosMuestraUnMensaje() throws Exception {
        mvc.perform(post("/admin/bitacora/exportar").with(user(principal(admin))).with(csrf())
                        .param("desde", "2020-01-01").param("hasta", "2020-01-02"))
                .andExpect(status().is3xxRedirection());
        assertThat(bitacoraRepository.findAll()).noneMatch(b -> b.getAccion().equals("BITACORA_EXPORTADA"));
    }

    @Test
    void elDetalleDeUnEventoSeMuestraYUnIdInexistenteDa404() throws Exception {
        Long id = bitacoraRepository.findAll().get(0).getId();
        mvc.perform(get("/admin/bitacora/" + id).with(user(principal(admin)))).andExpect(status().isOk());
        mvc.perform(get("/admin/bitacora/999999").with(user(principal(admin)))).andExpect(status().isNotFound());
    }

    // ---------- Utilidades ----------

    @SuppressWarnings("unchecked")
    private List<FilaBitacora> filas(String... parametros) throws Exception {
        var peticion = get("/admin/bitacora").with(user(principal(admin)));
        for (int i = 0; i < parametros.length; i += 2) {
            peticion = peticion.param(parametros[i], parametros[i + 1]);
        }
        MvcResult resultado = mvc.perform(peticion).andExpect(status().isOk()).andReturn();
        return ((Page<FilaBitacora>) resultado.getModelAndView().getModel().get("pagina")).getContent();
    }

    private void registrar(Usuario usuario, AccionBitacora accion, String detalle, String ip) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(ip);
        bitacoraService.registrar(usuario, accion, detalle, request);
    }

    private Usuario crearUsuario(String correo, String rol) {
        return usuarioRepository.save(new Usuario("Prueba", "Usuario", correo,
                passwordEncoder.encode(CLAVE), rolService.obtenerPorNombre(rol)));
    }

    private UsuarioAutenticado principal(Usuario usuario) {
        return new UsuarioAutenticado(usuarioRepository.findByCorreo(usuario.getCorreo()).orElseThrow());
    }
}
