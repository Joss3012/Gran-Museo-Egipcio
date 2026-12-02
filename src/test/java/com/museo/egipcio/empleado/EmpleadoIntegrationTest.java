package com.museo.egipcio.empleado;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.museo.egipcio.model.Bitacora;
import com.museo.egipcio.model.Compra;
import com.museo.egipcio.model.ContenidoHistorico;
import com.museo.egipcio.model.Exposicion;
import com.museo.egipcio.model.HorarioVisita;
import com.museo.egipcio.model.ReservaSala;
import com.museo.egipcio.model.Rol;
import com.museo.egipcio.model.Sala;
import com.museo.egipcio.model.SeccionHistoria;
import com.museo.egipcio.model.TipoEntrada;
import com.museo.egipcio.model.TipoEvento;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.BitacoraRepository;
import com.museo.egipcio.repository.CompraRepository;
import com.museo.egipcio.repository.ContenidoHistoricoRepository;
import com.museo.egipcio.repository.ExposicionRepository;
import com.museo.egipcio.repository.HorarioVisitaRepository;
import com.museo.egipcio.repository.ImagenGaleriaRepository;
import com.museo.egipcio.repository.ReservaSalaRepository;
import com.museo.egipcio.repository.SalaRepository;
import com.museo.egipcio.repository.ServicioMuseoRepository;
import com.museo.egipcio.model.ServicioMuseo;
import com.museo.egipcio.repository.TipoEntradaRepository;
import com.museo.egipcio.repository.UsuarioRepository;
import com.museo.egipcio.security.UsuarioAutenticado;
import com.museo.egipcio.service.HistorialGeneralService.IndicadoresCompras;
import com.museo.egipcio.service.RolService;

