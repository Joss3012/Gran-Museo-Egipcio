package com.museo.egipcio.security;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.stereotype.Component;

import com.museo.egipcio.model.AccionBitacora;
import com.museo.egipcio.service.BitacoraService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Se ejecuta tras invalidar la sesión; Spring Security le entrega quién salió. */
@Component
public class LogoutExitosoHandler implements LogoutSuccessHandler {

    private final BitacoraService bitacoraService;

    public LogoutExitosoHandler(BitacoraService bitacoraService) {
        this.bitacoraService = bitacoraService;
    }

    @Override
    public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication autenticacion) throws IOException {
        if (autenticacion != null) {
            bitacoraService.registrarPorCorreo(autenticacion.getName(), AccionBitacora.LOGOUT,
                    "Cierre de sesión", request);
        }
        response.sendRedirect(request.getContextPath() + "/login?logout");
    }
}
