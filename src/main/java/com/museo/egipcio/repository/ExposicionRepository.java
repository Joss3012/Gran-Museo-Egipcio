package com.museo.egipcio.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.museo.egipcio.model.Exposicion;
import com.museo.egipcio.model.TipoExposicion;

public interface ExposicionRepository extends JpaRepository<Exposicion, Long> {

    /**
     * Exposiciones publicadas en el Home: activas y, si tienen fechas, vigentes hoy
     * (fecha de inicio ya alcanzada y fecha de fin todavía no superada).
     */
    @Query("""
            SELECT e FROM Exposicion e
            WHERE e.tipo = :tipo AND e.activo = true
              AND (e.fechaInicio IS NULL OR e.fechaInicio <= :hoy)
              AND (e.fechaFin IS NULL OR e.fechaFin >= :hoy)
            ORDER BY e.ordenVisualizacion, e.nombre
            """)
    List<Exposicion> publicadas(@Param("tipo") TipoExposicion tipo, @Param("hoy") LocalDate hoy);

    List<Exposicion> findAllByOrderByTipoAscOrdenVisualizacionAscNombreAsc();

    long countByActivoTrue();
}
