package com.museo.egipcio.model;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Turno de ingreso en una fecha y hora concretas (hora local del museo). */
@Entity
@Table(name = "horarios_visita",
        uniqueConstraints = @UniqueConstraint(name = "uq_horarios_visita_fecha_hora", columnNames = { "fecha", "hora" }))
public class HorarioVisita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false)
    private LocalTime hora;

    @Column(nullable = false)
    private int capacidad;

    @Column(nullable = false)
    private boolean activo = true;

    protected HorarioVisita() {
        // Requerido por JPA.
    }

    public HorarioVisita(LocalDate fecha, LocalTime hora, int capacidad) {
        if (capacidad <= 0) {
            throw new IllegalArgumentException("La capacidad debe ser mayor que cero");
        }
        this.fecha = fecha;
        this.hora = hora;
        this.capacidad = capacidad;
    }

    public Long getId() {
        return id;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public LocalTime getHora() {
        return hora;
    }

    public int getCapacidad() {
        return capacidad;
    }

    public boolean isActivo() {
        return activo;
    }

    /** Solo se cambia la capacidad: la fecha y la hora de un horario nunca se editan. */
    public void setCapacidad(int capacidad) {
        this.capacidad = capacidad;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}
