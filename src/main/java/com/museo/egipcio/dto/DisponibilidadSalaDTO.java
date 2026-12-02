package com.museo.egipcio.dto;

import java.util.List;

/**
 * Respuesta pública de disponibilidad: solo bloques y estados, sin datos de
 * otros clientes (ni nombres, correos, motivos ni códigos de reserva).
 */
public record DisponibilidadSalaDTO(Long salaId, String fecha, String horaApertura, String horaCierre,
        List<Bloque> bloques) {

    /** estado: DISPONIBLE, OCUPADO o PASADO. */
    public record Bloque(String inicio, String fin, boolean disponible, String estado) {
    }
}
