package com.museo.egipcio.dto;

/** Respuesta REST de un horario: nunca se serializa la entidad JPA directamente. */
public record HorarioDisponibleDTO(Long id, String hora, int cuposDisponibles, boolean disponible) {
}
