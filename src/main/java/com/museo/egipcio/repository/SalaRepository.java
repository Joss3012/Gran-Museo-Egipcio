package com.museo.egipcio.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.museo.egipcio.model.Sala;

import jakarta.persistence.LockModeType;

public interface SalaRepository extends JpaRepository<Sala, Long> {

    List<Sala> findByActivoTrueOrderByCapacidadAsc();

    Optional<Sala> findByIdAndActivoTrue(Long id);

    /**
     * Bloqueo pesimista de escritura (SELECT ... FOR UPDATE): mientras se confirma
     * una reserva de esta sala, otra solicitud de la misma sala espera su turno.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Sala s WHERE s.id = :id")
    Optional<Sala> bloquearPorId(@Param("id") Long id);

    List<Sala> findAllByOrderByNombreAsc();

    long countByActivoTrue();

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    boolean existsByNombreIgnoreCase(String nombre);
}
