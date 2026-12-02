package com.museo.egipcio.model;

public enum TipoExposicion {
    TEMPORAL("Temporal"),
    PERMANENTE("Permanente");

    private final String etiqueta;

    TipoExposicion(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
