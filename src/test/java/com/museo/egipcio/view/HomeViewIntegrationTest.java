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
class HomeViewIntegrationTest {

    @LocalServerPort
    private int port;

    private final TestRestTemplate http = new TestRestTemplate();

    @Test
    void renderizaElHomeCompletoConContenidoDinamico() {
        ResponseEntity<String> response = http.getForEntity(url("/"), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody())
                .contains("Descubre la civilización más fascinante del mundo")
                .contains(
                        "El legado de los faraones",
                        "Arte para la eternidad",
                        "Voces escritas en piedra",
                        "Tesoros de Tutankamón",
                        "Estatua de Ramsés II",
                        "Barca solar de Keops",
                        "Colecciones del antiguo Egipto")
                .contains(
                        "Tienda de recuerdos",
                        "Atención en lengua de señas",
                        "Accesibilidad visual",
                        "Visitas guiadas")
                .contains("Proyecto académico no oficial")
                .contains("Recurso 3D pendiente")
                .contains("href=\"/tickets\"")
                .contains("src=\"/img/home/hero-museo.jpg\"");
    }

    @Test
    void sirveLosRecursosLocalesPrincipales() {
        verificarRecurso("/css/styles.css", MediaType.valueOf("text/css"));
        verificarRecurso("/css/home.css", MediaType.valueOf("text/css"));
        verificarRecurso("/js/home.js", MediaType.valueOf("text/javascript"));
        verificarRecurso("/img/home/hero-museo.jpg", MediaType.IMAGE_JPEG);
    }

    @Test
    void laPaginaDeCreditosEsPublicaYCitaCadaFotografia() {
        ResponseEntity<String> response = http.getForEntity(url("/creditos"), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody())
                .contains("Wikimedia Commons")
                .contains("/img/home/hero-museo.jpg", "/img/galeria/divinidades.jpg", "/img/exposiciones/faraones.jpg")
                .contains("CC BY-SA 4.0", "CC0");
    }

    @Test
    void sirveYDeclaraElFaviconLocal() {
        ResponseEntity<String> response = http.getForEntity(url("/"), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody())
                .contains("rel=\"icon\"")
                .contains("type=\"image/svg+xml\"")
                .contains("href=\"/favicon.svg\"");
        verificarRecurso("/favicon.svg", MediaType.valueOf("image/svg+xml"));
    }

    private void verificarRecurso(String ruta, MediaType tipoEsperado) {
        ResponseEntity<String> response = http.getForEntity(url(ruta), String.class);

        assertThat(response.getStatusCode()).as(ruta).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType()).as(ruta).isNotNull();
        assertThat(response.getHeaders().getContentType().isCompatibleWith(tipoEsperado)).as(ruta).isTrue();
    }

    private String url(String ruta) {
        return "http://localhost:" + port + ruta;
    }
}
