package com.museo.egipcio.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.museo.egipcio.model.Sala;
import com.museo.egipcio.repository.SalaRepository;

/** Catálogo de salas activas (datos siempre desde PostgreSQL). */
@Service
public class SalaService {

    private final SalaRepository salaRepository;

    public SalaService(SalaRepository salaRepository) {
        this.salaRepository = salaRepository;
    }

    @Transactional(readOnly = true)
    public List<Sala> salasActivas() {
        return salaRepository.findByActivoTrueOrderByCapacidadAsc();
    }
}
