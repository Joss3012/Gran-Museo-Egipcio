package com.museo.egipcio.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.museo.egipcio.model.HorarioVisita;

import jakarta.persistence.LockModeType;

public interface HorarioVisitaRepository extends JpaRepository<HorarioVisita, Long> {

    List<HorarioVisita> findByFechaAndActivoTrueOrderByHora(LocalDate fecha);

    List<HorarioVisita> findByFechaBetweenAndActivoTrueOrderByFechaAscHoraAsc(LocalDate desde, LocalDate hasta);

    boolean existsByFechaAndHora(LocalDate fecha, LocalTime hora);

    /**
     * Bloqueo pesimista de escritura (SELECT ... FOR UPDATE): mientras una compra
     * se confirma, otra compra del mismo horario espera su turno. Evita sobreventas.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT h FROM HorarioVisita h WHERE h.id = :id")
    Optional<HorarioVisita> bloquearPorId(@Param("id") Long id);

    /** Listado del empleado: rango de fechas y estados (true/false) con paginación. */
    @Query("""
            SELECT h FROM HorarioVisita h
            WHERE h.fecha >= :desde AND h.fecha <= :hasta AND h.activo IN :estados
            ORDER BY h.fecha, h.hora
            """)
    Page<HorarioVisita> buscar(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta,
            @Param("estados") Collection<Boolean> estados, Pageable pagina);

    long countByFechaGreaterThanEqualAndActivoTrue(LocalDate desde);
}
