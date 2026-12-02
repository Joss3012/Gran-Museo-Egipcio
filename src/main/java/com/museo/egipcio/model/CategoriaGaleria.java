package com.museo.egipcio.model;

public enum CategoriaGaleria {

    EXPOSICIONES("Exposiciones", "exposiciones"),
    ESCULTURAS("Esculturas", "esculturas"),
    ARQUITECTURA("Arquitectura", "arquitectura"),
    ARTEFACTOS("Artefactos", "artefactos");

    private final String etiqueta;
    private final String slug;

    CategoriaGaleria(String etiqueta, String slug) {
        this.etiqueta = etiqueta;
        this.slug = slug;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getSlug() {
        return slug;
    }
}
