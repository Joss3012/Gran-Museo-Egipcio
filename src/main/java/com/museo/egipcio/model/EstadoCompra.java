package com.museo.egipcio.model;

/**
 * Estados de una compra. Se guardan como texto (EnumType.STRING), nunca como número.
 * PENDIENTE y APROBADA ocupan cupos; RECHAZADA los libera.
 */
public enum EstadoCompra {
    PENDIENTE("Pendiente de aprobación"),
    APROBADA("Aprobada"),
    RECHAZADA("Rechazada");

    private final String etiqueta;

    EstadoCompra(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
