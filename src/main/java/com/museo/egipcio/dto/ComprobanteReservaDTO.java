package com.museo.egipcio.dto;

import java.math.BigDecimal;

import com.museo.egipcio.model.EstadoReserva;

/** Datos ya preparados para el comprobante de reserva (la vista no toca entidades JPA). */
public record ComprobanteReservaDTO(
        String codigo,
        String nombreCliente,
        String sala,
        String fechaEvento,
        String horaInicio,
        String horaFin,
        long horas,
        int numeroAsistentes,
        String tipoEvento,
        String motivoEvento,
        String observaciones,
        BigDecimal precioHora,
        BigDecimal total,
        String fechaSolicitud,
        EstadoReserva estado,
        String observacionRevision,
        String revisadoPor,
        String fechaRevision,
        int capacidadSala) {
}
