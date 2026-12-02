package com.museo.egipcio.dto;

import java.math.BigDecimal;

import com.museo.egipcio.model.EstadoReserva;

/** Fila del histórico de reservas del cliente; el total es el histórico guardado, nunca recalculado. */
public record ReservaHistorialDTO(
        String codigo,
        String sala,
        String fechaSolicitud,
        String fechaEvento,
        String horaInicio,
        String horaFin,
        int numeroAsistentes,
        BigDecimal total,
        EstadoReserva estado) {
}
