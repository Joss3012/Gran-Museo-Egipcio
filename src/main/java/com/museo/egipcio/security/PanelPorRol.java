package com.museo.egipcio.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

/** Ruta fija del panel de cada rol. Nunca se usa una URL enviada por el usuario. */
public final class PanelPorRol {

    private PanelPorRol() {
    }

    public static String ruta(Authentication autenticacion) {
        for (GrantedAuthority autoridad : autenticacion.getAuthorities()) {
            switch (autoridad.getAuthority()) {
                case "ROLE_ADMINISTRADOR":
                    return "/admin";
                case "ROLE_EMPLEADO":
                    return "/empleado";
                case "ROLE_CLIENTE":
                    return "/cliente";
                default:
                    break;
            }
        }
        return "/";
    }
}
