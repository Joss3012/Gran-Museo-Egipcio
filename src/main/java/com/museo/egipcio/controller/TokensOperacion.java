package com.museo.egipcio.controller;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import jakarta.servlet.http.HttpSession;

/**
 * Tokens de operación de un solo uso guardados en la sesión del servidor.
 * Los usan tickets y reservas para distinguir una operación nueva de un reenvío.
 */
final class TokensOperacion {

    static final String COMPRAS = "tokensCompra";
    static final String RESERVAS = "tokensReserva";
    private static final int MAXIMO = 20;

    private TokensOperacion() {
    }

    /** Emite un token nuevo para esta sesión (se conservan como máximo 20). */
    @SuppressWarnings("unchecked")
    static UUID emitir(HttpSession sesion, String tipo) {
        synchronized (sesion) {
            Set<UUID> tokens = (Set<UUID>) sesion.getAttribute(tipo);
            if (tokens == null) {
                tokens = new LinkedHashSet<>();
            }
            UUID token = UUID.randomUUID();
            tokens.add(token);
            while (tokens.size() > MAXIMO) {
                tokens.remove(tokens.iterator().next());
            }
            sesion.setAttribute(tipo, tokens);
            return token;
        }
    }

    @SuppressWarnings("unchecked")
    static boolean fueEmitido(HttpSession sesion, String tipo, UUID token) {
        synchronized (sesion) {
            Set<UUID> tokens = (Set<UUID>) sesion.getAttribute(tipo);
            return tokens != null && tokens.contains(token);
        }
    }

    @SuppressWarnings("unchecked")
    static void consumir(HttpSession sesion, String tipo, UUID token) {
        synchronized (sesion) {
            Set<UUID> tokens = (Set<UUID>) sesion.getAttribute(tipo);
            if (tokens != null) {
                tokens.remove(token);
                sesion.setAttribute(tipo, tokens);
            }
        }
    }
}
