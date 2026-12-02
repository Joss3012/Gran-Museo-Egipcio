package com.museo.egipcio.model;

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

/** Imagen de la galería pública. Autor, fuente y licencia son opcionales y nunca se inventan. */
@Entity
@Table(name = "imagenes_galeria")
public class ImagenGaleria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, length = 60, updatable = false)
    private String clave;

    @NotBlank(message = "El título es obligatorio")
    @Size(max = 150, message = "Máximo 150 caracteres")
    @Column(nullable = false, length = 150)
    private String titulo;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 1000, message = "Máximo 1000 caracteres")
    @Column(nullable = false, length = 1000)
    private String descripcion;

    @NotBlank(message = "Selecciona una imagen")
    @Column(name = "ruta_imagen", nullable = false, length = 255)
    private String rutaImagen;

    @NotBlank(message = "El texto alternativo es obligatorio")
    @Size(max = 255, message = "Máximo 255 caracteres")
    @Column(name = "texto_alternativo", nullable = false, length = 255)
    private String textoAlternativo;

    @NotNull(message = "Selecciona una categoría")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CategoriaGaleria categoria;

    @Size(max = 150, message = "Máximo 150 caracteres")
    @Column(length = 150)
    private String autor;

    @Size(max = 255, message = "Máximo 255 caracteres")
    @Column(length = 255)
    private String fuente;

    @Size(max = 150, message = "Máximo 150 caracteres")
    @Column(length = 150)
    private String licencia;

    @ColumnDefault("0")
    @Column(name = "orden_visualizacion", nullable = false)
    private int ordenVisualizacion;

    @ColumnDefault("true")
    @Column(nullable = false)
    private boolean activo = true;

    public ImagenGaleria() {
        // Requerido por JPA y por los formularios.
    }

    public Long getId() { return id; }
    public String getClave() { return clave; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getRutaImagen() { return rutaImagen; }
    public void setRutaImagen(String rutaImagen) { this.rutaImagen = rutaImagen; }
    public String getTextoAlternativo() { return textoAlternativo; }
    public void setTextoAlternativo(String textoAlternativo) { this.textoAlternativo = textoAlternativo; }
    public CategoriaGaleria getCategoria() { return categoria; }
    public void setCategoria(CategoriaGaleria categoria) { this.categoria = categoria; }
    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = vacioANulo(autor); }
    public String getFuente() { return fuente; }
    public void setFuente(String fuente) { this.fuente = vacioANulo(fuente); }
    public String getLicencia() { return licencia; }
    public void setLicencia(String licencia) { this.licencia = vacioANulo(licencia); }
    public int getOrdenVisualizacion() { return ordenVisualizacion; }
    public void setOrdenVisualizacion(int ordenVisualizacion) { this.ordenVisualizacion = ordenVisualizacion; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    /** Un campo opcional vacío se guarda como null (así la vista no muestra créditos vacíos). */
    static String vacioANulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
