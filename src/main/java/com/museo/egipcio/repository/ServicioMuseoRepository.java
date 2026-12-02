package com.museo.egipcio.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.museo.egipcio.model.ServicioMuseo;

public interface ServicioMuseoRepository extends JpaRepository<ServicioMuseo, Long> {

    List<ServicioMuseo> findByActivoTrueOrderByOrdenVisualizacionAscNombreAsc();

    List<ServicioMuseo> findAllByOrderByOrdenVisualizacionAscNombreAsc();

    long countByActivoTrue();
}
