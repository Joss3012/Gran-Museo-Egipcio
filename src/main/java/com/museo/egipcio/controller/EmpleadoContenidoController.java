package com.museo.egipcio.controller;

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

import com.museo.egipcio.model.CategoriaGaleria;
import com.museo.egipcio.model.ContenidoHistorico;
import com.museo.egipcio.model.Exposicion;
import com.museo.egipcio.model.ImagenGaleria;
import com.museo.egipcio.model.InformacionMuseo;
import com.museo.egipcio.model.ModeloTridimensional;
import com.museo.egipcio.model.SeccionHistoria;
import com.museo.egipcio.model.ServicioMuseo;
import com.museo.egipcio.model.TipoExposicion;
import com.museo.egipcio.service.EmpleadoService;
import com.museo.egipcio.service.GestionContenidosService;
import com.museo.egipcio.service.RecursosMultimedia;
import com.museo.egipcio.service.ReglaNegocioException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * CRUD de los contenidos públicos (Home, Galería e Historia). Toda la lógica
 * está en GestionContenidosService; aquí solo se reciben formularios y se eligen vistas.
 * Los cambios de estado usan POST (nunca GET) y llevan token CSRF.
 */
@Controller
@RequestMapping("/empleado")
public class EmpleadoContenidoController {

    private final GestionContenidosService contenidos;
    private final RecursosMultimedia recursos;
    private final EmpleadoService empleadoService;

    public EmpleadoContenidoController(GestionContenidosService contenidos, RecursosMultimedia recursos,
            EmpleadoService empleadoService) {
        this.contenidos = contenidos;
        this.recursos = recursos;
        this.empleadoService = empleadoService;
    }

    // Solo se aceptan los campos editables de cada formulario (nunca id, clave ni activo).
    @InitBinder("exposicion")
    void camposExposicion(WebDataBinder binder) {
        binder.setAllowedFields("nombre", "descripcion", "tipo", "rutaImagen", "textoAlternativo", "disponibilidad",
                "fechaInicio", "fechaFin", "ordenVisualizacion");
    }

    @InitBinder("imagen")
    void camposImagen(WebDataBinder binder) {
        binder.setAllowedFields("titulo", "descripcion", "rutaImagen", "textoAlternativo", "categoria", "autor",
                "fuente", "licencia", "ordenVisualizacion");
    }

    @InitBinder("contenido")
    void camposContenido(WebDataBinder binder) {
        binder.setAllowedFields("seccion", "titulo", "subtitulo", "descripcion", "rutaImagen", "textoAlternativo",
                "fuente", "icono", "ordenVisualizacion");
    }

    @InitBinder("modelo")
    void camposModelo(WebDataBinder binder) {
        binder.setAllowedFields("nombre", "descripcion", "rutaModelo", "rutaImagenPrevia", "textoAlternativo", "autor",
                "fuente", "licencia");
    }

    @InitBinder("servicio")
    void camposServicio(WebDataBinder binder) {
        binder.setAllowedFields("nombre", "descripcion", "icono", "ordenVisualizacion");
    }

    @InitBinder("info")
    void camposInfo(WebDataBinder binder) {
        binder.setAllowedFields("etiqueta", "titulo", "descripcion", "nota");
    }

    // =====================================================================
    // Exposiciones
    // =====================================================================

    @GetMapping("/exposiciones")
    public String exposiciones(@RequestParam(required = false) TipoExposicion tipo,
            @RequestParam(required = false) String estado, Authentication auth, Model model) {
        empleadoService.empleadoActivo(auth.getName());
        model.addAttribute("exposiciones", contenidos.listarExposiciones(tipo, activo(estado)));
        model.addAttribute("tipos", TipoExposicion.values());
        model.addAttribute("tipoFiltro", tipo);
        model.addAttribute("estadoFiltro", estado);
        model.addAttribute("seccion", "exposiciones");
        return "empleado/exposiciones/lista";
    }

    @GetMapping("/exposiciones/nueva")
    public String nuevaExposicion(Model model) {
        model.addAttribute("exposicion", new Exposicion());
        return formExposicion(model, null);
    }

