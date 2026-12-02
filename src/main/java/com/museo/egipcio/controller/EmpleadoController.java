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
import org.springframework.web.bind.annotation.RequestMapping;

import com.museo.egipcio.dto.FiltroHistorialDTO;
import com.museo.egipcio.service.CompraService;
import com.museo.egipcio.service.EmpleadoService;
import com.museo.egipcio.service.GestionOperacionesService;
import com.museo.egipcio.service.HistorialGeneralService;
import com.museo.egipcio.service.ReservaService;

/**
 * Resumen del empleado e históricos generales (solo lectura).
 * SecurityConfig exige ROLE_EMPLEADO en /empleado/**.
 */
@Controller
@RequestMapping("/empleado")
public class EmpleadoController {

    private final EmpleadoService empleadoService;
    private final HistorialGeneralService historialService;
    private final CompraService compraService;
    private final ReservaService reservaService;
    private final GestionOperacionesService operacionesService;

    public EmpleadoController(EmpleadoService empleadoService, HistorialGeneralService historialService,
            CompraService compraService, ReservaService reservaService, GestionOperacionesService operacionesService) {
        this.empleadoService = empleadoService;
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
    public String resumen(Authentication autenticacion, Model model) {
        empleadoService.empleadoActivo(autenticacion.getName());
        model.addAttribute("estadisticas", empleadoService.estadisticas());
        model.addAttribute("ultimosDias", empleadoService.comprasUltimosSieteDias());
        model.addAttribute("comprasRecientes", empleadoService.comprasRecientes());
        model.addAttribute("seccion", "resumen");
        return "empleado/index";
    }

    @GetMapping("/historial/compras")
    public String historialCompras(@ModelAttribute("filtro") FiltroHistorialDTO filtro, BindingResult errores,
            Authentication autenticacion, Model model) {
        empleadoService.empleadoActivo(autenticacion.getName());
        String error = errores.hasErrors() ? "Revisa los filtros: hay un valor con formato incorrecto."
                : historialService.validar(filtro);
        if (error == null) {
            model.addAttribute("pagina", historialService.compras(filtro));
            model.addAttribute("indicadores", historialService.indicadores(filtro));
        }
        model.addAttribute("errorFiltro", error);
        model.addAttribute("seccion", "historial-compras");
        return "empleado/historial/compras";
    }

    @GetMapping("/historial/compras/{codigo}")
    public String detalleCompra(@PathVariable String codigo, Authentication autenticacion, Model model) {
        empleadoService.empleadoActivo(autenticacion.getName());
        model.addAttribute("comprobante", compraService.obtenerComprobanteGeneral(codigo));
        model.addAttribute("seccion", "historial-compras");
        return "empleado/historial/compra-detalle";
    }

    @GetMapping("/historial/reservas")
    public String historialReservas(@ModelAttribute("filtro") FiltroHistorialDTO filtro, BindingResult errores,
            Authentication autenticacion, Model model) {
        empleadoService.empleadoActivo(autenticacion.getName());
        String error = errores.hasErrors() ? "Revisa los filtros: hay un valor con formato incorrecto."
                : historialService.validar(filtro);
        if (error == null) {
            model.addAttribute("pagina", historialService.reservas(filtro));
        }
        model.addAttribute("salas", operacionesService.listarSalas());
        model.addAttribute("errorFiltro", error);
        model.addAttribute("seccion", "historial-reservas");
        return "empleado/historial/reservas";
    }

    @GetMapping("/historial/reservas/{codigo}")
    public String detalleReserva(@PathVariable String codigo, Authentication autenticacion, Model model) {
        empleadoService.empleadoActivo(autenticacion.getName());
        model.addAttribute("comprobante", reservaService.obtenerComprobanteGeneral(codigo));
        model.addAttribute("seccion", "historial-reservas");
        return "empleado/historial/reserva-detalle";
    }
}
