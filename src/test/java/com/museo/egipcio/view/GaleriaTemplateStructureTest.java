package com.museo.egipcio.view;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class GaleriaTemplateStructureTest {

    private static final Path GALERIA = Path.of("src/main/resources/templates/galeria.html");
    private static final Path HEAD = Path.of("src/main/resources/templates/fragments/head.html");

    @Test
    void mantieneEstructuraSemanticaFragmentosYUnSoloTituloPrincipal() throws IOException {
        String html = Files.readString(GALERIA);

        assertThat(html)
                .contains("<html lang=\"es\" class=\"no-js\"")
                .contains("class=\"skip-link\"")
                .contains("fragments/head :: head('Galería', '/css/galeria.css')")
                .contains("fragments/navbar :: navbar(${paginaActiva})")
                .contains("fragments/footer :: footer")
                .contains("<main")
                .contains("<section");
        assertThat(contar(html, "<h1")).isEqualTo(1);
    }

    @Test
    void declaraElEncabezadoExactoYLasRutasDeContexto() throws IOException {
        String html = Files.readString(GALERIA);
        String head = Files.readString(HEAD);

        assertThat(html)
                .contains("Inicio")
                .contains("Galería")
                .contains("Explora nuestro patrimonio")
                .contains("Galería de imágenes")
                .contains("Descubre los tesoros, monumentos y maravillas que cuentan la historia del antiguo Egipto")
                .contains("th:href=\"@{/}\"")
                .contains("'/css/galeria.css'")
                .contains("th:src=\"@{/js/galeria.js}\"");
        assertThat(head).contains("th:href=\"@{${cssPagina}}\"");
    }

    @Test
    void renderizaFiltrosYTarjetasDesdeElModeloThymeleaf() throws IOException {
        String html = Files.readString(GALERIA);

        assertThat(html)
                .contains("th:each=\"categoria : ${categorias}\"")
                .contains("th:each=\"imagen : ${imagenes}\"")
                .contains("th:src=\"@{${imagen.rutaImagen}}\"")
                .contains("th:text=\"${imagen.titulo}\"")
                .contains("aria-pressed")
                .contains("aria-live=\"polite\"")
                .contains("data-categoria")
                .contains("data-titulo")
                .contains("data-descripcion")
                .contains("data-imagen")
                .contains("data-alt")
                .contains("data-autor")
                .contains("data-fuente")
                .contains("data-licencia");
    }

    @Test
    void defineUnSoloLightboxReutilizableYDegradacionProgresiva() throws IOException {
        String html = Files.readString(GALERIA);

        assertThat(contar(html, "id=\"modalGaleria\"")).isEqualTo(1);
        assertThat(html)
                .contains("id=\"estadoVacioGaleria\"")
                .contains("hidden")
                .contains("No hay imágenes disponibles en esta categoría")
                .contains("Ver todas las imágenes")
                .contains("<noscript>")
                .contains("loading=\"lazy\"");
    }

    private int contar(String texto, String fragmento) {
        return (texto.length() - texto.replace(fragmento, "").length()) / fragmento.length();
    }
}
