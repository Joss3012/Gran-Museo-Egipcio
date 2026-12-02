package com.museo.egipcio.dto;

import java.time.Instant;

/**
 * Elemento de la actividad reciente (compra o reserva propia). Se construye desde
 * las tablas transaccionales, nunca desde la bitácora administrativa.
 *
 * @param momento solo se usa para ordenar; la vista muestra {@code fecha}
 */
public record ActividadDTO(
        String tipo,
        String codigo,
        String fecha,
        String descripcion,
        String estado,
        String enlace,
        Instant momento) {
}
