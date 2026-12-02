package com.museo.egipcio.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Una categoría elegida y su cantidad. El precio NO viaja desde el navegador. */
public class EntradaSeleccionadaDTO {

    @NotNull(message = "Tipo de entrada no válido")
    private Long tipoEntradaId;

    @NotNull(message = "Cantidad no válida")
    @Min(value = 1, message = "Las cantidades deben ser mayores que cero")
    @Max(value = 1000, message = "Cantidad no válida")
    private Integer cantidad;

    public EntradaSeleccionadaDTO() {
    }

    public EntradaSeleccionadaDTO(Long tipoEntradaId, Integer cantidad) {
        this.tipoEntradaId = tipoEntradaId;
        this.cantidad = cantidad;
    }

    public Long getTipoEntradaId() {
        return tipoEntradaId;
    }

    public void setTipoEntradaId(Long tipoEntradaId) {
        this.tipoEntradaId = tipoEntradaId;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }
}
