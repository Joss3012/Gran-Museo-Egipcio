package com.museo.egipcio.security;

import java.io.IOException;

import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import com.museo.egipcio.model.AccionBitacora;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.UsuarioRepository;
import com.museo.egipcio.service.BitacoraService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Registra el motivo real en la bitácora, pero al visitante siempre le muestra
 * el mismo mensaje genérico para no revelar si un correo existe.
 */
@Component
public class LoginFailureHandler implements AuthenticationFailureHandler {

    private final BitacoraService bitacoraService;
    private final UsuarioRepository usuarioRepository;

    public LoginFailureHandler(BitacoraService bitacoraService, UsuarioRepository usuarioRepository) {
        this.bitacoraService = bitacoraService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException excepcion) throws IOException {
        String correo = Usuario.normalizarCorreo(request.getParameter("correo"));
        Usuario usuario = correo == null ? null : usuarioRepository.findByCorreo(correo).orElse(null);

        if (excepcion instanceof LockedException) {
            bitacoraService.registrar(usuario, AccionBitacora.ACCESO_CUENTA_BLOQUEADA,
                    "Intento de inicio de sesión de una cuenta bloqueada", request);
        } else {
            // Si el correo no existe no se guarda lo escrito (podría contener datos sensibles mal tecleados).
            String detalle = usuario == null ? "Correo no registrado" : "Contraseña incorrecta";
            bitacoraService.registrar(usuario, AccionBitacora.LOGIN_FALLIDO, detalle, request);
        }
        response.sendRedirect(request.getContextPath() + "/login?error");
    }
}
