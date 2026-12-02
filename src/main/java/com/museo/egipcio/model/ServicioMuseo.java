package com.museo.egipcio.model;

import java.util.List;

import org.hibernate.annotations.ColumnDefault;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Servicio del museo que se muestra en el Home. */
@Entity
@Table(name = "servicios_museo")
public class ServicioMuseo {

    /** Iconos permitidos (cada uno tiene su clase CSS service-icon--nombre). */
    public static final List<String> ICONOS = List.of("shopping-bag", "sign-language", "accessibility", "compass");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, length = 60, updatable = false)
    private String clave;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 150, message = "Máximo 150 caracteres")
    @Column(nullable = false, length = 150)
    private String nombre;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 500, message = "Máximo 500 caracteres")
    @Column(nullable = false, length = 500)
    private String descripcion;

    @NotBlank(message = "Selecciona un icono")
    @Column(nullable = false, length = 30)
    private String icono;

    @ColumnDefault("0")
    @Column(name = "orden_visualizacion", nullable = false)
    private int ordenVisualizacion;

    @ColumnDefault("true")
    @Column(nullable = false)
    private boolean activo = true;

    public ServicioMuseo() {
        // Requerido por JPA y por los formularios.
    }

    public Long getId() { return id; }
    public String getClave() { return clave; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getIcono() { return icono; }
    public void setIcono(String icono) { this.icono = icono; }
    public int getOrdenVisualizacion() { return ordenVisualizacion; }
    public void setOrdenVisualizacion(int ordenVisualizacion) { this.ordenVisualizacion = ordenVisualizacion; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
