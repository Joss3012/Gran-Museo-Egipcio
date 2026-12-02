package com.museo.egipcio.model;

/** Parte de la página Historia en la que se muestra un contenido. */
public enum SeccionHistoria {
    HISTORIA("Historia del museo"),
    INDICADOR("Indicadores"),
    BARCA("Barca solar de Keops"),
    LEGADO("Legado cultural"),
    IMAGEN_BARCA("Imagen de la barca solar");

    private final String etiqueta;

    SeccionHistoria(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
