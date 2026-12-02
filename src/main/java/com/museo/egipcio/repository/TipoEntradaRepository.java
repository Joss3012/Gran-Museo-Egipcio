package com.museo.egipcio.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.museo.egipcio.model.TipoEntrada;

public interface TipoEntradaRepository extends JpaRepository<TipoEntrada, Long> {

    List<TipoEntrada> findByActivoTrueOrderByPrecioDesc();

    List<TipoEntrada> findAllByOrderByNombreAsc();

    long countByActivoTrue();

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    boolean existsByNombreIgnoreCase(String nombre);
}