    @GetMapping("/exposiciones/{id}/editar")
    public String editarExposicion(@PathVariable Long id, Model model) {
        model.addAttribute("exposicion", contenidos.exposicion(id));
        return formExposicion(model, id);
    }

    @PostMapping("/exposiciones")
    public String crearExposicion(@Valid @ModelAttribute("exposicion") Exposicion datos, BindingResult errores,
            Authentication auth, HttpServletRequest request, Model model, RedirectAttributes redireccion) {
        return guardarExposicion(null, datos, errores, auth, request, model, redireccion);
    }

    @PostMapping("/exposiciones/{id}/actualizar")
    public String actualizarExposicion(@PathVariable Long id, @Valid @ModelAttribute("exposicion") Exposicion datos,
            BindingResult errores, Authentication auth, HttpServletRequest request, Model model,
            RedirectAttributes redireccion) {
        return guardarExposicion(id, datos, errores, auth, request, model, redireccion);
    }

    @PostMapping("/exposiciones/{id}/{accion:activar|desactivar}")
    public String estadoExposicion(@PathVariable Long id, @PathVariable String accion, Authentication auth,
            HttpServletRequest request, RedirectAttributes redireccion) {
        boolean activar = "activar".equals(accion);
        return cambiarEstado(() -> contenidos.cambiarEstadoExposicion(id, activar, auth.getName(), request),
                activar ? "Exposición activada." : "Exposición desactivada.", "/empleado/exposiciones", redireccion);
    }

    private String guardarExposicion(Long id, Exposicion datos, BindingResult errores, Authentication auth,
            HttpServletRequest request, Model model, RedirectAttributes redireccion) {
        if (!errores.hasErrors()) {
            try {
                contenidos.guardarExposicion(id, datos, auth.getName(), request);
                redireccion.addFlashAttribute("exito", id == null ? "Exposición creada." : "Exposición actualizada.");
                return "redirect:/empleado/exposiciones";
            } catch (ReglaNegocioException excepcion) {
                errores.reject("regla", excepcion.getMessage());
            }
        }
        return formExposicion(model, id);
    }

    private String formExposicion(Model model, Long id) {
        model.addAttribute("idRegistro", id);
        model.addAttribute("tipos", TipoExposicion.values());
        model.addAttribute("imagenes", recursos.imagenes());
        model.addAttribute("seccion", "exposiciones");
        return "empleado/exposiciones/formulario";
    }

    // =====================================================================
    // Galería
    // =====================================================================

    @GetMapping("/galeria")
    public String galeria(@RequestParam(required = false) CategoriaGaleria categoria,
            @RequestParam(required = false) String estado, Authentication auth, Model model) {
        empleadoService.empleadoActivo(auth.getName());
        model.addAttribute("imagenesGaleria", contenidos.listarImagenes(categoria, activo(estado)));
        model.addAttribute("categorias", CategoriaGaleria.values());
        model.addAttribute("categoriaFiltro", categoria);
        model.addAttribute("estadoFiltro", estado);
        model.addAttribute("seccion", "galeria");
        return "empleado/galeria/lista";
    }

    @GetMapping("/galeria/nueva")
    public String nuevaImagen(Model model) {
        model.addAttribute("imagen", new ImagenGaleria());
        return formImagen(model, null);
    }

    @GetMapping("/galeria/{id}/editar")
    public String editarImagen(@PathVariable Long id, Model model) {
        model.addAttribute("imagen", contenidos.imagen(id));
        return formImagen(model, id);
    }

    @PostMapping("/galeria")
    public String crearImagen(@Valid @ModelAttribute("imagen") ImagenGaleria datos, BindingResult errores,
            Authentication auth, HttpServletRequest request, Model model, RedirectAttributes redireccion) {
        return guardarImagen(null, datos, errores, auth, request, model, redireccion);
    }

