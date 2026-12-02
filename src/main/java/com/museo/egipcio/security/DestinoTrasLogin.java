package com.museo.egipcio.security;

import java.util.Optional;
import java.util.Set;

import jakarta.servlet.http.HttpSession;

/**
 * Recuerda en la sesión del servidor a qué módulo volver después de iniciar
 * sesión. Solo acepta rutas internas de una lista fija (nunca una URL enviada
 * por el usuario), así que no permite redirecciones abiertas.
 */
public final class DestinoTrasLogin {

    private static final String ATRIBUTO = "destinoTrasLogin";
    private static final Set<String> PERMITIDOS = Set.of("/tickets", "/reservas");

    private DestinoTrasLogin() {
    }

    public static void guardar(HttpSession sesion, String destino) {
        if (PERMITIDOS.contains(destino)) {
            sesion.setAttribute(ATRIBUTO, destino);
        }
    }

    /** Devuelve el destino (si hay uno válido) y lo elimina de la sesión. */
    public static Optional<String> tomar(HttpSession sesion) {
        if (sesion == null) {
            return Optional.empty();
        }
        Object destino = sesion.getAttribute(ATRIBUTO);
        sesion.removeAttribute(ATRIBUTO);
        return destino instanceof String ruta && PERMITIDOS.contains(ruta) ? Optional.of(ruta) : Optional.empty();
    }
}
