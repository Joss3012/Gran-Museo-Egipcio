package com.museo.egipcio.model;

/**
 * Estados de una solicitud de reserva (guardados como texto, nunca como número).
 * PENDIENTE y APROBADA ocupan el horario; RECHAZADA lo libera.
 */
public enum EstadoReserva {
    PENDIENTE("Pendiente de aprobación"),
    APROBADA("Aprobada"),
    RECHAZADA("Rechazada");

    private final String etiqueta;

    EstadoReserva(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
