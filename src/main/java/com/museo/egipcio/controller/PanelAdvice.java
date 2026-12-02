package com.museo.egipcio.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.ResponseStatus;

import com.museo.egipcio.security.UsuarioAutenticado;
import com.museo.egipcio.service.CompraService.CompraNoEncontradaException;
import com.museo.egipcio.service.GestionContenidosService.NoEncontradoException;
import com.museo.egipcio.service.ReservaService.ReservaNoEncontradaException;
import com.museo.egipcio.service.UsuarioService.CuentaNoHabilitadaException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Comportamiento común de los controladores de los paneles del empleado y del administrador. */
@ControllerAdvice(assignableTypes = { EmpleadoController.class, EmpleadoContenidoController.class,
        EmpleadoOperacionController.class, AdminController.class, AdminUsuarioController.class,
        AdminBitacoraController.class })
public class PanelAdvice {

    /** Nombre que se muestra en el encabezado del panel. */
    @ModelAttribute("nombrePanel")
    public String nombrePanel(Authentication autenticacion) {
        return autenticacion != null && autenticacion.getPrincipal() instanceof UsuarioAutenticado usuario
                ? usuario.getNombreCompleto() : "";
    }

    @ExceptionHandler({ NoEncontradoException.class, CompraNoEncontradaException.class,
            ReservaNoEncontradaException.class })
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String noEncontrado() {
        return "error/404";
    }

    /** Si la cuenta se bloqueó con la sesión abierta, se cierra la sesión y se vuelve al login. */
    @ExceptionHandler(CuentaNoHabilitadaException.class)
    public String cuentaNoHabilitada(HttpServletRequest request, HttpServletResponse response) {
        new SecurityContextLogoutHandler().logout(request, response,
                SecurityContextHolder.getContext().getAuthentication());
        return "redirect:/login?error";
    }
}
