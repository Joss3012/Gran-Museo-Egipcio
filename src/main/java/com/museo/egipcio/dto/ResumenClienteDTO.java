package com.museo.egipcio.dto;

import java.util.List;

/**
 * Datos del dashboard del cliente. Todos los valores se calculan en PostgreSQL
 * para el cliente autenticado; no se guardan contadores en ninguna tabla.
 */
public record ResumenClienteDTO(
        long totalCompras,
        long totalReservas,
        long totalPendientes,
        long totalAprobadas,
        List<ActividadDTO> actividadReciente,
        List<CompraHistorialDTO> proximasVisitas,
        List<ReservaHistorialDTO> proximasReservas) {
}
