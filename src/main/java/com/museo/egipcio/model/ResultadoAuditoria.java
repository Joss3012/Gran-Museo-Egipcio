package com.museo.egipcio.model;

/**
 * Resultado de la ACCIÓN registrada (no el estado de una solicitud): rechazar una
 * compra correctamente es una operación EXITOSA aunque la compra quede RECHAZADA.
 */
public enum ResultadoAuditoria {
    EXITOSO("Exitoso"),
    FALLIDO("Fallido"),
    DENEGADO("Denegado");

    private final String etiqueta;

    ResultadoAuditoria(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
