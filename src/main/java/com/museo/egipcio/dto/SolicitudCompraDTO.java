package com.museo.egipcio.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/**
 * Lo único que el navegador puede enviar al confirmar una compra.
 * Usuario, estado, precios y total los determina el servidor.
 */
public class SolicitudCompraDTO {

    @NotNull(message = "Selecciona una fecha y un horario")
    private Long horarioId;

    @NotEmpty(message = "Debes seleccionar al menos una entrada")
    @Valid
    private List<EntradaSeleccionadaDTO> entradas = new ArrayList<>();

    @NotNull(message = "La solicitud no es válida. Vuelve a intentarlo.")
    private UUID tokenOperacion;

    /** Total que vio el cliente; solo sirve para detectar un cambio de precio (nunca es la autoridad). */
    private java.math.BigDecimal totalEsperado;

    public java.math.BigDecimal getTotalEsperado() {
        return totalEsperado;
    }

    public void setTotalEsperado(java.math.BigDecimal totalEsperado) {
        this.totalEsperado = totalEsperado;
    }

    public Long getHorarioId() {
        return horarioId;
    }

    public void setHorarioId(Long horarioId) {
        this.horarioId = horarioId;
    }

    public List<EntradaSeleccionadaDTO> getEntradas() {
        return entradas;
    }

    public void setEntradas(List<EntradaSeleccionadaDTO> entradas) {
        this.entradas = entradas;
    }

    public UUID getTokenOperacion() {
        return tokenOperacion;
    }

    public void setTokenOperacion(UUID tokenOperacion) {
        this.tokenOperacion = tokenOperacion;
    }
}
