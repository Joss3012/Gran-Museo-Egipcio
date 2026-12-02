package com.museo.egipcio.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.museo.egipcio.model.InformacionMuseo;

public interface InformacionMuseoRepository extends JpaRepository<InformacionMuseo, Long> {

    List<InformacionMuseo> findByActivoTrueOrderByOrdenVisualizacionAsc();

    List<InformacionMuseo> findAllByOrderByOrdenVisualizacionAsc();
}
