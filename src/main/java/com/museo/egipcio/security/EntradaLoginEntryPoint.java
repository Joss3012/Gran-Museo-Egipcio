package com.museo.egipcio.security;

import java.io.IOException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Envía al login a quien no ha iniciado sesión. Si traía una sesión ya
 * caducada, añade ?expirada para avisarle.
 */
@Component
public class EntradaLoginEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException excepcion) throws IOException {
        boolean sesionCaducada = request.getRequestedSessionId() != null && !request.isRequestedSessionIdValid();
        response.sendRedirect(request.getContextPath() + (sesionCaducada ? "/login?expirada" : "/login"));
    }
}
