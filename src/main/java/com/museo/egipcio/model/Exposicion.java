package com.museo.egipcio.model;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import org.hibernate.annotations.ColumnDefault;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Exposición temporal o permanente que se muestra en el Home. */
@Entity
@Table(name = "exposiciones")
public class Exposicion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identificador de los datos iniciales (no editable). */
    @Column(unique = true, length = 60, updatable = false)
    private String clave;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 150, message = "Máximo 150 caracteres")
    @Column(nullable = false, length = 150)
    private String nombre;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 1000, message = "Máximo 1000 caracteres")
    @Column(nullable = false, length = 1000)
    private String descripcion;

    @NotNull(message = "Selecciona el tipo")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoExposicion tipo;

    @NotBlank(message = "Selecciona una imagen")
    @Column(name = "ruta_imagen", nullable = false, length = 255)
    private String rutaImagen;

    @NotBlank(message = "El texto alternativo es obligatorio")
    @Size(max = 255, message = "Máximo 255 caracteres")
    @Column(name = "texto_alternativo", nullable = false, length = 255)
    private String textoAlternativo;

    @NotBlank(message = "Indica la disponibilidad (por ejemplo, fechas o \"Colección permanente\")")
    @Size(max = 150, message = "Máximo 150 caracteres")
    @Column(nullable = false, length = 150)
    private String disponibilidad;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Column(name = "fecha_inicio")
    private LocalDate fechaInicio;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Column(name = "fecha_fin")
    private LocalDate fechaFin;

    @ColumnDefault("0")
    @Column(name = "orden_visualizacion", nullable = false)
    private int ordenVisualizacion;

    @ColumnDefault("true")
    @Column(nullable = false)
    private boolean activo = true;

    public Exposicion() {
        // Requerido por JPA y por los formularios.
    }

    public Long getId() { return id; }
    public String getClave() { return clave; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public TipoExposicion getTipo() { return tipo; }
    public void setTipo(TipoExposicion tipo) { this.tipo = tipo; }
    public String getRutaImagen() { return rutaImagen; }
    public void setRutaImagen(String rutaImagen) { this.rutaImagen = rutaImagen; }
    public String getTextoAlternativo() { return textoAlternativo; }
    public void setTextoAlternativo(String textoAlternativo) { this.textoAlternativo = textoAlternativo; }
    public String getDisponibilidad() { return disponibilidad; }
    public void setDisponibilidad(String disponibilidad) { this.disponibilidad = disponibilidad; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDate fechaInicio) { this.fechaInicio = fechaInicio; }
    public LocalDate getFechaFin() { return fechaFin; }
    public void setFechaFin(LocalDate fechaFin) { this.fechaFin = fechaFin; }
    public int getOrdenVisualizacion() { return ordenVisualizacion; }
    public void setOrdenVisualizacion(int ordenVisualizacion) { this.ordenVisualizacion = ordenVisualizacion; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
