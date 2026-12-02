package com.museo.egipcio.model;

import org.hibernate.annotations.ColumnDefault;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Tarjeta de "Información para visitantes" del Home (horario, ubicación...).
 * Solo se editan textos: nunca configuraciones internas ni credenciales.
 */
@Entity
@Table(name = "informacion_museo")
public class InformacionMuseo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60, updatable = false)
    private String clave;

    @Column(nullable = false, length = 10, updatable = false)
    private String icono;

    @NotBlank(message = "La etiqueta es obligatoria")
    @Size(max = 100, message = "Máximo 100 caracteres")
    @Column(nullable = false, length = 100)
    private String etiqueta;

    @NotBlank(message = "El título es obligatorio")
    @Size(max = 150, message = "Máximo 150 caracteres")
    @Column(nullable = false, length = 150)
    private String titulo;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 255, message = "Máximo 255 caracteres")
    @Column(nullable = false, length = 255)
    private String descripcion;

    @Size(max = 150, message = "Máximo 150 caracteres")
    @Column(length = 150)
    private String nota;

    @ColumnDefault("0")
    @Column(name = "orden_visualizacion", nullable = false)
    private int ordenVisualizacion;

    @ColumnDefault("true")
    @Column(nullable = false)
    private boolean activo = true;

    public InformacionMuseo() {
        // Requerido por JPA y por los formularios.
    }

    public Long getId() { return id; }
    public String getClave() { return clave; }
    public String getIcono() { return icono; }
    public String getEtiqueta() { return etiqueta; }
    public void setEtiqueta(String etiqueta) { this.etiqueta = etiqueta; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getNota() { return nota; }
    public void setNota(String nota) { this.nota = ImagenGaleria.vacioANulo(nota); }
    public int getOrdenVisualizacion() { return ordenVisualizacion; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
