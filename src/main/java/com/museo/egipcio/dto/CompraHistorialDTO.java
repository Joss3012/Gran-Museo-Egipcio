package com.museo.egipcio.dto;

import java.math.BigDecimal;

import com.museo.egipcio.model.EstadoCompra;

/** Fila del histórico de compras del cliente, con fechas ya formateadas en la hora del museo. */
public record CompraHistorialDTO(
        String codigo,
        String fechaCompra,
        String fechaVisita,
        String horaVisita,
        int cantidadEntradas,
        BigDecimal total,
        EstadoCompra estado) {
}