    @PostMapping("/galeria/{id}/actualizar")
    public String actualizarImagen(@PathVariable Long id, @Valid @ModelAttribute("imagen") ImagenGaleria datos,
            BindingResult errores, Authentication auth, HttpServletRequest request, Model model,
            RedirectAttributes redireccion) {
        return guardarImagen(id, datos, errores, auth, request, model, redireccion);
    }

    @PostMapping("/galeria/{id}/{accion:activar|desactivar}")
    public String estadoImagen(@PathVariable Long id, @PathVariable String accion, Authentication auth,
            HttpServletRequest request, RedirectAttributes redireccion) {
        boolean activar = "activar".equals(accion);
        return cambiarEstado(() -> contenidos.cambiarEstadoImagen(id, activar, auth.getName(), request),
                activar ? "Imagen activada." : "Imagen desactivada.", "/empleado/galeria", redireccion);
    }

    private String guardarImagen(Long id, ImagenGaleria datos, BindingResult errores, Authentication auth,
            HttpServletRequest request, Model model, RedirectAttributes redireccion) {
        if (!errores.hasErrors()) {
            try {
                contenidos.guardarImagen(id, datos, auth.getName(), request);
                redireccion.addFlashAttribute("exito", id == null ? "Imagen agregada." : "Imagen actualizada.");
                return "redirect:/empleado/galeria";
            } catch (ReglaNegocioException excepcion) {
                errores.reject("regla", excepcion.getMessage());
            }
        }
        return formImagen(model, id);
    }

    private String formImagen(Model model, Long id) {
        model.addAttribute("idRegistro", id);
        model.addAttribute("categorias", CategoriaGaleria.values());
        model.addAttribute("imagenes", recursos.imagenes());
        model.addAttribute("seccion", "galeria");
        return "empleado/galeria/formulario";
    }

    // =====================================================================
    // Historia (contenidos y modelo 3D)
    // =====================================================================

    @GetMapping("/historia")
    public String historia(Authentication auth, Model model) {
        empleadoService.empleadoActivo(auth.getName());
        model.addAttribute("contenidos", contenidos.listarContenidos());
        model.addAttribute("modelos", contenidos.listarModelos());
        model.addAttribute("seccion", "historia");
        return "empleado/historia/lista";
    }

    @GetMapping("/historia/nuevo")
    public String nuevoContenido(Model model) {
        ContenidoHistorico contenido = new ContenidoHistorico();
        contenido.setSeccion(SeccionHistoria.HISTORIA);
        model.addAttribute("contenido", contenido);
        return formContenido(model, null);
    }

    @GetMapping("/historia/{id}/editar")
    public String editarContenido(@PathVariable Long id, Model model) {
        model.addAttribute("contenido", contenidos.contenido(id));
        return formContenido(model, id);
    }

    @PostMapping("/historia")
    public String crearContenido(@Valid @ModelAttribute("contenido") ContenidoHistorico datos, BindingResult errores,
            Authentication auth, HttpServletRequest request, Model model, RedirectAttributes redireccion) {
        return guardarContenido(null, datos, errores, auth, request, model, redireccion);
    }

    @PostMapping("/historia/{id}/actualizar")
    public String actualizarContenido(@PathVariable Long id,
            @Valid @ModelAttribute("contenido") ContenidoHistorico datos, BindingResult errores, Authentication auth,
            HttpServletRequest request, Model model, RedirectAttributes redireccion) {
        return guardarContenido(id, datos, errores, auth, request, model, redireccion);
    }

    @PostMapping("/historia/{id}/{accion:activar|desactivar}")
    public String estadoContenido(@PathVariable Long id, @PathVariable String accion, Authentication auth,
            HttpServletRequest request, RedirectAttributes redireccion) {
        boolean activar = "activar".equals(accion);
        return cambiarEstado(() -> contenidos.cambiarEstadoContenido(id, activar, auth.getName(), request),
                activar ? "Contenido activado." : "Contenido desactivado.", "/empleado/historia", redireccion);
    }

