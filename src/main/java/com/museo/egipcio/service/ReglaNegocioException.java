package com.museo.egipcio.service;

/** Operación rechazada por una regla del negocio; el mensaje se muestra tal cual al usuario. */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
