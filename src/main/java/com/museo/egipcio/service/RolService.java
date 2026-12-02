package com.museo.egipcio.service;

import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.museo.egipcio.model.Rol;
import com.museo.egipcio.repository.RolRepository;

@Service
public class RolService {

    private static final Map<String, String> ROLES_BASE = Map.of(
            Rol.CLIENTE, "Visitante registrado: compra tickets y reserva salas",
            Rol.EMPLEADO, "Personal del museo: gestiona contenidos e histórico de compras",
            Rol.ADMINISTRADOR, "Gestiona usuarios, bloqueos, aprobaciones y la bitácora");

    private final RolRepository rolRepository;

    public RolService(RolRepository rolRepository) {
        this.rolRepository = rolRepository;
    }

    @Transactional(readOnly = true)
    public Rol obtenerPorNombre(String nombre) {
        return rolRepository.findByNombre(nombre)
                .orElseThrow(() -> new IllegalStateException(
                        "El rol " + nombre + " no existe. Ejecute database/esquema.sql."));
    }

    /** Inserta solo los roles que falten; puede ejecutarse en cada arranque sin duplicar. */
    @Transactional
    public void asegurarRolesBase() {
        ROLES_BASE.forEach((nombre, descripcion) -> {
            if (rolRepository.findByNombre(nombre).isEmpty()) {
                rolRepository.save(new Rol(nombre, descripcion));
            }
        });
    }
}