    private String guardarContenido(Long id, ContenidoHistorico datos, BindingResult errores, Authentication auth,
            HttpServletRequest request, Model model, RedirectAttributes redireccion) {
        if (!errores.hasErrors()) {
            try {
                contenidos.guardarContenido(id, datos, auth.getName(), request);
                redireccion.addFlashAttribute("exito", id == null ? "Contenido creado." : "Contenido actualizado.");
                return "redirect:/empleado/historia";
            } catch (ReglaNegocioException excepcion) {
                errores.reject("regla", excepcion.getMessage());
            }
        }
        return formContenido(model, id);
    }

    private String formContenido(Model model, Long id) {
        model.addAttribute("idRegistro", id);
        model.addAttribute("secciones", SeccionHistoria.values());
        model.addAttribute("iconosLegado", GestionContenidosService.ICONOS_LEGADO);
        model.addAttribute("imagenes", recursos.imagenes());
        model.addAttribute("seccion", "historia");
        return "empleado/historia/formulario";
    }

    @GetMapping("/modelos/{id}/editar")
    public String editarModelo(@PathVariable Long id, Model model) {
        model.addAttribute("modelo", contenidos.modelo(id));
        return formModelo(model, id);
    }

    @PostMapping("/modelos/{id}/actualizar")
    public String actualizarModelo(@PathVariable Long id, @Valid @ModelAttribute("modelo") ModeloTridimensional datos,
            BindingResult errores, Authentication auth, HttpServletRequest request, Model model,
            RedirectAttributes redireccion) {
        if (!errores.hasErrors()) {
            try {
                contenidos.guardarModelo(id, datos, auth.getName(), request);
                redireccion.addFlashAttribute("exito", "Modelo 3D actualizado.");
                return "redirect:/empleado/historia";
            } catch (ReglaNegocioException excepcion) {
                errores.reject("regla", excepcion.getMessage());
            }
        }
        return formModelo(model, id);
    }

    @PostMapping("/modelos/{id}/{accion:activar|desactivar}")
    public String estadoModelo(@PathVariable Long id, @PathVariable String accion, Authentication auth,
            HttpServletRequest request, RedirectAttributes redireccion) {
        boolean activar = "activar".equals(accion);
        return cambiarEstado(() -> contenidos.cambiarEstadoModelo(id, activar, auth.getName(), request),
                activar ? "Modelo 3D activado." : "Modelo 3D desactivado.", "/empleado/historia", redireccion);
    }

    private String formModelo(Model model, Long id) {
        model.addAttribute("idRegistro", id);
        model.addAttribute("modelos3d", recursos.modelos());
        model.addAttribute("imagenes", recursos.imagenes());
        model.addAttribute("seccion", "historia");
        return "empleado/historia/modelo";
    }

    // =====================================================================
    // Servicios
    // =====================================================================

    @GetMapping("/servicios")
    public String servicios(Authentication auth, Model model) {
        empleadoService.empleadoActivo(auth.getName());
        model.addAttribute("servicios", contenidos.listarServicios());
        model.addAttribute("seccion", "servicios");
        return "empleado/servicios/lista";
    }

    @GetMapping("/servicios/nuevo")
    public String nuevoServicio(Model model) {
        model.addAttribute("servicio", new ServicioMuseo());
        return formServicio(model, null);
    }

    @GetMapping("/servicios/{id}/editar")
    public String editarServicio(@PathVariable Long id, Model model) {
        model.addAttribute("servicio", contenidos.servicio(id));
        return formServicio(model, id);
    }

    @PostMapping("/servicios")
    public String crearServicio(@Valid @ModelAttribute("servicio") ServicioMuseo datos, BindingResult errores,
            Authentication auth, HttpServletRequest request, Model model, RedirectAttributes redireccion) {
        return guardarServicio(null, datos, errores, auth, request, model, redireccion);
    }

    @PostMapping("/servicios/{id}/actualizar")
    public String actualizarServicio(@PathVariable Long id, @Valid @ModelAttribute("servicio") ServicioMuseo datos,
            BindingResult errores, Authentication auth, HttpServletRequest request, Model model,
            RedirectAttributes redireccion) {
        return guardarServicio(id, datos, errores, auth, request, model, redireccion);
    }

