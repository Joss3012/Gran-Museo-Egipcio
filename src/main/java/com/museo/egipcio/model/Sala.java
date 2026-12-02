package com.museo.egipcio.model;

import java.math.BigDecimal;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;

/** Espacio reservable del museo. El empleado la administra desde su panel. */
@Entity
@Table(name = "salas")
public class Sala {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "Máximo 100 caracteres")
    @Column(nullable = false, unique = true, length = 100)
    private String nombre;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 1000, message = "Máximo 1000 caracteres")
    @Column(nullable = false, length = 1000)
    private String descripcion;

    @Min(value = 1, message = "La capacidad debe ser mayor que cero")
    @Column(nullable = false)
    private int capacidad;

    @NotNull(message = "El precio por hora es obligatorio")
    @DecimalMin(value = "0.00", message = "El precio no puede ser negativo")
    @Digits(integer = 8, fraction = 2, message = "Usa como máximo 2 decimales")
    @Column(name = "precio_hora", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioHora;

    @Column(name = "ruta_imagen", length = 255)
    private String rutaImagen;

    @Size(max = 255, message = "Máximo 255 caracteres")
    @Column(name = "texto_alternativo", length = 255)
    private String textoAlternativo;

    @Size(max = 500, message = "Máximo 500 caracteres")
    @Column(length = 500)
    private String equipamiento;

    @NotNull(message = "La hora de apertura es obligatoria")
    @DateTimeFormat(pattern = "HH:mm")
    @Column(name = "hora_apertura", nullable = false)
    private LocalTime horaApertura;

    @NotNull(message = "La hora de cierre es obligatoria")
    @DateTimeFormat(pattern = "HH:mm")
    @Column(name = "hora_cierre", nullable = false)
    private LocalTime horaCierre;

    @Column(nullable = false)
    private boolean activo = true;

    public Sala() {
        // Requerido por JPA y por el formulario del empleado.
    }

    public Sala(String nombre, String descripcion, int capacidad, BigDecimal precioHora,
            String equipamiento, LocalTime horaApertura, LocalTime horaCierre) {
        if (capacidad <= 0) {
            throw new IllegalArgumentException("La capacidad debe ser mayor que cero");
        }
        if (!horaCierre.isAfter(horaApertura)) {
            throw new IllegalArgumentException("La hora de cierre debe ser posterior a la de apertura");
        }
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.capacidad = capacidad;
        this.precioHora = precioHora;
        this.equipamiento = equipamiento;
        this.horaApertura = horaApertura;
        this.horaCierre = horaCierre;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public int getCapacidad() {
        return capacidad;
    }

    public BigDecimal getPrecioHora() {
        return precioHora;
    }

    public String getRutaImagen() {
        return rutaImagen;
    }

    public String getTextoAlternativo() {
        return textoAlternativo;
    }

    public String getEquipamiento() {
        return equipamiento;
    }

    public LocalTime getHoraApertura() {
        return horaApertura;
    }

    public LocalTime getHoraCierre() {
        return horaCierre;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    /** Las reservas guardan su propio precio histórico: cambiarlo no altera solicitudes anteriores. */
    public void setPrecioHora(BigDecimal precioHora) {
        this.precioHora = precioHora;
    }

    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setCapacidad(int capacidad) { this.capacidad = capacidad; }
    public void setRutaImagen(String rutaImagen) { this.rutaImagen = ImagenGaleria.vacioANulo(rutaImagen); }
    public void setTextoAlternativo(String texto) { this.textoAlternativo = ImagenGaleria.vacioANulo(texto); }
    public void setEquipamiento(String equipamiento) { this.equipamiento = ImagenGaleria.vacioANulo(equipamiento); }
    public void setHoraApertura(LocalTime horaApertura) { this.horaApertura = horaApertura; }
    public void setHoraCierre(LocalTime horaCierre) { this.horaCierre = horaCierre; }
}
