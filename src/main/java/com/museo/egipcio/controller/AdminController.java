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

import com.museo.egipcio.dto.FiltroHistorialDTO;
import com.museo.egipcio.service.AdminService;
import com.museo.egipcio.service.CompraService;
import com.museo.egipcio.service.GestionOperacionesService;
import com.museo.egipcio.service.HistorialGeneralService;
import com.museo.egipcio.service.ReglaNegocioException;
import com.museo.egipcio.service.ReservaService;
import com.museo.egipcio.service.RevisionService;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Dashboard, roles y revisión de compras y reservas del administrador.
 * SecurityConfig exige ROLE_ADMINISTRADOR en /admin/**; además cada operación
 * relee al administrador en PostgreSQL (AdminService.adminActivo).
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final AdminService adminService;
    private final RevisionService revisionService;
    private final HistorialGeneralService historialService;
    private final CompraService compraService;
    private final ReservaService reservaService;
    private final GestionOperacionesService operacionesService;

    public AdminController(AdminService adminService, RevisionService revisionService,
            HistorialGeneralService historialService, CompraService compraService, ReservaService reservaService,
            GestionOperacionesService operacionesService) {
        this.adminService = adminService;
        this.revisionService = revisionService;
        this.historialService = historialService;
        this.compraService = compraService;
        this.reservaService = reservaService;
        this.operacionesService = operacionesService;
    }

    @InitBinder("filtro")
    void camposFiltro(WebDataBinder binder) {
        binder.setAllowedFields("desde", "hasta", "estado", "texto", "sala", "pagina");
    }

    @GetMapping({ "", "/" })
    public String resumen(Authentication auth, Model model) {
        adminService.adminActivo(auth.getName());
        model.addAttribute("estadisticas", adminService.estadisticas());
        model.addAttribute("pendientes", adminService.pendientesRecientes());
        model.addAttribute("usuariosRecientes", adminService.usuariosRecientes());
        model.addAttribute("seccion", "resumen");
        return "admin/index";
    }

    @GetMapping("/roles")
    public String roles(Authentication auth, Model model) {
        adminService.adminActivo(auth.getName());
        model.addAttribute("roles", adminService.resumenRoles());
        model.addAttribute("seccion", "roles");
        return "admin/roles/index";
    }

    // =====================================================================
    // Compras: listado (por defecto, las pendientes), detalle y revisión
    // =====================================================================

    @GetMapping("/compras")
    public String compras(@ModelAttribute("filtro") FiltroHistorialDTO filtro, BindingResult errores,
            Authentication auth, HttpServletRequest request, Model model) {
        adminService.adminActivo(auth.getName());
        // Sin parámetro "estado" se muestra la cola de pendientes; "estado=" (vacío) muestra todas.
        if (request.getParameter("estado") == null) {
            filtro.setEstado("PENDIENTE");
        }
        String error = errores.hasErrors() ? "Revisa los filtros: hay un valor con formato incorrecto."
                : historialService.validar(filtro);
        if (error == null) {
            model.addAttribute("pagina", historialService.compras(filtro));
        }
        model.addAttribute("errorFiltro", error);
        model.addAttribute("seccion", "PENDIENTE".equals(filtro.getEstado()) ? "compras" : "historial-compras");
        return "admin/compras/listado";
    }

    @GetMapping("/compras/{codigo}")
    public String compra(@PathVariable String codigo, Authentication auth, Model model) {
        adminService.adminActivo(auth.getName());
        model.addAttribute("comprobante", compraService.obtenerComprobanteGeneral(codigo));
        model.addAttribute("seccion", "compras");
        return "admin/compras/detalle";
    }

    @PostMapping("/compras/{codigo}/aprobar")
    public String aprobarCompra(@PathVariable String codigo, @RequestParam(required = false) String observacion,
            Authentication auth, HttpServletRequest request, RedirectAttributes redireccion) {
        return decidir(() -> revisionService.aprobarCompra(codigo, observacion, auth.getName(), request),
                "Compra " + codigo + " aprobada.", "/admin/compras/" + codigo, redireccion);
    }

    @PostMapping("/compras/{codigo}/rechazar")
    public String rechazarCompra(@PathVariable String codigo, @RequestParam(required = false) String observacion,
            Authentication auth, HttpServletRequest request, RedirectAttributes redireccion) {
        return decidir(() -> revisionService.rechazarCompra(codigo, observacion, auth.getName(), request),
                "Compra " + codigo + " rechazada.", "/admin/compras/" + codigo, redireccion);
    }

    // =====================================================================
    // Reservas
    // =====================================================================

    @GetMapping("/reservas")
    public String reservas(@ModelAttribute("filtro") FiltroHistorialDTO filtro, BindingResult errores,
            Authentication auth, HttpServletRequest request, Model model) {
        adminService.adminActivo(auth.getName());
        if (request.getParameter("estado") == null) {
            filtro.setEstado("PENDIENTE");
        }
        String error = errores.hasErrors() ? "Revisa los filtros: hay un valor con formato incorrecto."
                : historialService.validar(filtro);
        if (error == null) {
            model.addAttribute("pagina", historialService.reservas(filtro));
        }
        model.addAttribute("salas", operacionesService.listarSalas());
        model.addAttribute("errorFiltro", error);
        model.addAttribute("seccion", "PENDIENTE".equals(filtro.getEstado()) ? "reservas" : "historial-reservas");
        return "admin/reservas/listado";
    }

    @GetMapping("/reservas/{codigo}")
    public String reserva(@PathVariable String codigo, Authentication auth, Model model) {
        adminService.adminActivo(auth.getName());
        model.addAttribute("comprobante", reservaService.obtenerComprobanteGeneral(codigo));
        model.addAttribute("seccion", "reservas");
        return "admin/reservas/detalle";
    }

    @PostMapping("/reservas/{codigo}/aprobar")
    public String aprobarReserva(@PathVariable String codigo, @RequestParam(required = false) String observacion,
            Authentication auth, HttpServletRequest request, RedirectAttributes redireccion) {
        return decidir(() -> revisionService.aprobarReserva(codigo, observacion, auth.getName(), request),
                "Reserva " + codigo + " aprobada.", "/admin/reservas/" + codigo, redireccion);
    }

    @PostMapping("/reservas/{codigo}/rechazar")
    public String rechazarReserva(@PathVariable String codigo, @RequestParam(required = false) String observacion,
            Authentication auth, HttpServletRequest request, RedirectAttributes redireccion) {
        return decidir(() -> revisionService.rechazarReserva(codigo, observacion, auth.getName(), request),
                "Reserva " + codigo + " rechazada.", "/admin/reservas/" + codigo, redireccion);
    }

    /** Ejecuta la decisión y vuelve al detalle con un mensaje (Post/Redirect/Get). */
    private static String decidir(Runnable accion, String exito, String ruta, RedirectAttributes redireccion) {
        try {
            accion.run();
            redireccion.addFlashAttribute("exito", exito);
        } catch (ReglaNegocioException excepcion) {
            redireccion.addFlashAttribute("error", excepcion.getMessage());
        }
        return "redirect:" + ruta;
    }
}
