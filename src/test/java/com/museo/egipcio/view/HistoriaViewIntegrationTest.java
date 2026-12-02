package com.museo.egipcio.view;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HistoriaViewIntegrationTest {

    private static final int LIMITE_MODELO_BYTES = 5 * 1024 * 1024;

    @LocalServerPort
    private int port;

    private final TestRestTemplate http = new TestRestTemplate();

    @Test
    void renderizaLaPaginaDefinitivaDeHistoria() {
        ResponseEntity<String> response = http.getForEntity(url("/historia"), String.class);
        String html = response.getBody();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(html)
                .doesNotContain("Módulo en preparación")
                .contains("Nuestra historia", "Un legado que trasciende el tiempo")
                .contains("El susurro de la barca de Keops", "El museo y su legado")
                .contains("Descubre la historia en persona")
                .contains("href=\"/tickets\"", "href=\"/reservas\"")
                .contains("data-src=\"/models/historia/barca-solar-keops.glb\"")
                .contains("camera-controls")
                .contains("/vendor/model-viewer/4.2.0/model-viewer.min.js")
                .contains("Más de 100.000", "Galerías principales");
        assertThat(contar(html, "<h1")).isEqualTo(1);
        assertThat(contar(html, "<model-viewer")).isEqualTo(1);
    }

    @Test
    void elModeloGlbExisteEsBinarioValidoYNoSuperaCincoMegabytes() {
        ResponseEntity<byte[]> response = http.getForEntity(url("/models/historia/barca-solar-keops.glb"), byte[].class);
        byte[] glb = response.getBody();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(glb).isNotNull();
        assertThat(glb.length).isPositive().isLessThanOrEqualTo(LIMITE_MODELO_BYTES);
        assertThat(new String(glb, 0, 4)).isEqualTo("glTF");
    }

    @Test
    void sirveLosRecursosPropiosDeHistoria() {
        for (String ruta : new String[] {
                "/css/historia.css",
                "/js/historia.js",
                "/vendor/model-viewer/4.2.0/model-viewer.min.js",
                "/img/historia/barca-solar-previa.jpg",
                "/img/exposiciones/barca-solar.jpg" }) {
            assertThat(http.getForEntity(url(ruta), byte[].class).getStatusCode()).as(ruta).isEqualTo(HttpStatus.OK);
        }
    }

    private String url(String ruta) {
        return "http://localhost:" + port + ruta;
    }

    private static int contar(String texto, String patron) {
        return texto.split(java.util.regex.Pattern.quote(patron), -1).length - 1;
    }
}
