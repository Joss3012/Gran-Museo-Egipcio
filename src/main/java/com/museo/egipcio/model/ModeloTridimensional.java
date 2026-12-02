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
 * Metadatos de un recurso 3D (GLB o glTF) que se muestra con Model Viewer.
 * El archivo ya existe en el proyecto; aquí solo se administran sus datos.
 */
@Entity
@Table(name = "modelos_tridimensionales")
public class ModeloTridimensional {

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
    @Size(max = 1000, message = "Máximo 1000 caracteres")
    @Column(nullable = false, length = 1000)
    private String descripcion;

    @NotBlank(message = "Selecciona el archivo del modelo")
    @Column(name = "ruta_modelo", nullable = false, length = 255)
    private String rutaModelo;

    @NotBlank(message = "Selecciona la imagen previa")
    @Column(name = "ruta_imagen_previa", nullable = false, length = 255)
    private String rutaImagenPrevia;

    @NotBlank(message = "El texto alternativo es obligatorio")
    @Size(max = 255, message = "Máximo 255 caracteres")
    @Column(name = "texto_alternativo", nullable = false, length = 255)
    private String textoAlternativo;

    @Size(max = 255, message = "Máximo 255 caracteres")
    @Column(length = 255)
    private String autor;

    @Size(max = 255, message = "Máximo 255 caracteres")
    @Column(length = 255)
    private String fuente;

    @Size(max = 150, message = "Máximo 150 caracteres")
    @Column(length = 150)
    private String licencia;

    @ColumnDefault("true")
    @Column(nullable = false)
    private boolean activo = true;

    public ModeloTridimensional() {
        // Requerido por JPA y por los formularios.
    }

    public Long getId() { return id; }
    public String getClave() { return clave; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getRutaModelo() { return rutaModelo; }
    public void setRutaModelo(String rutaModelo) { this.rutaModelo = rutaModelo; }
    public String getRutaImagenPrevia() { return rutaImagenPrevia; }
    public void setRutaImagenPrevia(String ruta) { this.rutaImagenPrevia = ruta; }
    public String getTextoAlternativo() { return textoAlternativo; }
    public void setTextoAlternativo(String textoAlternativo) { this.textoAlternativo = textoAlternativo; }
    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = ImagenGaleria.vacioANulo(autor); }
    public String getFuente() { return fuente; }
    public void setFuente(String fuente) { this.fuente = ImagenGaleria.vacioANulo(fuente); }
    public String getLicencia() { return licencia; }
    public void setLicencia(String licencia) { this.licencia = ImagenGaleria.vacioANulo(licencia); }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
