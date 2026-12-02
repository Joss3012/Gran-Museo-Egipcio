package com.museo.egipcio.controller;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.museo.egipcio.model.Sala;
import com.museo.egipcio.model.TipoEntrada;
import com.museo.egipcio.service.EmpleadoService;
import com.museo.egipcio.service.GestionOperacionesService;
import com.museo.egipcio.service.RecursosMultimedia;
import com.museo.egipcio.service.ReglaNegocioException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/** Salas, tipos de entrada y horarios de visita. La lógica y sus reglas están en GestionOperacionesService. */
@Controller
@RequestMapping("/empleado")
public class EmpleadoOperacionController {

    private final GestionOperacionesService operaciones;
    private final RecursosMultimedia recursos;
    private final EmpleadoService empleadoService;
    private final List<LocalTime> horasBase;

    public EmpleadoOperacionController(GestionOperacionesService operaciones, RecursosMultimedia recursos,
            EmpleadoService empleadoService,
            @Value("${museo.horarios.horas:09:00,10:00,12:00,14:00,16:00,18:00}") List<LocalTime> horasBase) {
        this.operaciones = operaciones;
        this.recursos = recursos;
        this.empleadoService = empleadoService;
        this.horasBase = List.copyOf(horasBase);
    }

    @InitBinder("sala")
    void camposSala(WebDataBinder binder) {
        binder.setAllowedFields("nombre", "descripcion", "capacidad", "precioHora", "equipamiento", "rutaImagen",
                "textoAlternativo", "horaApertura", "horaCierre");
    }

    @InitBinder("tipoEntrada")
    void camposTipo(WebDataBinder binder) {
        binder.setAllowedFields("nombre", "descripcion", "precio");
    }

    // =====================================================================
    // Salas
    // =====================================================================

    @GetMapping("/salas")
    public String salas(Authentication auth, Model model) {
        empleadoService.empleadoActivo(auth.getName());
        model.addAttribute("salas", operaciones.listarSalas());
        model.addAttribute("seccion", "salas");
        return "empleado/salas/lista";
    }

    @GetMapping("/salas/nueva")
    public String nuevaSala(Model model) {
        model.addAttribute("sala", new Sala());
        return formSala(model, null);
    }

    @GetMapping("/salas/{id}/editar")
    public String editarSala(@PathVariable Long id, Model model) {
        model.addAttribute("sala", operaciones.sala(id));
        return formSala(model, id);
    }

    @PostMapping("/salas")
    public String crearSala(@Valid @ModelAttribute("sala") Sala datos, BindingResult errores, Authentication auth,
            HttpServletRequest request, Model model, RedirectAttributes redireccion) {
        return guardarSala(null, datos, errores, auth, request, model, redireccion);
    }

    @PostMapping("/salas/{id}/actualizar")
    public String actualizarSala(@PathVariable Long id, @Valid @ModelAttribute("sala") Sala datos,
            BindingResult errores, Authentication auth, HttpServletRequest request, Model model,
            RedirectAttributes redireccion) {
        return guardarSala(id, datos, errores, auth, request, model, redireccion);
    }

    @PostMapping("/salas/{id}/{accion:activar|desactivar}")
    public String estadoSala(@PathVariable Long id, @PathVariable String accion, Authentication auth,
            HttpServletRequest request, RedirectAttributes redireccion) {
        boolean activar = "activar".equals(accion);
        return EmpleadoContenidoController.cambiarEstado(
                () -> operaciones.cambiarEstadoSala(id, activar, auth.getName(), request),
                activar ? "Sala activada." : "Sala desactivada.", "/empleado/salas", redireccion);
    }

    private String guardarSala(Long id, Sala datos, BindingResult errores, Authentication auth,
            HttpServletRequest request, Model model, RedirectAttributes redireccion) {
        if (!errores.hasErrors()) {
            try {
                operaciones.guardarSala(id, datos, auth.getName(), request);
                redireccion.addFlashAttribute("exito", id == null ? "Sala creada." : "Sala actualizada.");
                return "redirect:/empleado/salas";
            } catch (ReglaNegocioException excepcion) {
                errores.reject("regla", excepcion.getMessage());
            }
        }
        return formSala(model, id);
    }

    private String formSala(Model model, Long id) {
        model.addAttribute("idRegistro", id);
        model.addAttribute("imagenes", recursos.imagenes());
        model.addAttribute("seccion", "salas");
        return "empleado/salas/formulario";
    }

    // =====================================================================
    // Tipos de entrada
    // =====================================================================

    @GetMapping("/entradas")
    public String entradas(Authentication auth, Model model) {
        empleadoService.empleadoActivo(auth.getName());
        model.addAttribute("tipos", operaciones.listarTipos());
        model.addAttribute("seccion", "entradas");
        return "empleado/entradas/lista";
    }

    @GetMapping("/entradas/nueva")
    public String nuevaEntrada(Model model) {
        model.addAttribute("tipoEntrada", new TipoEntrada());
        return formTipo(model, null);
    }

    @GetMapping("/entradas/{id}/editar")
    public String editarEntrada(@PathVariable Long id, Model model) {
        model.addAttribute("tipoEntrada", operaciones.tipo(id));
        return formTipo(model, id);
    }

