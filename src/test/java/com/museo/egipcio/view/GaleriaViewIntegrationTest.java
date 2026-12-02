package com.museo.egipcio.view;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GaleriaViewIntegrationTest {

    @LocalServerPort
    private int port;

    private final TestRestTemplate http = new TestRestTemplate();

    @Test
    void renderizaAmbasVariantesDeLaGaleriaDefinitiva() {
        for (String ruta : List.of("/galeria", "/galeria/")) {
            ResponseEntity<String> response = http.getForEntity(url(ruta), String.class);

            assertThat(response.getStatusCode()).as(ruta).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody()).as(ruta)
                    .doesNotContain("Módulo en preparación")
                    .contains("Explora nuestro patrimonio")
                    .contains("Galería de imágenes")
                    .contains("Descubre los tesoros, monumentos y maravillas que cuentan la historia del antiguo Egipto")
                    .contains("Mostrando 12 imágenes")
                    .contains("href=\"/galeria\"")
                    .contains("aria-current=\"page\"");
        }
    }

    @Test
    void renderizaDoceTarjetasCuatroCategoriasYUnSoloLightboxDeGaleria() {
        String html = http.getForObject(url("/galeria"), String.class);

        assertThat(contar(html, "class=\"gallery-card\"")).isEqualTo(12);
        assertThat(contar(html, "id=\"modalGaleria\"")).isEqualTo(1);
        assertThat(html)
                .contains("Todas", "Exposiciones", "Esculturas", "Arquitectura", "Artefactos")
                .contains(
                        "Tesoros de Tutankamón",
                        "Colecciones del antiguo Egipto",
                        "Exposición de arte funerario",
                        "Estatua de Ramsés II",
                        "Esculturas de faraones",
                        "Divinidades egipcias",
                        "Fachada del museo",
                        "Gran escalinata",
                        "Galerías interiores",
                        "Máscara funeraria",
                        "Barca solar de Keops",
                        "Papiros y jeroglíficos");
    }

    @Test
    void noSolicitaUnaImagenVaciaAntesDeAbrirElLightbox() {
        String html = http.getForObject(url("/galeria"), String.class);

        assertThat(html).doesNotContain("id=\"imagenModalGaleria\" class=\"gallery-modal-image\" src=\"\"");
    }

    @Test
    void sirveLosRecursosLocalesNuevos() {
        verificarRecurso("/css/galeria.css", MediaType.valueOf("text/css"));
        verificarRecurso("/js/galeria.js", MediaType.valueOf("text/javascript"));
        verificarRecurso("/img/galeria/divinidades.jpg", MediaType.IMAGE_JPEG);
        verificarRecurso("/img/galeria/fachada-museo.jpg", MediaType.IMAGE_JPEG);
        verificarRecurso("/img/galeria/gran-escalinata.jpg", MediaType.IMAGE_JPEG);
        verificarRecurso("/img/galeria/galerias-interiores.jpg", MediaType.IMAGE_JPEG);
        verificarRecurso("/img/galeria/mascara-tutankamon.jpg", MediaType.IMAGE_JPEG);
    }

    private void verificarRecurso(String ruta, MediaType tipoEsperado) {
        ResponseEntity<String> response = http.getForEntity(url(ruta), String.class);

        assertThat(response.getStatusCode()).as(ruta).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType()).as(ruta).isNotNull();
        assertThat(response.getHeaders().getContentType().isCompatibleWith(tipoEsperado)).as(ruta).isTrue();
    }

    private int contar(String texto, String fragmento) {
        return (texto.length() - texto.replace(fragmento, "").length()) / fragmento.length();
    }

    private String url(String ruta) {
        return "http://localhost:" + port + ruta;
    }
}
