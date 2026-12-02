package com.museo.egipcio.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

/**
 * Catálogo de imágenes y modelos 3D que ya existen dentro del proyecto
 * (static/img y static/models). El empleado elige de esta lista, así nunca se
 * guarda una ruta arbitraria. No hay subida de archivos: los recursos son de solo lectura.
 */
@Component
public class RecursosMultimedia {

    private final List<String> imagenes;
    private final List<String> modelos;

    public RecursosMultimedia() {
        this.imagenes = buscar("img", "svg", "webp", "png", "jpg", "jpeg");
        this.modelos = buscar("models", "glb", "gltf");
    }

    public List<String> imagenes() {
        return imagenes;
    }

    public List<String> modelos() {
        return modelos;
    }

    public boolean esImagenPermitida(String ruta) {
        return ruta != null && imagenes.contains(ruta);
    }

    public boolean esModeloPermitido(String ruta) {
        return ruta != null && modelos.contains(ruta);
    }

    /** Busca en el classpath (funciona igual en el IDE y dentro del WAR). */
    private static List<String> buscar(String carpeta, String... extensiones) {
        PathMatchingResourcePatternResolver buscador = new PathMatchingResourcePatternResolver();
        List<String> rutas = new ArrayList<>();
        try {
            for (String extension : extensiones) {
                for (Resource recurso : buscador.getResources("classpath:static/" + carpeta + "/**/*." + extension)) {
                    String url = recurso.getURL().toString();
                    int inicio = url.indexOf("/static/");
                    if (inicio >= 0) {
                        rutas.add(url.substring(inicio + "/static".length()));
                    }
                }
            }
        } catch (IOException excepcion) {
            throw new UncheckedIOException("No se pudo leer el catálogo de recursos multimedia", excepcion);
        }
        return rutas.stream().distinct().sorted().toList();
    }
}
