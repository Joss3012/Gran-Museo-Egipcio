package com.museo.egipcio.model;

/** Tipos de evento admitidos; el backend solo acepta estos valores. */
public enum TipoEvento {
    CONFERENCIA("Conferencia"),
    EXPOSICION("Exposición"),
    ACTIVIDAD_ACADEMICA("Actividad académica"),
    EVENTO_CULTURAL("Evento cultural"),
    REUNION_INSTITUCIONAL("Reunión institucional"),
    OTRO("Otro");

    private final String etiqueta;

    TipoEvento(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
