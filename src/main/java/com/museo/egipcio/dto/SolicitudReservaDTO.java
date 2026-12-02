package com.museo.egipcio.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;

import com.museo.egipcio.model.TipoEvento;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Lo único que el navegador puede enviar al solicitar una reserva.
 * Usuario, estado, precio, total y fechas de revisión los determina el servidor.
 * totalEsperado solo sirve para detectar un cambio de precio: nunca es la autoridad.
 */
public class SolicitudReservaDTO {

    @NotNull(message = "Selecciona una sala")
    private Long salaId;

    @NotNull(message = "Selecciona una fecha válida")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaEvento;

    @NotNull(message = "Selecciona la hora de inicio")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaInicio;

    @NotNull(message = "Selecciona la hora de finalización")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaFin;

    @NotNull(message = "Indica el número de asistentes")
    @Min(value = 1, message = "El número de asistentes debe ser mayor que cero")
    @Max(value = 100000, message = "Número de asistentes no válido")
    private Integer numeroAsistentes;

    @NotNull(message = "Selecciona un tipo de evento válido")
    private TipoEvento tipoEvento;

    @NotBlank(message = "Describe el motivo del evento")
    @Size(max = 500, message = "El motivo no puede superar los 500 caracteres")
    private String motivoEvento;

    @Size(max = 500, message = "Las observaciones no pueden superar los 500 caracteres")
    private String observaciones;

    @NotNull(message = "La solicitud no es válida. Vuelve a intentarlo.")
    private UUID tokenOperacion;

    private BigDecimal totalEsperado;

    public Long getSalaId() {
        return salaId;
    }

    public void setSalaId(Long salaId) {
        this.salaId = salaId;
    }

    public LocalDate getFechaEvento() {
        return fechaEvento;
    }

    public void setFechaEvento(LocalDate fechaEvento) {
        this.fechaEvento = fechaEvento;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(LocalTime horaInicio) {
        this.horaInicio = horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(LocalTime horaFin) {
        this.horaFin = horaFin;
    }

    public Integer getNumeroAsistentes() {
        return numeroAsistentes;
    }

    public void setNumeroAsistentes(Integer numeroAsistentes) {
        this.numeroAsistentes = numeroAsistentes;
    }

    public TipoEvento getTipoEvento() {
        return tipoEvento;
    }

    public void setTipoEvento(TipoEvento tipoEvento) {
        this.tipoEvento = tipoEvento;
    }

    public String getMotivoEvento() {
        return motivoEvento;
    }

    public void setMotivoEvento(String motivoEvento) {
        this.motivoEvento = motivoEvento == null ? null : motivoEvento.strip();
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones == null || observaciones.isBlank() ? null : observaciones.strip();
    }

    public UUID getTokenOperacion() {
        return tokenOperacion;
    }

    public void setTokenOperacion(UUID tokenOperacion) {
        this.tokenOperacion = tokenOperacion;
    }

    public BigDecimal getTotalEsperado() {
        return totalEsperado;
    }

    public void setTotalEsperado(BigDecimal totalEsperado) {
        this.totalEsperado = totalEsperado;
    }
}
