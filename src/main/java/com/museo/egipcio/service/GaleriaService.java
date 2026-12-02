package com.museo.egipcio.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.museo.egipcio.model.CategoriaGaleria;
import com.museo.egipcio.model.ImagenGaleria;
import com.museo.egipcio.repository.ImagenGaleriaRepository;

/** Imágenes de la galería pública leídas desde PostgreSQL. */
@Service
public class GaleriaService {

    private final ImagenGaleriaRepository imagenRepository;

    public GaleriaService(ImagenGaleriaRepository imagenRepository) {
        this.imagenRepository = imagenRepository;
    }

    @Transactional(readOnly = true)
    public List<ImagenGaleria> obtenerImagenesActivas() {
        return imagenRepository.findByActivoTrueOrderByOrdenVisualizacionAscTituloAsc();
    }

    public List<CategoriaGaleria> obtenerCategorias() {
        return List.of(CategoriaGaleria.values());
    }
}