    @PostMapping("/servicios/{id}/{accion:activar|desactivar}")
    public String estadoServicio(@PathVariable Long id, @PathVariable String accion, Authentication auth,
            HttpServletRequest request, RedirectAttributes redireccion) {
        boolean activar = "activar".equals(accion);
        return cambiarEstado(() -> contenidos.cambiarEstadoServicio(id, activar, auth.getName(), request),
                activar ? "Servicio activado." : "Servicio desactivado.", "/empleado/servicios", redireccion);
    }

    private String guardarServicio(Long id, ServicioMuseo datos, BindingResult errores, Authentication auth,
            HttpServletRequest request, Model model, RedirectAttributes redireccion) {
        if (!errores.hasErrors()) {
            try {
                contenidos.guardarServicio(id, datos, auth.getName(), request);
                redireccion.addFlashAttribute("exito", id == null ? "Servicio creado." : "Servicio actualizado.");
                return "redirect:/empleado/servicios";
            } catch (ReglaNegocioException excepcion) {
                errores.reject("regla", excepcion.getMessage());
            }
        }
        return formServicio(model, id);
    }

    private String formServicio(Model model, Long id) {
        model.addAttribute("idRegistro", id);
        model.addAttribute("iconos", ServicioMuseo.ICONOS);
        model.addAttribute("seccion", "servicios");
        return "empleado/servicios/formulario";
    }

    // =====================================================================
    // Información general (solo edición)
    // =====================================================================

    @GetMapping("/informacion")
    public String informacion(Authentication auth, Model model) {
        empleadoService.empleadoActivo(auth.getName());
        model.addAttribute("informacion", contenidos.listarInformacion());
        model.addAttribute("seccion", "informacion");
        return "empleado/informacion/lista";
    }

    @GetMapping("/informacion/{id}/editar")
    public String editarInformacion(@PathVariable Long id, Model model) {
        model.addAttribute("info", contenidos.informacion(id));
        return formInformacion(model, id);
    }

    @PostMapping("/informacion/{id}/actualizar")
    public String actualizarInformacion(@PathVariable Long id, @Valid @ModelAttribute("info") InformacionMuseo datos,
            BindingResult errores, Authentication auth, HttpServletRequest request, Model model,
            RedirectAttributes redireccion) {
        if (!errores.hasErrors()) {
            contenidos.guardarInformacion(id, datos, auth.getName(), request);
            redireccion.addFlashAttribute("exito", "Información actualizada.");
            return "redirect:/empleado/informacion";
        }
        return formInformacion(model, id);
    }

    @PostMapping("/informacion/{id}/{accion:activar|desactivar}")
    public String estadoInformacion(@PathVariable Long id, @PathVariable String accion, Authentication auth,
            HttpServletRequest request, RedirectAttributes redireccion) {
        boolean activar = "activar".equals(accion);
        return cambiarEstado(() -> contenidos.cambiarEstadoInformacion(id, activar, auth.getName(), request),
                activar ? "Tarjeta activada." : "Tarjeta desactivada.", "/empleado/informacion", redireccion);
    }

    private String formInformacion(Model model, Long id) {
        model.addAttribute("idRegistro", id);
        model.addAttribute("seccion", "informacion");
        return "empleado/informacion/formulario";
    }

    // =====================================================================

    /** Filtro de estado de los listados: "activos", "inactivos" o vacío (todos). */
    static Boolean activo(String estado) {
        if ("activos".equals(estado)) {
            return true;
        }
        return "inactivos".equals(estado) ? false : null;
    }

    /** Ejecuta un cambio de estado y muestra el resultado con Post/Redirect/Get. */
    static String cambiarEstado(Runnable accion, String exito, String ruta, RedirectAttributes redireccion) {
        try {
            accion.run();
            redireccion.addFlashAttribute("exito", exito);
        } catch (ReglaNegocioException excepcion) {
            redireccion.addFlashAttribute("error", excepcion.getMessage());
        }
        return "redirect:" + ruta;
    }
}
