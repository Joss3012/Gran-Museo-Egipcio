package com.museo.egipcio.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.museo.egipcio.model.ContenidoHistorico;
import com.museo.egipcio.model.SeccionHistoria;

public interface ContenidoHistoricoRepository extends JpaRepository<ContenidoHistorico, Long> {

    List<ContenidoHistorico> findBySeccionAndActivoTrueOrderByOrdenVisualizacionAsc(SeccionHistoria seccion);

    List<ContenidoHistorico> findAllByOrderBySeccionAscOrdenVisualizacionAsc();

    long countBySeccionAndActivoTrue(SeccionHistoria seccion);
}
