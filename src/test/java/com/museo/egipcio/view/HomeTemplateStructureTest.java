package com.museo.egipcio.view;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class HomeTemplateStructureTest {

    private static final Path HOME = Path.of("src/main/resources/templates/index.html");
    private static final Path HEAD = Path.of("src/main/resources/templates/fragments/head.html");
    private static final Path NAVBAR = Path.of("src/main/resources/templates/fragments/navbar.html");
    private static final Path GLOBAL_STYLES = Path.of("src/main/resources/static/css/styles.css");

    @Test
    void mantieneLaEstructuraSemanticaYUnSoloTituloPrincipal() throws IOException {
        String html = Files.readString(HOME);

        assertThat(html)
                .contains("<html lang=\"es\"")
                .contains("class=\"skip-link\"")
                .contains("<header")
                .contains("<main")
                .contains("<section")
                .contains("<article")
                .contains("<footer");
        assertThat(contar(html, "<h1")).isEqualTo(1);
    }

    @Test
    void renderizaLasTresColeccionesDesdeThymeleaf() throws IOException {
        String html = Files.readString(HOME);

        assertThat(html)
                .contains("th:each=\"exposicion : ${exposicionesTemporales}\"")
                .contains("th:each=\"exposicion : ${exposicionesPermanentes}\"")
                .contains("th:each=\"servicio : ${servicios}\"")
                .contains("th:text=\"${exposicion.nombre}\"")
                .contains("th:src=\"@{${exposicion.rutaImagen}}\"");
    }

    @Test
    void usaRutasDeContextoYCargaDiferidaFueraDelHero() throws IOException {
        String html = Files.readString(HOME);

        assertThat(html)
                .contains("th:href=\"@{/tickets}\"")
                .contains("th:src=\"@{/img/home/hero-museo.jpg}\"")
                .contains("loading=\"lazy\"")
                .doesNotContain("loading=\"lazy\" class=\"hero-image\"");
    }

    @Test
    void conservaNavegacionYEstado3dSinJavaScript() throws IOException {
        String html = Files.readString(HOME);
        String head = Files.readString(HEAD);
        String navbar = Files.readString(NAVBAR);
        String styles = Files.readString(GLOBAL_STYLES);

        assertThat(html)
                .contains("<html lang=\"es\" class=\"no-js\"")
                .contains("class=\"model-status-inline\"");
        assertThat(head).contains("classList.remove(\"no-js\")");
        assertThat(navbar)
                .contains("th:href=\"@{/registro}\"")
                .contains("th:href=\"@{/login}\"");
        assertThat(styles)
                .contains(".no-js .navbar-collapse")
                .contains(".no-js .navbar-toggler");
    }

    @Test
    void declaraImagenesResponsivasYFocoConContraste() throws IOException {
        String styles = Files.readString(GLOBAL_STYLES);

        assertThat(styles)
                .contains("height: auto;")
                .contains("outline: 3px solid var(--gold-700);")
                .contains(".site-header :focus-visible");
    }

    @Test
    void indicaLaPaginaActivaEnLosEnlacesDeAutenticacion() throws IOException {
        String navbar = Files.readString(NAVBAR);
        String styles = Files.readString(GLOBAL_STYLES);

        assertThat(navbar)
                .contains("paginaActiva == 'registro'")
                .contains("paginaActiva == 'login'");
        assertThat(styles)
                .contains("--bs-btn-active-color: var(--ivory);")
                .contains("--bs-btn-active-bg: var(--gold-700);")
                .contains("--bs-btn-active-border-color: var(--gold-700);");
    }

    private int contar(String texto, String fragmento) {
        return (texto.length() - texto.replace(fragmento, "").length()) / fragmento.length();
    }
}
