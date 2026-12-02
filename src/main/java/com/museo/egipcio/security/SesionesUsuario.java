package com.museo.egipcio.security;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

/**
 * Cierra todas las sesiones abiertas de un usuario. Spring Security rechaza una
 * sesión marcada como expirada en su siguiente petición y la envía al login.
 * (El registro vive en la memoria de este servidor: válido para una sola instancia.)
 */
@Component
public class SesionesUsuario {

    private final SessionRegistry registro;

    public SesionesUsuario(SessionRegistry registro) {
        this.registro = registro;
    }

    public void cerrarTodas(String correo) {
        for (Object principal : registro.getAllPrincipals()) {
            if (principal instanceof UserDetails usuario && usuario.getUsername().equals(correo)) {
                for (SessionInformation sesion : registro.getAllSessions(principal, false)) {
                    sesion.expireNow();
                }
            }
        }
    }
}
