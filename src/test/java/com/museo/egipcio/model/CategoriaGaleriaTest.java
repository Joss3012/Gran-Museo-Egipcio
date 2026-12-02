package com.museo.egipcio.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CategoriaGaleriaTest {

    @Test
    void exponeCategoriasEnElOrdenYConLosSlugsDeLaInterfaz() {
        assertThat(CategoriaGaleria.values())
                .extracting(CategoriaGaleria::getEtiqueta)
                .containsExactly("Exposiciones", "Esculturas", "Arquitectura", "Artefactos");
        assertThat(CategoriaGaleria.values())
                .extracting(CategoriaGaleria::getSlug)
                .containsExactly("exposiciones", "esculturas", "arquitectura", "artefactos");
    }
}
