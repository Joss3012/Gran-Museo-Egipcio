package com.museo.egipcio.tickets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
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

import javax.imageio.ImageIO;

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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.museo.egipcio.dto.EntradaSeleccionadaDTO;
import com.museo.egipcio.dto.SolicitudCompraDTO;
import com.museo.egipcio.model.Bitacora;
import com.museo.egipcio.model.Compra;
import com.museo.egipcio.model.EstadoCompra;
import com.museo.egipcio.model.HorarioVisita;
import com.museo.egipcio.model.Rol;
import com.museo.egipcio.model.TipoEntrada;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.BitacoraRepository;
import com.museo.egipcio.repository.CompraRepository;
import com.museo.egipcio.repository.HorarioVisitaRepository;
import com.museo.egipcio.repository.TipoEntradaRepository;
import com.museo.egipcio.repository.UsuarioRepository;
import com.museo.egipcio.security.UsuarioAutenticado;
import com.museo.egipcio.service.CompraService;
import com.museo.egipcio.service.CompraService.CompraException;
import com.museo.egipcio.service.HorarioVisitaService;
import com.museo.egipcio.service.RolService;

/** Compra de tickets de extremo a extremo contra H2 en memoria (nunca PostgreSQL real). */
@SpringBootTest
@AutoConfigureMockMvc
class CompraIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private CompraService compraService;
    @Autowired private HorarioVisitaService horarioVisitaService;
    @Autowired private CompraRepository compraRepository;
    @Autowired private HorarioVisitaRepository horarioRepository;
    @Autowired private TipoEntradaRepository tipoRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private BitacoraRepository bitacoraRepository;
    @Autowired private RolService rolService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private com.museo.egipcio.repository.ReservaSalaRepository reservaSalaRepository;

    private TipoEntrada adulto;
    private TipoEntrada estudiante;
    private HorarioVisita horario;
    private Usuario cliente;

    @BeforeEach
    void preparar() {
        limpiar();
        adulto = tipoRepository.save(new TipoEntrada("Adulto", "Entrada general", new BigDecimal("20.00")));
        estudiante = tipoRepository.save(new TipoEntrada("Estudiante", "Con carné", new BigDecimal("12.00")));
        // Mañana en la hora del museo: siempre es un horario futuro.
        LocalDate manana = LocalDate.now(ZoneId.of("Africa/Cairo")).plusDays(1);
        horario = horarioRepository.save(new HorarioVisita(manana, LocalTime.of(10, 0), 5));
        cliente = crearUsuario("cliente@ejemplo.com", Rol.CLIENTE);
    }

    @AfterEach
    void limpiar() {
        bitacoraRepository.deleteAll();
        reservaSalaRepository.deleteAll();
        compraRepository.deleteAll();
        horarioRepository.deleteAll();
        tipoRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    @Autowired private org.springframework.jdbc.core.JdbcTemplate jdbc;

    @Test
    void laHoraSeGuardaTalCualSinDependerDeLaZonaDelServidor() {
        // Lectura directa por JDBC: la columna TIME debe contener 10:00, no una hora desplazada.
        String guardada = jdbc.queryForObject("SELECT CAST(hora AS VARCHAR) FROM horarios_visita WHERE id = ?",
                String.class, horario.getId());
        assertThat(guardada).startsWith("10:00");
    }

    // ---------- Consulta pública ----------

    @Test
    void laApiPublicaMuestraCuposYFechasDisponibles() throws Exception {
        mvc.perform(get("/api/tickets/horarios").param("fecha", horario.getFecha().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].hora").value("10:00"))
                .andExpect(jsonPath("$[0].cuposDisponibles").value(5))
                .andExpect(jsonPath("$[0].disponible").value(true));
        mvc.perform(get("/api/tickets/fechas"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(horario.getFecha().toString())));
        mvc.perform(get("/api/tickets/horarios").param("fecha", "2000-01-01"))
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void laPaginaDeTicketsMuestraLosTiposDesdeLaBase() throws Exception {
        mvc.perform(get("/tickets"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("data-precio-centavos=\"2000\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Debes iniciar sesión para confirmar tu compra")));
    }

    // ---------- Compra ----------

    @Test
    void compraValidaCalculaElTotalEnElServidorYQuedaPendienteConBitacora() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        UUID token = obtenerToken(cliente, sesion);

        String destino = mvc.perform(compra(cliente, sesion, token, adulto, 2, estudiante, 1)
                        // Datos manipulados que el servidor debe ignorar:
                        .param("total", "1.00").param("estado", "APROBADA")
                        .param("usuarioId", "999").param("entradas[0].precioUnitario", "0.01"))
                .andExpect(redirectedUrlPattern("/cliente/compras/GME-*"))
                .andReturn().getResponse().getRedirectedUrl();

        Compra compra = compraRepository.findByCodigo(destino.substring(destino.lastIndexOf('/') + 1)).orElseThrow();
        assertThat(compra.getCodigo()).matches("GME-[0-9A-F]{8}-[0-9A-F]{4}");
        assertThat(compra.getEstado()).isEqualTo(EstadoCompra.PENDIENTE);
        assertThat(compra.getUsuario().getCorreo()).isEqualTo("cliente@ejemplo.com");
        assertThat(compra.getTotal()).isEqualByComparingTo("52.00");
        assertThat(compra.getDetalles()).hasSize(2);
        assertThat(horarioVisitaService.horariosDe(horario.getFecha()).get(0).cuposDisponibles()).isEqualTo(2);

        List<Bitacora> eventos = bitacoraRepository.findAll();
        assertThat(eventos).extracting(Bitacora::getAccion).containsExactly("COMPRA_TICKET_REGISTRADA");
        assertThat(eventos.get(0).getDetalle()).contains(compra.getCodigo(), "3 entradas", "PENDIENTE");
        assertThat(eventos.get(0).getIpCliente()).isNotBlank();
    }

    @Test
    void reenviarElMismoTokenDevuelveLaMismaCompraSinDuplicar() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        UUID token = obtenerToken(cliente, sesion);

        String primero = mvc.perform(compra(cliente, sesion, token, adulto, 1, null, 0))
                .andReturn().getResponse().getRedirectedUrl();
        String segundo = mvc.perform(compra(cliente, sesion, token, adulto, 1, null, 0))
                .andReturn().getResponse().getRedirectedUrl();

        assertThat(segundo).isEqualTo(primero);
        assertThat(compraRepository.count()).isEqualTo(1);
        assertThat(bitacoraRepository.count()).isEqualTo(1);

        // El mismo token con datos distintos se rechaza.
        mvc.perform(compra(cliente, sesion, token, adulto, 2, null, 0))
                .andExpect(redirectedUrl("/tickets")).andExpect(flash().attributeExists("errorCompra"));
        assertThat(compraRepository.count()).isEqualTo(1);
    }

    @Test
    void rechazaTokensQueElServidorNoEmitio() throws Exception {
        mvc.perform(compra(cliente, new MockHttpSession(), UUID.randomUUID(), adulto, 1, null, 0))
                .andExpect(redirectedUrl("/tickets")).andExpect(flash().attributeExists("errorCompra"));
        assertThat(compraRepository.count()).isZero();
    }

    @Test
    void rechazaCuposInsuficientesMaximoDeEntradasYTiposInactivos() throws Exception {
        MockHttpSession sesion = new MockHttpSession();

        mvc.perform(compra(cliente, sesion, obtenerToken(cliente, sesion), adulto, 6, null, 0))
                .andExpect(flash().attribute("errorCompra", "El horario seleccionado ya no tiene suficientes cupos"));

        horarioRepository.save(new HorarioVisita(horario.getFecha(), LocalTime.of(12, 0), 50));
        HorarioVisita grande = horarioRepository.findByFechaAndActivoTrueOrderByHora(horario.getFecha()).get(1);
        mvc.perform(post("/cliente/compras").with(user(principal(cliente))).with(csrf()).session(sesion)
                        .param("horarioId", grande.getId().toString())
                        .param("tokenOperacion", obtenerToken(cliente, sesion).toString())
                        .param("entradas[0].tipoEntradaId", adulto.getId().toString())
                        .param("entradas[0].cantidad", "11"))
                .andExpect(flash().attribute("errorCompra", "Puedes comprar como máximo 10 entradas por compra"));

        estudiante.setActivo(false);
        tipoRepository.save(estudiante);
        mvc.perform(compra(cliente, sesion, obtenerToken(cliente, sesion), estudiante, 1, null, 0))
                .andExpect(flash().attribute("errorCompra", "El tipo de entrada ya no se encuentra disponible"));

        mvc.perform(compra(cliente, sesion, obtenerToken(cliente, sesion), null, 0, null, 0))
                .andExpect(flash().attributeExists("errorCompra"));
        assertThat(compraRepository.count()).isZero();
        assertThat(bitacoraRepository.count()).isZero();
    }

    @Test
    void cuentaBloqueadaNoPuedeComprarAunqueConserveLaSesion() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        UUID token = obtenerToken(cliente, sesion);
        cliente.setBloqueado(true);
        usuarioRepository.save(cliente);

        mvc.perform(compra(cliente, sesion, token, adulto, 1, null, 0))
                .andExpect(flash().attribute("errorCompra", "Tu cuenta no se encuentra habilitada para realizar compras"));
        assertThat(compraRepository.count()).isZero();
    }

    @Test
    void laSeleccionDelInvitadoSeRecuperaTrasIniciarSesion() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        mvc.perform(post("/tickets/borrador").with(csrf()).session(sesion)
                        .param("fecha", horario.getFecha().toString())
                        .param("horarioId", horario.getId().toString())
                        .param("entradas[0].tipoEntradaId", adulto.getId().toString())
                        .param("entradas[0].cantidad", "2"))
                .andExpect(redirectedUrl("/login?continuar"));

        mvc.perform(post("/login").with(csrf()).session(sesion)
                        .param("correo", "cliente@ejemplo.com").param("password", "clave-segura-123"))
                .andExpect(redirectedUrl("/tickets"));

        var modelo = mvc.perform(get("/tickets").with(user(principal(cliente))).session(sesion))
                .andReturn().getModelAndView().getModel();
        var borrador = (com.museo.egipcio.controller.TicketController.BorradorTickets) modelo.get("borrador");
        assertThat(borrador.horarioId()).isEqualTo(horario.getId());
        assertThat(borrador.cantidades()).isEqualTo(adulto.getId() + ":2");

        // Se entrega una sola vez.
        assertThat(mvc.perform(get("/tickets").with(user(principal(cliente))).session(sesion))
                .andReturn().getModelAndView().getModel().get("borrador")).isNull();
    }

    @Test
    void unEmpleadoQueIniciaSesionNoEsEnviadoATickets() throws Exception {
        crearUsuario("empleado2@ejemplo.com", Rol.EMPLEADO);
        MockHttpSession sesion = new MockHttpSession();
        mvc.perform(post("/tickets/borrador").with(csrf()).session(sesion)
                .param("fecha", horario.getFecha().toString()).param("horarioId", horario.getId().toString()));
        mvc.perform(post("/login").with(csrf()).session(sesion)
                        .param("correo", "empleado2@ejemplo.com").param("password", "clave-segura-123"))
                .andExpect(redirectedUrl("/empleado"));
    }

    // ---------- Seguridad ----------

    @Test
    void soloLosClientesPuedenCrearComprasYSeExigeCsrf() throws Exception {
        Usuario empleado = crearUsuario("empleado@ejemplo.com", Rol.EMPLEADO);
        Usuario admin = crearUsuario("admin@ejemplo.com", Rol.ADMINISTRADOR);

        mvc.perform(post("/cliente/compras").with(csrf()).param("horarioId", horario.getId().toString()))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(post("/cliente/compras").with(user(principal(empleado))).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/cliente/compras").with(user(principal(admin))).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/cliente/compras").with(user(principal(cliente)))
                        .param("horarioId", horario.getId().toString()))
                .andExpect(status().isForbidden());
        assertThat(compraRepository.count()).isZero();
    }

    @Test
    void elComprobanteYElQrSoloLosVeSuPropietario() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        String destino = mvc.perform(compra(cliente, sesion, obtenerToken(cliente, sesion), adulto, 1, null, 0))
                .andReturn().getResponse().getRedirectedUrl();
        String codigo = destino.substring(destino.lastIndexOf('/') + 1);
        Usuario otro = crearUsuario("otro@ejemplo.com", Rol.CLIENTE);

        mvc.perform(get(destino).with(user(principal(cliente))))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(codigo)))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("PENDIENTE")));
        mvc.perform(get(destino).with(user(principal(otro)))).andExpect(status().isNotFound());
        mvc.perform(get(destino + "/qr").with(user(principal(otro)))).andExpect(status().isNotFound());

        byte[] png = mvc.perform(get(destino + "/qr").with(user(principal(cliente))))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andReturn().getResponse().getContentAsByteArray();
        BufferedImage imagen = ImageIO.read(new ByteArrayInputStream(png));
        String leido = new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(
                new BufferedImageLuminanceSource(imagen)))).getText();
        assertThat(leido).isEqualTo("GME:COMPRA:" + codigo);

        // Recargar el comprobante no crea compras ni eventos nuevos.
        mvc.perform(get(destino).with(user(principal(cliente)))).andExpect(status().isOk());
        assertThat(compraRepository.count()).isEqualTo(1);
        assertThat(bitacoraRepository.count()).isEqualTo(1);
    }

    // ---------- Concurrencia ----------

    @Test
    void dosComprasSimultaneasNoSobrevendenLosUltimosCupos() throws Exception {
        Callable<String> comprar = () -> {
            SolicitudCompraDTO solicitud = new SolicitudCompraDTO();
            solicitud.setHorarioId(horario.getId());
            solicitud.setTokenOperacion(UUID.randomUUID());
            solicitud.setEntradas(List.of(new EntradaSeleccionadaDTO(adulto.getId(), 3)));
            try {
                return compraService.crearCompra(solicitud, cliente.getCorreo(), true, new MockHttpServletRequest());
            } catch (CompraException excepcion) {
                return "RECHAZADA";
            }
        };
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        List<Future<String>> resultados = hilos.invokeAll(List.of(comprar, comprar));
        hilos.shutdown();

        long exitosas = resultados.stream().filter(r -> !resultadoDe(r).equals("RECHAZADA")).count();
        assertThat(exitosas).isEqualTo(1); // capacidad 5: solo cabe una compra de 3
        assertThat(compraRepository.count()).isEqualTo(1);
        assertThat(horarioVisitaService.horariosDe(horario.getFecha()).get(0).cuposDisponibles()).isEqualTo(2);
    }

    // ---------- Utilidades ----------

    private static String resultadoDe(Future<String> futuro) {
        try {
            return futuro.get();
        } catch (Exception excepcion) {
            throw new IllegalStateException(excepcion);
        }
    }

    private UUID obtenerToken(Usuario usuario, MockHttpSession sesion) throws Exception {
        return (UUID) mvc.perform(get("/tickets").with(user(principal(usuario))).session(sesion))
                .andReturn().getModelAndView().getModel().get("tokenOperacion");
    }

    private MockHttpServletRequestBuilder compra(Usuario usuario, MockHttpSession sesion, UUID token,
            TipoEntrada tipo1, int cantidad1, TipoEntrada tipo2, int cantidad2) {
        MockHttpServletRequestBuilder peticion = post("/cliente/compras")
                .with(user(principal(usuario))).with(csrf()).session(sesion)
                .param("horarioId", horario.getId().toString())
                .param("tokenOperacion", token.toString());
        if (tipo1 != null) {
            peticion.param("entradas[0].tipoEntradaId", tipo1.getId().toString())
                    .param("entradas[0].cantidad", String.valueOf(cantidad1));
        }
        if (tipo2 != null) {
            peticion.param("entradas[1].tipoEntradaId", tipo2.getId().toString())
                    .param("entradas[1].cantidad", String.valueOf(cantidad2));
        }
        return peticion;
    }

    private Usuario crearUsuario(String correo, String rol) {
        return usuarioRepository.save(new Usuario("Prueba", "Usuario", correo,
                passwordEncoder.encode("clave-segura-123"), rolService.obtenerPorNombre(rol)));
    }

    private UsuarioAutenticado principal(Usuario usuario) {
        return new UsuarioAutenticado(usuarioRepository.findByCorreo(usuario.getCorreo()).orElseThrow());
    }
}
