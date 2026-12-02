package com.museo.egipcio.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.museo.egipcio.model.ImagenGaleria;

public interface ImagenGaleriaRepository extends JpaRepository<ImagenGaleria, Long> {

    List<ImagenGaleria> findByActivoTrueOrderByOrdenVisualizacionAscTituloAsc();

    List<ImagenGaleria> findAllByOrderByOrdenVisualizacionAscTituloAsc();

    long countByActivoTrue();
}
