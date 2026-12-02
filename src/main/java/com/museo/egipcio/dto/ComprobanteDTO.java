package com.museo.egipcio.dto;

import java.math.BigDecimal;
import java.util.List;

import com.museo.egipcio.model.EstadoCompra;

/**
 * Datos ya preparados para el comprobante (la vista no toca entidades JPA).
 * observacionRevision es el mensaje de revisión destinado al cliente (puede ser null).
 * revisadoPor y fechaRevision solo se muestran en el panel del administrador.
 */
public record ComprobanteDTO(
        String codigo,
        String nombreCliente,
        String fechaCompra,
        String fechaVisita,
        String horaVisita,
        EstadoCompra estado,
        List<Linea> lineas,
        int cantidadTotal,
        BigDecimal total,
        String observacionRevision,
        String revisadoPor,
        String fechaRevision) {

    public record Linea(String tipoEntrada, int cantidad, BigDecimal precioUnitario, BigDecimal subtotal) {
    }
}
