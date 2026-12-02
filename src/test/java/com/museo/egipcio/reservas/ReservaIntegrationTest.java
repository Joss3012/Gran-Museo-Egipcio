package com.museo.egipcio.reservas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.museo.egipcio.dto.SolicitudReservaDTO;
import com.museo.egipcio.model.Bitacora;
import com.museo.egipcio.model.EstadoReserva;
import com.museo.egipcio.model.ReservaSala;
import com.museo.egipcio.model.Rol;
import com.museo.egipcio.model.Sala;
import com.museo.egipcio.model.TipoEvento;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.BitacoraRepository;
import com.museo.egipcio.repository.CompraRepository;
import com.museo.egipcio.repository.ReservaSalaRepository;
import com.museo.egipcio.repository.SalaRepository;
import com.museo.egipcio.repository.UsuarioRepository;
import com.museo.egipcio.security.UsuarioAutenticado;
import com.museo.egipcio.service.ReservaService;
import com.museo.egipcio.service.ReservaService.ReservaException;
import com.museo.egipcio.service.RolService;

/** Reserva de salas de extremo a extremo contra H2 en memoria (nunca PostgreSQL real). */
@SpringBootTest
@AutoConfigureMockMvc
class ReservaIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private ReservaService reservaService;
    @Autowired private ReservaSalaRepository reservaRepository;
    @Autowired private SalaRepository salaRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private BitacoraRepository bitacoraRepository;
    @Autowired private CompraRepository compraRepository;
    @Autowired private RolService rolService;
    @Autowired private PasswordEncoder passwordEncoder;

    private Sala conferencias;
    private Sala eventos;
    private Usuario cliente;
    private LocalDate manana;

    @BeforeEach
    void preparar() {
        limpiar();
        conferencias = salaRepository.save(new Sala("Sala de conferencias", "Charlas", 50, new BigDecimal("40.00"),
                "Proyector", LocalTime.of(9, 0), LocalTime.of(18, 0)));
        eventos = salaRepository.save(new Sala("Sala de eventos", "Eventos", 150, new BigDecimal("90.00"),
                "Audio", LocalTime.of(9, 0), LocalTime.of(18, 0)));
        cliente = crearUsuario("cliente@ejemplo.com", Rol.CLIENTE);
        manana = LocalDate.now(ZoneId.of("Africa/Cairo")).plusDays(1);
    }

    @AfterEach
    void limpiar() {
        bitacoraRepository.deleteAll();
        reservaRepository.deleteAll();
        compraRepository.deleteAll();
        salaRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    // ---------- Regla de superposición ----------

    @Test
    void reglaDeSuperposicionConIntervalosSemiabiertos() {
        LocalTime diez = LocalTime.of(10, 0);
        LocalTime doce = LocalTime.of(12, 0);
        assertThat(ReservaSala.seSuperponen(diez, doce, LocalTime.of(9, 0), LocalTime.of(11, 0))).isTrue();
        assertThat(ReservaSala.seSuperponen(diez, doce, LocalTime.of(11, 0), LocalTime.of(13, 0))).isTrue();
        assertThat(ReservaSala.seSuperponen(diez, doce, diez, doce)).isTrue();
        assertThat(ReservaSala.seSuperponen(diez, doce, LocalTime.of(10, 30), LocalTime.of(11, 30))).isTrue();
        assertThat(ReservaSala.seSuperponen(diez, doce, LocalTime.of(9, 0), diez)).isFalse();
        assertThat(ReservaSala.seSuperponen(diez, doce, doce, LocalTime.of(13, 0))).isFalse();
    }

    @Test
    void elBackendRechazaLosCrucesYAceptaLosIntervalosContiguos() {
        crear(conferencias, manana, 10, 12, 20);

        assertThatThrownBy(() -> crear(conferencias, manana, 9, 11, 20)).hasMessageContaining("ya no se encuentra disponible");
        assertThatThrownBy(() -> crear(conferencias, manana, 11, 13, 20)).hasMessageContaining("ya no se encuentra disponible");
        assertThatThrownBy(() -> crear(conferencias, manana, 10, 12, 20)).hasMessageContaining("ya no se encuentra disponible");
        crear(conferencias, manana, 9, 10, 20);
        crear(conferencias, manana, 12, 13, 20);
        // Otra sala y otra fecha no se bloquean.
        crear(eventos, manana, 10, 12, 20);
        crear(conferencias, manana.plusDays(1), 10, 12, 20);
        assertThat(reservaRepository.count()).isEqualTo(5);
    }

    @Test
    void pendienteYAprobadaOcupanPeroRechazadaLibera() throws Exception {
        String codigo = crear(conferencias, manana, 10, 12, 20);
        assertThat(bloque(manana, "10:00")).isEqualTo("OCUPADO");

        ReservaSala reserva = reservaRepository.findByCodigo(codigo).orElseThrow();
        reserva.registrarRevision(EstadoReserva.APROBADA, null, "Aprobada en prueba");
        reservaRepository.save(reserva);
        assertThat(bloque(manana, "10:00")).isEqualTo("OCUPADO");

        reserva.registrarRevision(EstadoReserva.RECHAZADA, null, "Rechazada en prueba");
        reservaRepository.save(reserva);
        assertThat(bloque(manana, "10:00")).isEqualTo("DISPONIBLE");
        crear(conferencias, manana, 10, 12, 20); // el horario volvió a estar libre
    }

    // ---------- Validaciones ----------

    @Test
    void validaDuracionCapacidadHorarioFechaYMinutos() {
        assertThatThrownBy(() -> crear(conferencias, manana, 9, 14, 10)).hasMessageContaining("duración máxima");
        assertThatThrownBy(() -> crear(conferencias, manana, 12, 11, 10)).hasMessageContaining("posterior a la hora de inicio");
        assertThatThrownBy(() -> crear(conferencias, manana, 9, 10, 51)).hasMessageContaining("supera la capacidad");
        assertThatThrownBy(() -> crear(conferencias, manana, 17, 19, 10)).hasMessageContaining("entre las 09:00 y las 18:00");
        assertThatThrownBy(() -> crear(conferencias, manana.minusDays(2), 10, 11, 10)).hasMessageContaining("fecha válida");
        assertThatThrownBy(() -> crear(conferencias, manana.plusDays(120), 10, 11, 10)).hasMessageContaining("fecha válida");

        SolicitudReservaDTO mediaHora = solicitud(conferencias, manana, 10, 11, 10);
        mediaHora.setHoraFin(LocalTime.of(11, 30));
        assertThatThrownBy(() -> reservaService.crearReserva(mediaHora, cliente.getCorreo(), true, new MockHttpServletRequest()))
                .hasMessageContaining("en punto");
        assertThat(reservaRepository.count()).isZero();
    }

    @Test
    void elTotalSeCalculaEnElServidorYDetectaCambiosDePrecio() {
        String codigo = crear(conferencias, manana, 9, 11, 20);
        assertThat(reservaRepository.findByCodigo(codigo).orElseThrow().getTotal()).isEqualByComparingTo("80.00");

        SolicitudReservaDTO conTotalViejo = solicitud(conferencias, manana, 14, 16, 20);
        conTotalViejo.setTotalEsperado(new BigDecimal("60.00"));
        assertThatThrownBy(() -> reservaService.crearReserva(conTotalViejo, cliente.getCorreo(), true, new MockHttpServletRequest()))
                .hasMessageContaining("El precio de la sala cambió");

        // El cambio de precio posterior no altera la reserva existente (precio histórico).
        conferencias.setPrecioHora(new BigDecimal("99.00"));
        salaRepository.save(conferencias);
        ReservaSala guardada = reservaRepository.findByCodigo(codigo).orElseThrow();
        assertThat(guardada.getPrecioHora()).isEqualByComparingTo("40.00");
        assertThat(guardada.getTotal()).isEqualByComparingTo("80.00");
    }

    // ---------- Flujo web ----------

    @Test
    void reservaPorLaWebQuedaPendienteConBitacoraEIgnoraDatosManipulados() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        String destino = mvc.perform(reservaWeb(cliente, sesion, obtenerToken(cliente, sesion), conferencias, 9, 11, 20)
                        .param("estado", "APROBADA").param("total", "1.00").param("precioHora", "0.01")
                        .param("usuarioId", "999"))
                .andExpect(redirectedUrlPattern("/cliente/reservas/GME-RES-*"))
                .andReturn().getResponse().getRedirectedUrl();

        ReservaSala r = reservaRepository.findByCodigo(destino.substring(destino.lastIndexOf('/') + 1)).orElseThrow();
        assertThat(r.getCodigo()).matches("GME-RES-[0-9A-F]{8}");
        assertThat(r.getEstado()).isEqualTo(EstadoReserva.PENDIENTE);
        assertThat(r.getUsuario().getCorreo()).isEqualTo("cliente@ejemplo.com");
        assertThat(r.getTotal()).isEqualByComparingTo("80.00");

        List<Bitacora> eventos = bitacoraRepository.findAll();
        assertThat(eventos).extracting(Bitacora::getAccion).containsExactly("RESERVA_SALA_REGISTRADA");
        assertThat(eventos.get(0).getDetalle()).contains(r.getCodigo(), "Sala de conferencias", "PENDIENTE")
                .doesNotContain("Motivo de prueba");
    }

    @Test
    void reenviarElMismoTokenNoDuplicaYUnTokenNoEmitidoSeRechaza() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        UUID token = obtenerToken(cliente, sesion);
        String primero = mvc.perform(reservaWeb(cliente, sesion, token, conferencias, 9, 11, 20))
                .andReturn().getResponse().getRedirectedUrl();
        String segundo = mvc.perform(reservaWeb(cliente, sesion, token, conferencias, 9, 11, 20))
                .andReturn().getResponse().getRedirectedUrl();
        assertThat(segundo).isEqualTo(primero);
        assertThat(reservaRepository.count()).isEqualTo(1);
        assertThat(bitacoraRepository.count()).isEqualTo(1);

        mvc.perform(reservaWeb(cliente, sesion, token, conferencias, 14, 15, 20))
                .andExpect(flash().attributeExists("errorReserva"));
        mvc.perform(reservaWeb(cliente, new MockHttpSession(), UUID.randomUUID(), conferencias, 14, 15, 20))
                .andExpect(redirectedUrl("/reservas")).andExpect(flash().attributeExists("errorReserva"));
        assertThat(reservaRepository.count()).isEqualTo(1);
    }

    @Test
    void soloLosClientesReservanSeExigeCsrfYElComprobanteEsPrivado() throws Exception {
        Usuario empleado = crearUsuario("empleado@ejemplo.com", Rol.EMPLEADO);
        Usuario admin = crearUsuario("admin@ejemplo.com", Rol.ADMINISTRADOR);
        mvc.perform(post("/cliente/reservas").with(csrf())).andExpect(redirectedUrl("/login"));
        mvc.perform(post("/cliente/reservas").with(user(principal(empleado))).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/cliente/reservas").with(user(principal(admin))).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/cliente/reservas").with(user(principal(cliente)))).andExpect(status().isForbidden());

        MockHttpSession sesion = new MockHttpSession();
        String destino = mvc.perform(reservaWeb(cliente, sesion, obtenerToken(cliente, sesion), conferencias, 9, 10, 5))
                .andReturn().getResponse().getRedirectedUrl();
        Usuario otro = crearUsuario("otro@ejemplo.com", Rol.CLIENTE);
        mvc.perform(get(destino).with(user(principal(cliente))))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Comprobante de reserva")))
                .andExpect(content().string(Matchers.containsString("PENDIENTE")));
        mvc.perform(get(destino).with(user(principal(otro)))).andExpect(status().isNotFound());
        // Una sola reserva registrada; los 403 anteriores quedaron como ACCESO_DENEGADO.
        assertThat(bitacoraRepository.findAll()).extracting(Bitacora::getAccion)
                .containsOnlyOnce("RESERVA_SALA_REGISTRADA")
                .contains("ACCESO_DENEGADO");
    }

    @Test
    void cuentaBloqueadaNoPuedeReservar() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        UUID token = obtenerToken(cliente, sesion);
        cliente.setBloqueado(true);
        usuarioRepository.save(cliente);
        mvc.perform(reservaWeb(cliente, sesion, token, conferencias, 9, 10, 5))
                .andExpect(flash().attribute("errorReserva", "Tu cuenta no se encuentra habilitada para solicitar reservas"));
        assertThat(reservaRepository.count()).isZero();
    }

    @Test
    void laApiPublicaNoExponeDatosDeOtrosClientes() throws Exception {
        crear(conferencias, manana, 10, 12, 20);
        mvc.perform(get("/api/reservas/disponibilidad").param("salaId", conferencias.getId().toString())
                        .param("fecha", manana.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bloques[0].inicio").value("09:00"))
                .andExpect(jsonPath("$.bloques[0].estado").value("DISPONIBLE"))
                .andExpect(jsonPath("$.bloques[1].estado").value("OCUPADO"))
                .andExpect(content().string(Matchers.not(Matchers.containsString("cliente@ejemplo.com"))))
                .andExpect(content().string(Matchers.not(Matchers.containsString("GME-RES"))))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Motivo"))));
        mvc.perform(get("/api/reservas/cotizacion").param("salaId", conferencias.getId().toString())
                        .param("horaInicio", "09:00").param("horaFin", "12:00"))
                .andExpect(jsonPath("$.total").value(120.00));
    }

    @Test
    void laSeleccionDelInvitadoSeRecuperaTrasIniciarSesion() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        mvc.perform(post("/reservas/borrador").with(csrf()).session(sesion)
                        .param("salaId", conferencias.getId().toString()).param("fechaEvento", manana.toString())
                        .param("horaInicio", "10:00").param("horaFin", "12:00").param("numeroAsistentes", "30")
                        .param("tipoEvento", "CONFERENCIA"))
                .andExpect(redirectedUrl("/login?continuar"));
        mvc.perform(post("/login").with(csrf()).session(sesion)
                        .param("correo", "cliente@ejemplo.com").param("password", "clave-segura-123"))
                .andExpect(redirectedUrl("/reservas"));
        var borrador = (com.museo.egipcio.controller.ReservaController.BorradorReserva) mvc
                .perform(get("/reservas").with(user(principal(cliente))).session(sesion))
                .andReturn().getModelAndView().getModel().get("borrador");
        assertThat(borrador.salaId()).isEqualTo(conferencias.getId());
        assertThat(borrador.horaInicio()).isEqualTo("10:00");
        assertThat(borrador.numeroAsistentes()).isEqualTo(30);
    }

    // ---------- Concurrencia ----------

    @Test
    void dosSolicitudesSimultaneasDelMismoHorarioSoloGuardanUna() throws Exception {
        Callable<String> reservar = () -> {
            try {
                return crear(conferencias, manana, 14, 16, 10);
            } catch (ReservaException excepcion) {
                return "RECHAZADA";
            }
        };
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        List<Future<String>> resultados = hilos.invokeAll(List.of(reservar, reservar));
        hilos.shutdown();
        long exitosas = resultados.stream().filter(f -> !resultado(f).equals("RECHAZADA")).count();
        assertThat(exitosas).isEqualTo(1);
        assertThat(reservaRepository.count()).isEqualTo(1);
    }

    // ---------- Utilidades ----------

    private String crear(Sala sala, LocalDate fecha, int inicio, int fin, int asistentes) {
        return reservaService.crearReserva(solicitud(sala, fecha, inicio, fin, asistentes), cliente.getCorreo(), true,
                new MockHttpServletRequest());
    }

    private static SolicitudReservaDTO solicitud(Sala sala, LocalDate fecha, int inicio, int fin, int asistentes) {
        SolicitudReservaDTO s = new SolicitudReservaDTO();
        s.setSalaId(sala.getId());
        s.setFechaEvento(fecha);
        s.setHoraInicio(LocalTime.of(inicio, 0));
        s.setHoraFin(LocalTime.of(fin, 0));
        s.setNumeroAsistentes(asistentes);
        s.setTipoEvento(TipoEvento.CONFERENCIA);
        s.setMotivoEvento("Motivo de prueba");
        s.setTokenOperacion(UUID.randomUUID());
        return s;
    }

    private String bloque(LocalDate fecha, String inicio) {
        return reservaService.disponibilidad(conferencias.getId(), fecha).orElseThrow().bloques().stream()
                .filter(b -> b.inicio().equals(inicio)).findFirst().orElseThrow().estado();
    }

    private static String resultado(Future<String> futuro) {
        try {
            return futuro.get();
        } catch (Exception excepcion) {
            throw new IllegalStateException(excepcion);
        }
    }

    private UUID obtenerToken(Usuario usuario, MockHttpSession sesion) throws Exception {
        return (UUID) mvc.perform(get("/reservas").with(user(principal(usuario))).session(sesion))
                .andReturn().getModelAndView().getModel().get("tokenOperacion");
    }

    private MockHttpServletRequestBuilder reservaWeb(Usuario usuario, MockHttpSession sesion, UUID token, Sala sala,
            int inicio, int fin, int asistentes) {
        return post("/cliente/reservas").with(user(principal(usuario))).with(csrf()).session(sesion)
                .param("salaId", sala.getId().toString())
                .param("fechaEvento", manana.toString())
                .param("horaInicio", String.format("%02d:00", inicio))
                .param("horaFin", String.format("%02d:00", fin))
                .param("numeroAsistentes", String.valueOf(asistentes))
                .param("tipoEvento", "ACTIVIDAD_ACADEMICA")
                .param("motivoEvento", "Motivo de prueba")
                .param("tokenOperacion", token.toString());
    }

    private Usuario crearUsuario(String correo, String rol) {
        return usuarioRepository.save(new Usuario("Prueba", "Usuario", correo,
                passwordEncoder.encode("clave-segura-123"), rolService.obtenerPorNombre(rol)));
    }

    private UsuarioAutenticado principal(Usuario usuario) {
        return new UsuarioAutenticado(usuarioRepository.findByCorreo(usuario.getCorreo()).orElseThrow());
    }
}
