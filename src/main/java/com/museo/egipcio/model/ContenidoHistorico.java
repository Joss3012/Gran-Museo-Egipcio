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

/**
 * Bloque de la página Historia (texto, indicador, contenido de la barca, legado
 * o imagen). Subtítulo, imagen, fuente e icono son opcionales.
 */
@Entity
@Table(name = "contenidos_historicos")
public class ContenidoHistorico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, length = 60, updatable = false)
    private String clave;

    @NotNull(message = "Selecciona la sección")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SeccionHistoria seccion;

    @NotBlank(message = "El título es obligatorio")
    @Size(max = 150, message = "Máximo 150 caracteres")
    @Column(nullable = false, length = 150)
    private String titulo;

    @Size(max = 150, message = "Máximo 150 caracteres")
    @Column(length = 150)
    private String subtitulo;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 2000, message = "Máximo 2000 caracteres")
    @Column(nullable = false, length = 2000)
    private String descripcion;

    @Column(name = "ruta_imagen", length = 255)
    private String rutaImagen;

    @Size(max = 255, message = "Máximo 255 caracteres")
    @Column(name = "texto_alternativo", length = 255)
    private String textoAlternativo;

    @Size(max = 255, message = "Máximo 255 caracteres")
    @Column(length = 255)
    private String fuente;

    @Column(length = 30)
    private String icono;

    @ColumnDefault("0")
    @Column(name = "orden_visualizacion", nullable = false)
    private int ordenVisualizacion;

    @ColumnDefault("true")
    @Column(nullable = false)
    private boolean activo = true;

    public ContenidoHistorico() {
        // Requerido por JPA y por los formularios.
    }

    public Long getId() { return id; }
    public String getClave() { return clave; }
    public SeccionHistoria getSeccion() { return seccion; }
    public void setSeccion(SeccionHistoria seccion) { this.seccion = seccion; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getSubtitulo() { return subtitulo; }
    public void setSubtitulo(String subtitulo) { this.subtitulo = ImagenGaleria.vacioANulo(subtitulo); }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getRutaImagen() { return rutaImagen; }
    public void setRutaImagen(String rutaImagen) { this.rutaImagen = ImagenGaleria.vacioANulo(rutaImagen); }
    public String getTextoAlternativo() { return textoAlternativo; }
    public void setTextoAlternativo(String texto) { this.textoAlternativo = ImagenGaleria.vacioANulo(texto); }
    public String getFuente() { return fuente; }
    public void setFuente(String fuente) { this.fuente = ImagenGaleria.vacioANulo(fuente); }
    public String getIcono() { return icono; }
    public void setIcono(String icono) { this.icono = ImagenGaleria.vacioANulo(icono); }
    public int getOrdenVisualizacion() { return ordenVisualizacion; }
    public void setOrdenVisualizacion(int ordenVisualizacion) { this.ordenVisualizacion = ordenVisualizacion; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