/** Panel del empleado contra H2 en memoria (nunca PostgreSQL real). */
@SpringBootTest
@AutoConfigureMockMvc
class EmpleadoIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ExposicionRepository exposicionRepository;
    @Autowired private ImagenGaleriaRepository imagenRepository;
    @Autowired private ContenidoHistoricoRepository contenidoRepository;
    @Autowired private TipoEntradaRepository tipoRepository;
    @Autowired private HorarioVisitaRepository horarioRepository;
    @Autowired private CompraRepository compraRepository;
    @Autowired private SalaRepository salaRepository;
    @Autowired private ReservaSalaRepository reservaRepository;
    @Autowired private BitacoraRepository bitacoraRepository;
    @Autowired private ServicioMuseoRepository servicioRepository;
    @Autowired private RolService rolService;
    @Autowired private PasswordEncoder passwordEncoder;

    private UsuarioAutenticado empleado;
    private Usuario ana;
    private Usuario beto;
    private LocalDate manana;

    @BeforeEach
    void preparar() {
        limpiar();
        Usuario e = crearUsuario("empleado@ejemplo.com", "Elena", "Empleada", Rol.EMPLEADO);
        empleado = new UsuarioAutenticado(usuarioRepository.findByCorreo(e.getCorreo()).orElseThrow());
        ana = crearUsuario("ana@ejemplo.com", "Ana", "Torres", Rol.CLIENTE);
        beto = crearUsuario("beto@ejemplo.com", "Beto", "Ruiz", Rol.CLIENTE);
        manana = LocalDate.now(ZoneId.of("Africa/Cairo")).plusDays(1);
    }

    /** Borra lo creado por las pruebas; los contenidos iniciales (con clave) se conservan. */
    @AfterEach
    void limpiar() {
        bitacoraRepository.deleteAll();
        reservaRepository.deleteAll();
        compraRepository.deleteAll();
        horarioRepository.deleteAll();
        tipoRepository.deleteAll();
        salaRepository.deleteAll();
        usuarioRepository.deleteAll();
        exposicionRepository.findAll().stream().filter(x -> x.getClave() == null).forEach(exposicionRepository::delete);
        imagenRepository.findAll().stream().filter(x -> x.getClave() == null).forEach(imagenRepository::delete);
        servicioRepository.findAll().stream().filter(x -> x.getClave() == null).forEach(servicioRepository::delete);
        contenidoRepository.findAll().forEach(c -> {
            c.setActivo(true);
            contenidoRepository.save(c);
        });
    }

    // ---------- Acceso ----------

    @Test
    void soloElEmpleadoEntraAlPanel() throws Exception {
        mvc.perform(get("/empleado").with(user(empleado))).andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Elena Empleada")));
        mvc.perform(get("/empleado/exposiciones").with(user(principal(ana)))).andExpect(status().isForbidden());
        mvc.perform(get("/empleado")).andExpect(status().is3xxRedirection());
        mvc.perform(post("/empleado/servicios").with(user(empleado)).param("nombre", "X"))
                .andExpect(status().isForbidden()); // sin token CSRF
    }

    // ---------- Exposiciones: CRUD, Home y bitácora ----------

    @Test
    void unaExposicionCreadaEditadaYDesactivadaSeReflejaEnElHome() throws Exception {
        mvc.perform(post("/empleado/exposiciones").with(user(empleado)).with(csrf())
                        .param("nombre", "Momias reales").param("descripcion", "Muestra de prueba")
                        .param("tipo", "TEMPORAL").param("rutaImagen", "/img/exposiciones/faraones.jpg")
                        .param("textoAlternativo", "Ilustración").param("disponibilidad", "Solo en diciembre")
                        .param("ordenVisualizacion", "9"))
                .andExpect(redirectedUrl("/empleado/exposiciones"));
        Exposicion nueva = exposicionRepository.findAll().stream()
                .filter(x -> "Momias reales".equals(x.getNombre())).findFirst().orElseThrow();
        mvc.perform(get("/")).andExpect(content().string(Matchers.containsString("Momias reales")));

        mvc.perform(post("/empleado/exposiciones/" + nueva.getId() + "/actualizar").with(user(empleado)).with(csrf())
                        .param("nombre", "Momias reales de Egipto").param("descripcion", "Muestra de prueba")
                        .param("tipo", "TEMPORAL").param("rutaImagen", "/img/exposiciones/faraones.jpg")
                        .param("textoAlternativo", "Ilustración").param("disponibilidad", "Solo en diciembre"))
                .andExpect(redirectedUrl("/empleado/exposiciones"));
        mvc.perform(get("/")).andExpect(content().string(Matchers.containsString("Momias reales de Egipto")));

        mvc.perform(post("/empleado/exposiciones/" + nueva.getId() + "/desactivar").with(user(empleado)).with(csrf()))
                .andExpect(redirectedUrl("/empleado/exposiciones"));
        mvc.perform(get("/")).andExpect(content().string(Matchers.not(Matchers.containsString("Momias reales"))));
        assertThat(exposicionRepository.findById(nueva.getId())).isPresent(); // no se borra

        List<Bitacora> eventos = bitacoraRepository.findAll();
        assertThat(eventos).extracting(Bitacora::getAccion)
                .contains("EXPOSICION_CREADA", "EXPOSICION_ACTUALIZADA", "EXPOSICION_DESACTIVADA");
        assertThat(eventos).allSatisfy(b -> {
            assertThat(b.getUsuario()).isNotNull();
            assertThat(b.getIpCliente()).isNotBlank();
        });
        assertThat(eventos).anySatisfy(b -> assertThat(b.getDetalle()).contains("ID " + nueva.getId()));
    }

    // ---------- Servicios: CRUD, Home y bitácora (añadida en la Fase 11) ----------

    @Test
    void unServicioCreadoEditadoYDesactivadoSeReflejaEnElHomeYQuedaAuditado() throws Exception {
        mvc.perform(post("/empleado/servicios").with(user(empleado)).with(csrf())
                        .param("nombre", "Visitas guiadas en braille").param("descripcion", "Servicio de prueba")
                        .param("icono", "accessibility").param("ordenVisualizacion", "9"))
                .andExpect(redirectedUrl("/empleado/servicios"));
        ServicioMuseo nuevo = servicioRepository.findAll().stream()
                .filter(x -> "Visitas guiadas en braille".equals(x.getNombre())).findFirst().orElseThrow();
        mvc.perform(get("/")).andExpect(content().string(Matchers.containsString("Visitas guiadas en braille")));

        mvc.perform(post("/empleado/servicios/" + nuevo.getId() + "/actualizar").with(user(empleado)).with(csrf())
                        .param("nombre", "Visitas guiadas táctiles").param("descripcion", "Servicio de prueba")
                        .param("icono", "accessibility").param("ordenVisualizacion", "9"))
                .andExpect(redirectedUrl("/empleado/servicios"));
        mvc.perform(get("/")).andExpect(content().string(Matchers.containsString("Visitas guiadas táctiles")));

        mvc.perform(post("/empleado/servicios/" + nuevo.getId() + "/desactivar").with(user(empleado)).with(csrf()))
                .andExpect(redirectedUrl("/empleado/servicios"));
        mvc.perform(get("/")).andExpect(content().string(Matchers.not(Matchers.containsString("Visitas guiadas táctiles"))));
        assertThat(servicioRepository.findById(nuevo.getId())).isPresent(); // no se borra

        assertThat(bitacoraRepository.findAll()).extracting(Bitacora::getAccion)
                .contains("SERVICIO_CREADO", "SERVICIO_ACTUALIZADO", "SERVICIO_DESACTIVADO");
    }

    @Test
    void unaRutaDeImagenNoPermitidaSeRechaza() throws Exception {
        long antes = exposicionRepository.count();
        mvc.perform(post("/empleado/exposiciones").with(user(empleado)).with(csrf())
                        .param("nombre", "Truco").param("descripcion", "x").param("tipo", "PERMANENTE")
                        .param("rutaImagen", "../../etc/passwd").param("textoAlternativo", "x")
                        .param("disponibilidad", "x"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasErrors("exposicion"));
        assertThat(exposicionRepository.count()).isEqualTo(antes);
        assertThat(bitacoraRepository.count()).isZero(); // un intento fallido no se registra como éxito
    }

    @Test
    void unaImagenDesactivadaDesapareceDeLaGaleria() throws Exception {
        mvc.perform(post("/empleado/galeria").with(user(empleado)).with(csrf())
                        .param("titulo", "Imagen de prueba única").param("descripcion", "Descripción")
                        .param("rutaImagen", "/img/galeria/divinidades.jpg").param("textoAlternativo", "Alt")
                        .param("categoria", "ARTEFACTOS"))
                .andExpect(redirectedUrl("/empleado/galeria"));
        mvc.perform(get("/galeria")).andExpect(content().string(Matchers.containsString("Imagen de prueba única")));
        Long id = imagenRepository.findAll().stream().filter(i -> i.getClave() == null).findFirst().orElseThrow().getId();
        mvc.perform(post("/empleado/galeria/" + id + "/desactivar").with(user(empleado)).with(csrf()));
        mvc.perform(get("/galeria")).andExpect(content().string(Matchers.not(Matchers.containsString("Imagen de prueba única"))));
    }

    @Test
    void unaSeccionObligatoriaDeHistoriaNoQuedaVacia() throws Exception {
        List<ContenidoHistorico> legado =
                contenidoRepository.findBySeccionAndActivoTrueOrderByOrdenVisualizacionAsc(SeccionHistoria.LEGADO);
        for (int i = 0; i < legado.size() - 1; i++) {
            mvc.perform(post("/empleado/historia/" + legado.get(i).getId() + "/desactivar").with(user(empleado)).with(csrf()));
        }
        mvc.perform(post("/empleado/historia/" + legado.get(legado.size() - 1).getId() + "/desactivar")
                        .with(user(empleado)).with(csrf()))
                .andExpect(flash().attributeExists("error"));
        assertThat(contenidoRepository.countBySeccionAndActivoTrue(SeccionHistoria.LEGADO)).isEqualTo(1);
    }

    // ---------- Precios, capacidades y datos históricos ----------

    @Test
    void cambiarUnPrecioNoAlteraLasComprasAnteriores() throws Exception {
        TipoEntrada adulto = tipoRepository.save(new TipoEntrada("Adulto", "General", new BigDecimal("20.00")));
        HorarioVisita horario = horarioRepository.save(new HorarioVisita(manana, LocalTime.of(10, 0), 50));
        crearCompra("GME-ANA-1", ana, horario, adulto, 2);

        mvc.perform(post("/empleado/entradas/" + adulto.getId() + "/actualizar").with(user(empleado)).with(csrf())
                        .param("nombre", "Adulto").param("descripcion", "General").param("precio", "25.00"))
                .andExpect(redirectedUrl("/empleado/entradas"));

        assertThat(tipoRepository.findById(adulto.getId()).orElseThrow().getPrecio()).isEqualByComparingTo("25.00");
        Compra compra = compraRepository.findByCodigo("GME-ANA-1").orElseThrow();
        assertThat(compra.getTotal()).isEqualByComparingTo("40.00");
        assertThat(compra.getDetalles().get(0).getPrecioUnitario()).isEqualByComparingTo("20.00");
        assertThat(bitacoraRepository.findAll()).anySatisfy(b ->
                assertThat(b.getDetalle()).contains("precio: 20.00 → 25.00"));
    }

    @Test
    void laCapacidadDeUnHorarioNoBajaDeLoOcupadoYNoSeDesactivaConCompras() throws Exception {
        TipoEntrada adulto = tipoRepository.save(new TipoEntrada("Adulto", "General", new BigDecimal("20.00")));
        HorarioVisita horario = horarioRepository.save(new HorarioVisita(manana, LocalTime.of(10, 0), 50));
        crearCompra("GME-ANA-1", ana, horario, adulto, 5);

        mvc.perform(post("/empleado/horarios/" + horario.getId() + "/capacidad").with(user(empleado)).with(csrf())
                        .param("capacidad", "3"))
                .andExpect(flash().attributeExists("error"));
        mvc.perform(post("/empleado/horarios/" + horario.getId() + "/capacidad").with(user(empleado)).with(csrf())
                        .param("capacidad", "5"))
                .andExpect(flash().attributeExists("exito"));
        mvc.perform(post("/empleado/horarios/" + horario.getId() + "/desactivar").with(user(empleado)).with(csrf()))
                .andExpect(flash().attributeExists("error"));
        HorarioVisita guardado = horarioRepository.findById(horario.getId()).orElseThrow();
        assertThat(guardado.getCapacidad()).isEqualTo(5);
        assertThat(guardado.isActivo()).isTrue();
    }

    @Test
    void generarHorariosNoDuplicaNiPasaDelLimite() throws Exception {
        horarioRepository.save(new HorarioVisita(manana, LocalTime.of(10, 0), 80));
        mvc.perform(post("/empleado/horarios/generar").with(user(empleado)).with(csrf())
                        .param("desde", manana.toString()).param("hasta", manana.plusDays(1).toString())
                        .param("horas", "10:00", "14:00").param("capacidad", "40"))
                .andExpect(flash().attribute("exito", Matchers.containsString("Se crearon 3")));
        assertThat(horarioRepository.count()).isEqualTo(4);
        assertThat(horarioRepository.findAll()).anySatisfy(h -> assertThat(h.getCapacidad()).isEqualTo(80));

        mvc.perform(post("/empleado/horarios/generar").with(user(empleado)).with(csrf())
                        .param("desde", manana.toString()).param("hasta", manana.plusDays(40).toString())
                        .param("horas", "10:00").param("capacidad", "40"))
                .andExpect(flash().attributeExists("error"));
        assertThat(bitacoraRepository.findAll()).extracting(Bitacora::getAccion).containsOnly("HORARIOS_GENERADOS");
    }

    @Test
    void unaSalaNoSePuedeModificarSiAfectaAReservasFuturas() throws Exception {
        Sala sala = salaRepository.save(new Sala("Sala de conferencias", "Charlas", 50, new BigDecimal("40.00"),
                "Proyector", LocalTime.of(9, 0), LocalTime.of(18, 0)));
        reservaRepository.save(new ReservaSala("GME-RES-1", ana, sala, manana, LocalTime.of(10, 0),
                LocalTime.of(12, 0), 30, TipoEvento.values()[0], "Charla", null, UUID.randomUUID()));

        // Capacidad menor que los 30 asistentes de la reserva.
        mvc.perform(post("/empleado/salas/" + sala.getId() + "/actualizar").with(user(empleado)).with(csrf())
                        .param("nombre", "Sala de conferencias").param("descripcion", "Charlas").param("capacidad", "20")
                        .param("precioHora", "40.00").param("horaApertura", "09:00").param("horaCierre", "18:00"))
                .andExpect(model().attributeHasErrors("sala"));
        // Horario que deja fuera la reserva de 10:00 a 12:00.
        mvc.perform(post("/empleado/salas/" + sala.getId() + "/actualizar").with(user(empleado)).with(csrf())
                        .param("nombre", "Sala de conferencias").param("descripcion", "Charlas").param("capacidad", "50")
                        .param("precioHora", "40.00").param("horaApertura", "11:00").param("horaCierre", "18:00"))
                .andExpect(model().attributeHasErrors("sala"));
        mvc.perform(post("/empleado/salas/" + sala.getId() + "/desactivar").with(user(empleado)).with(csrf()))
                .andExpect(flash().attributeExists("error"));
        // Un cambio de precio sí se permite y no toca la reserva existente.
        mvc.perform(post("/empleado/salas/" + sala.getId() + "/actualizar").with(user(empleado)).with(csrf())
                        .param("nombre", "Sala de conferencias").param("descripcion", "Charlas").param("capacidad", "50")
                        .param("precioHora", "55.00").param("horaApertura", "09:00").param("horaCierre", "18:00"))
                .andExpect(redirectedUrl("/empleado/salas"));

        ReservaSala reserva = reservaRepository.findByCodigo("GME-RES-1").orElseThrow();
        assertThat(reserva.getPrecioHora()).isEqualByComparingTo("40.00");
        assertThat(reserva.getTotal()).isEqualByComparingTo("80.00");
        Sala guardada = salaRepository.findById(sala.getId()).orElseThrow();
        assertThat(guardada.getCapacidad()).isEqualTo(50);
        assertThat(guardada.isActivo()).isTrue();
    }

    // ---------- Histórico general de compras ----------

    @Test
    void elHistoricoGeneralMuestraTodosLosClientesYCalculaLosIndicadores() throws Exception {
        TipoEntrada adulto = tipoRepository.save(new TipoEntrada("Adulto", "General", new BigDecimal("20.00")));
        HorarioVisita horario = horarioRepository.save(new HorarioVisita(manana, LocalTime.of(10, 0), 50));
        crearCompra("GME-ANA-1", ana, horario, adulto, 2);
        crearCompra("GME-ANA-2", ana, horario, adulto, 1);
        crearCompra("GME-BETO-1", beto, horario, adulto, 3);

        MvcResult todos = mvc.perform(get("/empleado/historial/compras").with(user(empleado)))
                .andExpect(status().isOk()).andReturn();
        IndicadoresCompras indicadores = (IndicadoresCompras) todos.getModelAndView().getModel().get("indicadores");
        assertThat(indicadores.compras()).isEqualTo(3);
        assertThat(indicadores.entradas()).isEqualTo(6);
        assertThat(indicadores.pendientes()).isEqualTo(3);
        assertThat(indicadores.importeAprobado()).isEqualByComparingTo("0.00"); // nada aprobado aún

        mvc.perform(get("/empleado/historial/compras").param("texto", "beto").with(user(empleado)))
                .andExpect(content().string(Matchers.containsString("GME-BETO-1")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("GME-ANA-1"))));
        // Un rango de fechas anterior a las compras no devuelve nada.
        mvc.perform(get("/empleado/historial/compras").param("desde", "2020-01-01").param("hasta", "2020-01-31")
                        .with(user(empleado)))
                .andExpect(content().string(Matchers.containsString("No se encontraron compras")));
        // Detalle de solo lectura de la compra de otro cliente.
        mvc.perform(get("/empleado/historial/compras/GME-BETO-1").with(user(empleado)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Beto Ruiz")));
    }

    // ---------- Utilidades ----------

    private void crearCompra(String codigo, Usuario usuario, HorarioVisita horario, TipoEntrada tipo, int cantidad) {
        Compra compra = new Compra(codigo, usuario, horario, UUID.randomUUID());
        compra.agregarDetalle(tipo, cantidad);
        compraRepository.save(compra);
    }

    private Usuario crearUsuario(String correo, String nombres, String apellidos, String rol) {
        return usuarioRepository.save(new Usuario(nombres, apellidos, correo,
                passwordEncoder.encode("clave-segura-123"), rolService.obtenerPorNombre(rol)));
    }

    private UsuarioAutenticado principal(Usuario usuario) {
        return new UsuarioAutenticado(usuarioRepository.findByCorreo(usuario.getCorreo()).orElseThrow());
    }
}
