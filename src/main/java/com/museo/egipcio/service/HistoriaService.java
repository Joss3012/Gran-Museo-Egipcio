package com.museo.egipcio.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.museo.egipcio.model.ContenidoHistorico;
import com.museo.egipcio.model.ModeloTridimensional;
import com.museo.egipcio.model.SeccionHistoria;
import com.museo.egipcio.repository.ContenidoHistoricoRepository;
import com.museo.egipcio.repository.ModeloTridimensionalRepository;

/**
 * Contenidos de la página Historia leídos desde PostgreSQL.
 * Los datos históricos iniciales se contrastaron con Wikipedia (consulta: 30/11/2026).
 */
@Service
public class HistoriaService {

    static final String FUENTE_MUSEO = "Wikipedia, «Grand Egyptian Museum» (consultado el 30/11/2026)";
    static final String FUENTE_BARCA = "Wikipedia, «Khufu ship» (consultado el 30/11/2026)";

    private final ContenidoHistoricoRepository contenidoRepository;
    private final ModeloTridimensionalRepository modeloRepository;

    public HistoriaService(ContenidoHistoricoRepository contenidoRepository,
            ModeloTridimensionalRepository modeloRepository) {
        this.contenidoRepository = contenidoRepository;
        this.modeloRepository = modeloRepository;
    }

    @Transactional(readOnly = true)
    public List<ContenidoHistorico> obtenerSeccionesHistoricas() {
        return activos(SeccionHistoria.HISTORIA);
    }

    @Transactional(readOnly = true)
    public List<ContenidoHistorico> obtenerIndicadores() {
        return activos(SeccionHistoria.INDICADOR);
    }

    @Transactional(readOnly = true)
    public List<ContenidoHistorico> obtenerContenidosBarca() {
        return activos(SeccionHistoria.BARCA);
    }

    @Transactional(readOnly = true)
    public List<ContenidoHistorico> obtenerLegado() {
        return activos(SeccionHistoria.LEGADO);
    }

    /** Modelo 3D activo, o null si fue desactivado (la vista muestra entonces una alternativa). */
    @Transactional(readOnly = true)
    public ModeloTridimensional obtenerModeloPrincipal() {
        return modeloRepository.findFirstByActivoTrueOrderByIdAsc().orElse(null);
    }

    /** Imagen de la sección de la barca, o null si está desactivada. */
    @Transactional(readOnly = true)
    public ContenidoHistorico obtenerImagenBarca() {
        return activos(SeccionHistoria.IMAGEN_BARCA).stream().findFirst().orElse(null);
    }

    public String obtenerFuenteMuseo() {
        return FUENTE_MUSEO;
    }

    public String obtenerFuenteBarca() {
        return FUENTE_BARCA;
    }

    private List<ContenidoHistorico> activos(SeccionHistoria seccion) {
        return contenidoRepository.findBySeccionAndActivoTrueOrderByOrdenVisualizacionAsc(seccion);
    }
}