    @PostMapping("/entradas")
    public String crearEntrada(@Valid @ModelAttribute("tipoEntrada") TipoEntrada datos, BindingResult errores,
            Authentication auth, HttpServletRequest request, Model model, RedirectAttributes redireccion) {
        return guardarTipo(null, datos, errores, auth, request, model, redireccion);
    }

    @PostMapping("/entradas/{id}/actualizar")
    public String actualizarEntrada(@PathVariable Long id, @Valid @ModelAttribute("tipoEntrada") TipoEntrada datos,
            BindingResult errores, Authentication auth, HttpServletRequest request, Model model,
            RedirectAttributes redireccion) {
        return guardarTipo(id, datos, errores, auth, request, model, redireccion);
    }

    @PostMapping("/entradas/{id}/{accion:activar|desactivar}")
    public String estadoEntrada(@PathVariable Long id, @PathVariable String accion, Authentication auth,
            HttpServletRequest request, RedirectAttributes redireccion) {
        boolean activar = "activar".equals(accion);
        return EmpleadoContenidoController.cambiarEstado(
                () -> operaciones.cambiarEstadoTipo(id, activar, auth.getName(), request),
                activar ? "Tipo de entrada activado." : "Tipo de entrada desactivado.", "/empleado/entradas",
                redireccion);
    }

    private String guardarTipo(Long id, TipoEntrada datos, BindingResult errores, Authentication auth,
            HttpServletRequest request, Model model, RedirectAttributes redireccion) {
        if (!errores.hasErrors()) {
            try {
                operaciones.guardarTipo(id, datos, auth.getName(), request);
                redireccion.addFlashAttribute("exito", id == null ? "Tipo de entrada creado." : "Tipo de entrada actualizado.");
                return "redirect:/empleado/entradas";
            } catch (ReglaNegocioException excepcion) {
                errores.reject("regla", excepcion.getMessage());
            }
        }
        return formTipo(model, id);
    }

    private String formTipo(Model model, Long id) {
        model.addAttribute("idRegistro", id);
        model.addAttribute("seccion", "entradas");
        return "empleado/entradas/formulario";
    }

    // =====================================================================
    // Horarios de visita
    // =====================================================================

    @GetMapping("/horarios")
    public String horarios(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) String estado, @RequestParam(defaultValue = "0") int pagina,
            Authentication auth, Model model) {
        empleadoService.empleadoActivo(auth.getName());
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            model.addAttribute("error", "La fecha inicial no puede ser posterior a la fecha final.");
        } else {
            model.addAttribute("pagina", operaciones.buscarHorarios(desde, hasta, estado, pagina));
        }
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("estado", estado);
        model.addAttribute("horasBase", horasBase);
        model.addAttribute("maxDias", GestionOperacionesService.MAX_DIAS_GENERACION);
        model.addAttribute("seccion", "horarios");
        return "empleado/horarios/lista";
    }

    @PostMapping("/horarios")
    public String crearHorario(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime hora,
            @RequestParam(defaultValue = "0") int capacidad, Authentication auth, HttpServletRequest request,
            RedirectAttributes redireccion) {
        return EmpleadoContenidoController.cambiarEstado(
                () -> operaciones.crearHorario(fecha, hora, capacidad, auth.getName(), request),
                "Horario creado.", "/empleado/horarios", redireccion);
    }

    @PostMapping("/horarios/generar")
    public String generarHorarios(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") List<LocalTime> horas,
            @RequestParam(defaultValue = "0") int capacidad, Authentication auth, HttpServletRequest request,
            RedirectAttributes redireccion) {
        try {
            int creados = operaciones.generarHorarios(desde, hasta, horas, capacidad, auth.getName(), request);
            redireccion.addFlashAttribute("exito", "Se crearon " + creados
                    + " horario(s). Los que ya existían o ya pasaron no se modificaron.");
        } catch (ReglaNegocioException excepcion) {
            redireccion.addFlashAttribute("error", excepcion.getMessage());
        }
        return "redirect:/empleado/horarios";
    }

    @PostMapping("/horarios/{id}/capacidad")
    public String capacidadHorario(@PathVariable Long id, @RequestParam(defaultValue = "0") int capacidad,
            Authentication auth, HttpServletRequest request, RedirectAttributes redireccion) {
        return EmpleadoContenidoController.cambiarEstado(
                () -> operaciones.actualizarCapacidad(id, capacidad, auth.getName(), request),
                "Capacidad actualizada.", "/empleado/horarios", redireccion);
    }

    @PostMapping("/horarios/{id}/{accion:activar|desactivar}")
    public String estadoHorario(@PathVariable Long id, @PathVariable String accion, Authentication auth,
            HttpServletRequest request, RedirectAttributes redireccion) {
        boolean activar = "activar".equals(accion);
        return EmpleadoContenidoController.cambiarEstado(
                () -> operaciones.cambiarEstadoHorario(id, activar, auth.getName(), request),
                activar ? "Horario activado." : "Horario desactivado.", "/empleado/horarios", redireccion);
    }
}
