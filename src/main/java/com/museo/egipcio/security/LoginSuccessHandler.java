package com.museo.egipcio.security;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.museo.egipcio.model.AccionBitacora;
import com.museo.egipcio.service.BitacoraService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Registra el inicio de sesión y redirige siempre al panel fijo del rol. */
@Component
public class LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final BitacoraService bitacoraService;

    public LoginSuccessHandler(BitacoraService bitacoraService) {
        this.bitacoraService = bitacoraService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication autenticacion) throws IOException {
        bitacoraService.registrarPorCorreo(autenticacion.getName(), AccionBitacora.LOGIN_EXITOSO,
                "Inicio de sesión correcto", request);
        // Un cliente que inició sesión desde tickets o reservas vuelve allí con su selección.
        boolean esCliente = autenticacion.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CLIENTE"));
        String destino = esCliente
                ? DestinoTrasLogin.tomar(request.getSession(false)).orElse(PanelPorRol.ruta(autenticacion))
                : PanelPorRol.ruta(autenticacion);
        response.sendRedirect(request.getContextPath() + destino);
    }
}
