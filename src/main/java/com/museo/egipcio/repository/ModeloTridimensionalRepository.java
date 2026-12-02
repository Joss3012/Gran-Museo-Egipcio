package com.museo.egipcio.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.museo.egipcio.model.ModeloTridimensional;

public interface ModeloTridimensionalRepository extends JpaRepository<ModeloTridimensional, Long> {

    /** El modelo que se muestra en Historia: el primero activo. */
    Optional<ModeloTridimensional> findFirstByActivoTrueOrderByIdAsc();

    List<ModeloTridimensional> findAllByOrderByIdAsc();
}
