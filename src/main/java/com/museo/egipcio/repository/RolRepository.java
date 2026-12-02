package com.museo.egipcio.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.museo.egipcio.model.Rol;

import jakarta.persistence.LockModeType;

public interface RolRepository extends JpaRepository<Rol, Long> {

    Optional<Rol> findByNombre(String nombre);

    List<Rol> findAllByOrderByIdAsc();

    /**
     * Bloquea la fila del rol (SELECT ... FOR UPDATE). Se usa con ADMINISTRADOR
     * para que dos operaciones que quitan administradores se atiendan de una en una
     * y nunca dejen el sistema sin ningún administrador activo.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Rol r WHERE r.nombre = :nombre")
    Optional<Rol> bloquearPorNombre(@Param("nombre") String nombre);
}
