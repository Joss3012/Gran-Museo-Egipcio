package com.museo.egipcio.security;

import java.io.IOException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import com.museo.egipcio.model.AccionBitacora;
import com.museo.egipcio.service.BitacoraService;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Registra el intento y muestra la página 403 conservando el código HTTP 403. */
@Component
public class AccesoDenegadoHandler implements AccessDeniedHandler {

    private final BitacoraService bitacoraService;

    public AccesoDenegadoHandler(BitacoraService bitacoraService) {
        this.bitacoraService = bitacoraService;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException excepcion) throws IOException, ServletException {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        String correo = autenticacion != null ? autenticacion.getName() : null;
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        bitacoraService.registrarPorCorreo(correo, AccionBitacora.ACCESO_DENEGADO,
                request.getMethod() + " " + ruta, request);

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.getRequestDispatcher("/acceso-denegado").forward(request, response);
    }
}
