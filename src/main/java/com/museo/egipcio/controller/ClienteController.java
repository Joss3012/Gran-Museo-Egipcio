package com.museo.egipcio.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.museo.egipcio.dto.CambioPasswordDTO;
import com.museo.egipcio.dto.FiltroHistorialDTO;
import com.museo.egipcio.dto.PerfilClienteDTO;
import com.museo.egipcio.security.SesionesUsuario;
import com.museo.egipcio.service.ClienteService;
import com.museo.egipcio.service.UsuarioService;
import com.museo.egipcio.service.UsuarioService.CuentaNoHabilitadaException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

/**
 * Panel del cliente. SecurityConfig ya exige ROLE_CLIENTE en /cliente/**.
 * Los comprobantes siguen en CompraController y ReservaController.
 */
@Controller
@RequestMapping("/cliente")
public class ClienteController {

    private final ClienteService clienteService;
    private final UsuarioService usuarioService;
    private final SesionesUsuario sesionesUsuario;

    public ClienteController(ClienteService clienteService, UsuarioService usuarioService,
            SesionesUsuario sesionesUsuario) {
        this.clienteService = clienteService;
        this.usuarioService = usuarioService;
        this.sesionesUsuario = sesionesUsuario;
    }

    // Solo se aceptan estos campos del navegador (nunca un id de usuario, rol o estado).
    @InitBinder("filtro")
    void camposFiltro(WebDataBinder binder) {
        binder.setAllowedFields("desde", "hasta", "estado", "pagina");
    }

    @InitBinder("cambio")
    void camposCambio(WebDataBinder binder) {
        binder.setAllowedFields("passwordActual", "nuevaPassword", "confirmarPassword");
    }

    /** Datos de la cuenta para el encabezado de todas las páginas del panel (desde PostgreSQL). */
    @ModelAttribute("cuenta")
    public PerfilClienteDTO cuenta(Authentication autenticacion, Model model) {
        PerfilClienteDTO perfil = clienteService.perfil(autenticacion.getName());
        model.addAttribute("nombrePanel", perfil.nombreCompleto());
        return perfil;
    }

    @GetMapping({ "", "/" })
    public String resumen(Authentication autenticacion, Model model) {
        model.addAttribute("resumen", clienteService.resumen(autenticacion.getName()));
        model.addAttribute("seccion", "resumen");
        return "cliente/index";
    }

    @GetMapping("/compras")
    public String compras(@ModelAttribute("filtro") FiltroHistorialDTO filtro, BindingResult errores,
            Authentication autenticacion, Model model) {
        String error = errores.hasErrors() ? "Revisa el formato de las fechas." : clienteService.validarFiltro(filtro);
        if (error == null) {
            model.addAttribute("pagina", clienteService.historialCompras(autenticacion.getName(), filtro));
        }
        model.addAttribute("errorFiltro", error);
        model.addAttribute("seccion", "compras");
        return "cliente/compras";
    }

    @GetMapping("/reservas")
    public String reservas(@ModelAttribute("filtro") FiltroHistorialDTO filtro, BindingResult errores,
            Authentication autenticacion, Model model) {
        String error = errores.hasErrors() ? "Revisa el formato de las fechas." : clienteService.validarFiltro(filtro);
        if (error == null) {
            model.addAttribute("pagina", clienteService.historialReservas(autenticacion.getName(), filtro));
        }
        model.addAttribute("errorFiltro", error);
        model.addAttribute("seccion", "reservas");
        return "cliente/reservas";
    }

    @GetMapping("/perfil")
    public String perfil(Model model) {
        model.addAttribute("seccion", "perfil");
        return "cliente/perfil";
    }

    @GetMapping("/seguridad")
    public String seguridad(Model model) {
        model.addAttribute("cambio", new CambioPasswordDTO());
        model.addAttribute("seccion", "seguridad");
        return "cliente/seguridad";
    }

    @PostMapping("/seguridad/password")
    public String cambiarPassword(@Valid @ModelAttribute("cambio") CambioPasswordDTO cambio, BindingResult errores,
            Authentication autenticacion, HttpServletRequest request, HttpServletResponse response, Model model) {
        if (!errores.hasFieldErrors("nuevaPassword") && !cambio.nuevaDentroDelLimite()) {
            errores.rejectValue("nuevaPassword", "limite", "La nueva contraseña es demasiado larga");
        }
        if (!errores.hasFieldErrors("confirmarPassword") && !cambio.passwordsCoinciden()) {
            errores.rejectValue("confirmarPassword", "coincidencia", "Las contraseñas nuevas no coinciden");
        }

        if (!errores.hasErrors()) {
            switch (usuarioService.cambiarPassword(autenticacion.getName(), cambio, request)) {
                case ACTUALIZADA -> {
                    // Por seguridad se cierran todas sus sesiones (también en otros navegadores)
                    // y el cliente entra de nuevo con su nueva contraseña.
                    sesionesUsuario.cerrarTodas(autenticacion.getName());
                    new SecurityContextLogoutHandler().logout(request, response, autenticacion);
                    return "redirect:/login?passwordActualizada";
                }
                case ACTUAL_INCORRECTA ->
                    errores.rejectValue("passwordActual", "incorrecta", "La contraseña actual no es correcta");
                case IGUAL_A_LA_ACTUAL ->
                    errores.rejectValue("nuevaPassword", "igual", "La nueva contraseña debe ser diferente de la actual");
            }
        }
        model.addAttribute("seccion", "seguridad");
        return "cliente/seguridad";
    }

    /** Si la cuenta se bloqueó con la sesión abierta, se cierra la sesión y se vuelve al login. */
    @ExceptionHandler(CuentaNoHabilitadaException.class)
    public String cuentaNoHabilitada(HttpServletRequest request, HttpServletResponse response) {
        new SecurityContextLogoutHandler().logout(request, response,
                SecurityContextHolder.getContext().getAuthentication());
        return "redirect:/login?error";
    }
}
