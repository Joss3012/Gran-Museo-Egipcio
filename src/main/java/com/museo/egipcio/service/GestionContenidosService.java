package com.museo.egipcio.service;

import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.museo.egipcio.model.AccionBitacora;
import com.museo.egipcio.model.CategoriaGaleria;
import com.museo.egipcio.model.ContenidoHistorico;
import com.museo.egipcio.model.Exposicion;
import com.museo.egipcio.model.ImagenGaleria;
import com.museo.egipcio.model.InformacionMuseo;
import com.museo.egipcio.model.ModeloTridimensional;
import com.museo.egipcio.model.SeccionHistoria;
import com.museo.egipcio.model.ServicioMuseo;
import com.museo.egipcio.model.TipoExposicion;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.ContenidoHistoricoRepository;
import com.museo.egipcio.repository.ExposicionRepository;
import com.museo.egipcio.repository.ImagenGaleriaRepository;
import com.museo.egipcio.repository.InformacionMuseoRepository;
import com.museo.egipcio.repository.ModeloTridimensionalRepository;
import com.museo.egipcio.repository.ServicioMuseoRepository;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Gestión de los contenidos públicos (Home, Galería e Historia) por el EMPLEADO.
 *
 * Todas las modificaciones siguen el mismo flujo dentro de una transacción:
 * empleado activo → validaciones → guardar → evento de bitácora. Si algo falla,
 * no se guarda ni el cambio ni el evento. Nada se borra: se desactiva (activo = false).
 */
@Service
public class GestionContenidosService {

    /** Iconos de la sección "Legado" de Historia (tienen su clase CSS legacy-icon--nombre). */
    public static final List<String> ICONOS_LEGADO = List.of("preservacion", "difusion", "educacion");

    /** Secciones de Historia que no pueden quedarse sin ningún contenido activo. */
    private static final Set<SeccionHistoria> SECCIONES_OBLIGATORIAS =
            Set.of(SeccionHistoria.HISTORIA, SeccionHistoria.BARCA, SeccionHistoria.INDICADOR, SeccionHistoria.LEGADO);

    private final ExposicionRepository exposicionRepository;
    private final ImagenGaleriaRepository imagenRepository;
    private final ContenidoHistoricoRepository contenidoRepository;
    private final ModeloTridimensionalRepository modeloRepository;
    private final ServicioMuseoRepository servicioRepository;
    private final InformacionMuseoRepository informacionRepository;
    private final RecursosMultimedia recursos;
    private final EmpleadoService empleadoService;
    private final BitacoraService bitacoraService;

    public GestionContenidosService(ExposicionRepository exposicionRepository,
            ImagenGaleriaRepository imagenRepository, ContenidoHistoricoRepository contenidoRepository,
            ModeloTridimensionalRepository modeloRepository, ServicioMuseoRepository servicioRepository,
            InformacionMuseoRepository informacionRepository, RecursosMultimedia recursos,
            EmpleadoService empleadoService, BitacoraService bitacoraService) {
        this.exposicionRepository = exposicionRepository;
        this.imagenRepository = imagenRepository;
        this.contenidoRepository = contenidoRepository;
        this.modeloRepository = modeloRepository;
        this.servicioRepository = servicioRepository;
        this.informacionRepository = informacionRepository;
        this.recursos = recursos;
        this.empleadoService = empleadoService;
        this.bitacoraService = bitacoraService;
    }

    // =====================================================================
    // Exposiciones
    // =====================================================================

    @Transactional(readOnly = true)
    public List<Exposicion> listarExposiciones(TipoExposicion tipo, Boolean activo) {
        return exposicionRepository.findAllByOrderByTipoAscOrdenVisualizacionAscNombreAsc().stream()
                .filter(e -> tipo == null || e.getTipo() == tipo)
                .filter(e -> activo == null || e.isActivo() == activo)
                .toList();
    }

    @Transactional(readOnly = true)
    public Exposicion exposicion(Long id) {
        return exposicionRepository.findById(id).orElseThrow(NoEncontradoException::new);
    }

    /** Crea (id null) o actualiza una exposición. */
    @Transactional
    public Exposicion guardarExposicion(Long id, Exposicion datos, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        validarImagen(datos.getRutaImagen());
        if (datos.getFechaInicio() != null && datos.getFechaFin() != null
                && datos.getFechaFin().isBefore(datos.getFechaInicio())) {
            throw new ReglaNegocioException("La fecha de fin no puede ser anterior a la fecha de inicio.");
        }

        Exposicion exposicion = id == null ? new Exposicion() : exposicion(id);
        Cambios cambios = new Cambios()
                .texto("nombre", exposicion.getNombre(), datos.getNombre())
                .texto("descripción", exposicion.getDescripcion(), datos.getDescripcion())
                .valor("tipo", exposicion.getTipo(), datos.getTipo())
                .texto("imagen", exposicion.getRutaImagen(), datos.getRutaImagen())
                .valor("fecha de inicio", exposicion.getFechaInicio(), datos.getFechaInicio())
                .valor("fecha de fin", exposicion.getFechaFin(), datos.getFechaFin())
                .valor("orden", exposicion.getOrdenVisualizacion(), datos.getOrdenVisualizacion());
        exposicion.setNombre(datos.getNombre().strip());
        exposicion.setDescripcion(datos.getDescripcion().strip());
        exposicion.setTipo(datos.getTipo());
        exposicion.setRutaImagen(datos.getRutaImagen());
        exposicion.setTextoAlternativo(datos.getTextoAlternativo().strip());
        exposicion.setDisponibilidad(datos.getDisponibilidad().strip());
        exposicion.setFechaInicio(datos.getFechaInicio());
        exposicion.setFechaFin(datos.getFechaFin());
        exposicion.setOrdenVisualizacion(datos.getOrdenVisualizacion());
        exposicionRepository.save(exposicion);

        if (id == null) {
            registrar(empleado, AccionBitacora.EXPOSICION_CREADA, "Exposición ID " + exposicion.getId()
                    + " creada: \"" + exposicion.getNombre() + "\" (" + exposicion.getTipo() + ")", request);
        } else {
            registrar(empleado, AccionBitacora.EXPOSICION_ACTUALIZADA,
                    "Exposición ID " + id + " actualizada: " + cambios.resumen(), request);
        }
        return exposicion;
    }

    @Transactional
    public void cambiarEstadoExposicion(Long id, boolean activo, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        Exposicion exposicion = exposicion(id);
        exposicion.setActivo(activo);
        registrar(empleado, activo ? AccionBitacora.EXPOSICION_ACTIVADA : AccionBitacora.EXPOSICION_DESACTIVADA,
                "Exposición ID " + id + (activo ? " activada" : " desactivada") + ": \"" + exposicion.getNombre() + "\"",
                request);
    }

    // =====================================================================
    // Galería
    // =====================================================================

    @Transactional(readOnly = true)
    public List<ImagenGaleria> listarImagenes(CategoriaGaleria categoria, Boolean activo) {
        return imagenRepository.findAllByOrderByOrdenVisualizacionAscTituloAsc().stream()
                .filter(i -> categoria == null || i.getCategoria() == categoria)
                .filter(i -> activo == null || i.isActivo() == activo)
                .toList();
    }

    @Transactional(readOnly = true)
    public ImagenGaleria imagen(Long id) {
        return imagenRepository.findById(id).orElseThrow(NoEncontradoException::new);
    }

    @Transactional
    public ImagenGaleria guardarImagen(Long id, ImagenGaleria datos, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        validarImagen(datos.getRutaImagen());

        ImagenGaleria imagen = id == null ? new ImagenGaleria() : imagen(id);
        Cambios cambios = new Cambios()
                .texto("título", imagen.getTitulo(), datos.getTitulo())
                .texto("descripción", imagen.getDescripcion(), datos.getDescripcion())
                .valor("categoría", imagen.getCategoria(), datos.getCategoria())
                .texto("imagen", imagen.getRutaImagen(), datos.getRutaImagen())
                .texto("créditos", imagen.getAutor() + imagen.getFuente() + imagen.getLicencia(),
                        datos.getAutor() + datos.getFuente() + datos.getLicencia())
                .valor("orden", imagen.getOrdenVisualizacion(), datos.getOrdenVisualizacion());
        imagen.setTitulo(datos.getTitulo().strip());
        imagen.setDescripcion(datos.getDescripcion().strip());
        imagen.setRutaImagen(datos.getRutaImagen());
        imagen.setTextoAlternativo(datos.getTextoAlternativo().strip());
        imagen.setCategoria(datos.getCategoria());
        imagen.setAutor(datos.getAutor());
        imagen.setFuente(datos.getFuente());
        imagen.setLicencia(datos.getLicencia());
        imagen.setOrdenVisualizacion(datos.getOrdenVisualizacion());
        imagenRepository.save(imagen);

        if (id == null) {
            registrar(empleado, AccionBitacora.IMAGEN_GALERIA_CREADA, "Imagen ID " + imagen.getId()
                    + " creada: \"" + imagen.getTitulo() + "\" (" + imagen.getCategoria() + ")", request);
        } else {
            registrar(empleado, AccionBitacora.IMAGEN_GALERIA_ACTUALIZADA,
                    "Imagen ID " + id + " actualizada: " + cambios.resumen(), request);
        }
        return imagen;
    }

    @Transactional
    public void cambiarEstadoImagen(Long id, boolean activo, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        ImagenGaleria imagen = imagen(id);
        imagen.setActivo(activo);
        registrar(empleado, activo ? AccionBitacora.IMAGEN_GALERIA_ACTIVADA : AccionBitacora.IMAGEN_GALERIA_DESACTIVADA,
                "Imagen ID " + id + (activo ? " activada" : " desactivada") + ": \"" + imagen.getTitulo() + "\"", request);
    }

    // =====================================================================
    // Historia
    // =====================================================================

    @Transactional(readOnly = true)
    public List<ContenidoHistorico> listarContenidos() {
        return contenidoRepository.findAllByOrderBySeccionAscOrdenVisualizacionAsc();
    }

    @Transactional(readOnly = true)
    public ContenidoHistorico contenido(Long id) {
        return contenidoRepository.findById(id).orElseThrow(NoEncontradoException::new);
    }

    @Transactional
    public ContenidoHistorico guardarContenido(Long id, ContenidoHistorico datos, String correo,
            HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        if (datos.getRutaImagen() != null) {
            validarImagen(datos.getRutaImagen());
            if (datos.getTextoAlternativo() == null) {
                throw new ReglaNegocioException("Si eliges una imagen, escribe también su texto alternativo.");
            }
        }
        if (datos.getSeccion() == SeccionHistoria.IMAGEN_BARCA && datos.getRutaImagen() == null) {
            throw new ReglaNegocioException("La imagen de la barca necesita una imagen.");
        }
        if (datos.getSeccion() == SeccionHistoria.LEGADO && !ICONOS_LEGADO.contains(datos.getIcono())) {
            throw new ReglaNegocioException("Selecciona un icono válido para el legado.");
        }

        ContenidoHistorico contenido = id == null ? new ContenidoHistorico() : contenido(id);
        if (id != null && contenido.getSeccion() != datos.getSeccion()) {
            throw new ReglaNegocioException("La sección de un contenido existente no se puede cambiar.");
        }
        Cambios cambios = new Cambios()
                .texto("título", contenido.getTitulo(), datos.getTitulo())
                .texto("subtítulo", contenido.getSubtitulo(), datos.getSubtitulo())
                .texto("descripción", contenido.getDescripcion(), datos.getDescripcion())
                .texto("imagen", contenido.getRutaImagen(), datos.getRutaImagen())
                .texto("fuente", contenido.getFuente(), datos.getFuente())
                .valor("orden", contenido.getOrdenVisualizacion(), datos.getOrdenVisualizacion());
        contenido.setSeccion(datos.getSeccion());
        contenido.setTitulo(datos.getTitulo().strip());
        contenido.setSubtitulo(datos.getSubtitulo());
        contenido.setDescripcion(datos.getDescripcion().strip());
        contenido.setRutaImagen(datos.getRutaImagen());
        contenido.setTextoAlternativo(datos.getTextoAlternativo());
        contenido.setFuente(datos.getFuente());
        contenido.setIcono(datos.getSeccion() == SeccionHistoria.LEGADO ? datos.getIcono() : null);
        contenido.setOrdenVisualizacion(datos.getOrdenVisualizacion());
        contenidoRepository.save(contenido);

        if (id == null) {
            registrar(empleado, AccionBitacora.CONTENIDO_HISTORICO_CREADO, "Contenido histórico ID "
                    + contenido.getId() + " creado en " + contenido.getSeccion() + ": \"" + contenido.getTitulo() + "\"",
                    request);
        } else {
            registrar(empleado, AccionBitacora.CONTENIDO_HISTORICO_ACTUALIZADO,
                    "Contenido histórico ID " + id + " actualizado: " + cambios.resumen(), request);
        }
        return contenido;
    }

    @Transactional
    public void cambiarEstadoContenido(Long id, boolean activo, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        ContenidoHistorico contenido = contenido(id);
        // Una sección obligatoria de Historia no puede quedarse vacía.
        if (!activo && contenido.isActivo() && SECCIONES_OBLIGATORIAS.contains(contenido.getSeccion())
                && contenidoRepository.countBySeccionAndActivoTrue(contenido.getSeccion()) <= 1) {
            throw new ReglaNegocioException("No se puede desactivar: es el único contenido activo de la sección \""
                    + contenido.getSeccion().getEtiqueta() + "\".");
        }
        contenido.setActivo(activo);
        registrar(empleado, activo ? AccionBitacora.CONTENIDO_HISTORICO_ACTIVADO
                : AccionBitacora.CONTENIDO_HISTORICO_DESACTIVADO,
                "Contenido histórico ID " + id + (activo ? " activado" : " desactivado") + ": \""
                        + contenido.getTitulo() + "\"", request);
    }

    // =====================================================================
    // Modelo 3D (solo se editan sus datos; el archivo ya existe en el proyecto)
    // =====================================================================

    @Transactional(readOnly = true)
    public List<ModeloTridimensional> listarModelos() {
        return modeloRepository.findAllByOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public ModeloTridimensional modelo(Long id) {
        return modeloRepository.findById(id).orElseThrow(NoEncontradoException::new);
    }

    @Transactional
    public void guardarModelo(Long id, ModeloTridimensional datos, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        if (!recursos.esModeloPermitido(datos.getRutaModelo())) {
            throw new ReglaNegocioException("Selecciona un archivo GLB o glTF de la lista.");
        }
        validarImagen(datos.getRutaImagenPrevia());

        ModeloTridimensional modelo = modelo(id);
        Cambios cambios = new Cambios()
                .texto("nombre", modelo.getNombre(), datos.getNombre())
                .texto("descripción", modelo.getDescripcion(), datos.getDescripcion())
                .texto("archivo", modelo.getRutaModelo(), datos.getRutaModelo())
                .texto("imagen previa", modelo.getRutaImagenPrevia(), datos.getRutaImagenPrevia())
                .texto("créditos", modelo.getAutor() + modelo.getFuente() + modelo.getLicencia(),
                        datos.getAutor() + datos.getFuente() + datos.getLicencia());
        modelo.setNombre(datos.getNombre().strip());
        modelo.setDescripcion(datos.getDescripcion().strip());
        modelo.setRutaModelo(datos.getRutaModelo());
        modelo.setRutaImagenPrevia(datos.getRutaImagenPrevia());
        modelo.setTextoAlternativo(datos.getTextoAlternativo().strip());
        modelo.setAutor(datos.getAutor());
        modelo.setFuente(datos.getFuente());
        modelo.setLicencia(datos.getLicencia());
        registrar(empleado, AccionBitacora.MODELO_3D_ACTUALIZADO,
                "Modelo 3D ID " + id + " actualizado: " + cambios.resumen(), request);
    }

    @Transactional
    public void cambiarEstadoModelo(Long id, boolean activo, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        ModeloTridimensional modelo = modelo(id);
        modelo.setActivo(activo);
        registrar(empleado, activo ? AccionBitacora.MODELO_3D_ACTIVADO : AccionBitacora.MODELO_3D_DESACTIVADO,
                "Modelo 3D ID " + id + (activo ? " activado" : " desactivado (Historia muestra la imagen alternativa)"),
                request);
    }

    // =====================================================================
    // Servicios del museo
    // =====================================================================

    @Transactional(readOnly = true)
    public List<ServicioMuseo> listarServicios() {
        return servicioRepository.findAllByOrderByOrdenVisualizacionAscNombreAsc();
    }

    @Transactional(readOnly = true)
    public ServicioMuseo servicio(Long id) {
        return servicioRepository.findById(id).orElseThrow(NoEncontradoException::new);
    }

    @Transactional
    public ServicioMuseo guardarServicio(Long id, ServicioMuseo datos, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        // El icono se elige de una lista fija: nunca se guarda HTML.
        if (!ServicioMuseo.ICONOS.contains(datos.getIcono())) {
            throw new ReglaNegocioException("Selecciona un icono de la lista.");
        }
        ServicioMuseo servicio = id == null ? new ServicioMuseo() : servicio(id);
        Cambios cambios = new Cambios()
                .texto("nombre", servicio.getNombre(), datos.getNombre())
                .texto("descripción", servicio.getDescripcion(), datos.getDescripcion())
                .valor("icono", servicio.getIcono(), datos.getIcono())
                .valor("orden", servicio.getOrdenVisualizacion(), datos.getOrdenVisualizacion());
        servicio.setNombre(datos.getNombre().strip());
        servicio.setDescripcion(datos.getDescripcion().strip());
        servicio.setIcono(datos.getIcono());
        servicio.setOrdenVisualizacion(datos.getOrdenVisualizacion());
        servicioRepository.save(servicio);

        if (id == null) {
            registrar(empleado, AccionBitacora.SERVICIO_CREADO,
                    "Servicio ID " + servicio.getId() + " creado: \"" + servicio.getNombre() + "\"", request);
        } else {
            registrar(empleado, AccionBitacora.SERVICIO_ACTUALIZADO,
                    "Servicio ID " + id + " actualizado: " + cambios.resumen(), request);
        }
        return servicio;
    }

    @Transactional
    public void cambiarEstadoServicio(Long id, boolean activo, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        ServicioMuseo servicio = servicio(id);
        servicio.setActivo(activo);
        registrar(empleado, activo ? AccionBitacora.SERVICIO_ACTIVADO : AccionBitacora.SERVICIO_DESACTIVADO,
                "Servicio ID " + id + (activo ? " activado" : " desactivado") + ": \"" + servicio.getNombre() + "\"",
                request);
    }

    // =====================================================================
    // Información general del museo (solo edición de textos)
    // =====================================================================

    @Transactional(readOnly = true)
    public List<InformacionMuseo> listarInformacion() {
        return informacionRepository.findAllByOrderByOrdenVisualizacionAsc();
    }

    @Transactional(readOnly = true)
    public InformacionMuseo informacion(Long id) {
        return informacionRepository.findById(id).orElseThrow(NoEncontradoException::new);
    }

    @Transactional
    public void guardarInformacion(Long id, InformacionMuseo datos, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        InformacionMuseo info = informacion(id);
        Cambios cambios = new Cambios()
                .valor("etiqueta", info.getEtiqueta(), datos.getEtiqueta())
                .valor("título", info.getTitulo(), datos.getTitulo())
                .valor("descripción", info.getDescripcion(), datos.getDescripcion())
                .valor("nota", info.getNota(), datos.getNota());
        info.setEtiqueta(datos.getEtiqueta().strip());
        info.setTitulo(datos.getTitulo().strip());
        info.setDescripcion(datos.getDescripcion().strip());
        info.setNota(datos.getNota());
        registrar(empleado, AccionBitacora.INFORMACION_MUSEO_ACTUALIZADA,
                "Información \"" + info.getClave() + "\" (ID " + id + ") actualizada: " + cambios.resumen(), request);
    }

    @Transactional
    public void cambiarEstadoInformacion(Long id, boolean activo, String correo, HttpServletRequest request) {
        Usuario empleado = empleadoService.empleadoActivo(correo);
        InformacionMuseo info = informacion(id);
        info.setActivo(activo);
        registrar(empleado, activo ? AccionBitacora.INFORMACION_MUSEO_ACTIVADA
                : AccionBitacora.INFORMACION_MUSEO_DESACTIVADA,
                "Información \"" + info.getClave() + "\" (ID " + id + ")" + (activo ? " activada" : " desactivada"),
                request);
    }

    // =====================================================================

    private void validarImagen(String ruta) {
        if (!recursos.esImagenPermitida(ruta)) {
            throw new ReglaNegocioException("Selecciona una imagen de la lista de recursos disponibles.");
        }
    }

    private void registrar(Usuario empleado, AccionBitacora accion, String detalle, HttpServletRequest request) {
        bitacoraService.registrar(empleado, accion, detalle, request);
    }

    /** El registro pedido no existe (el controlador responde 404). */
    public static class NoEncontradoException extends RuntimeException {
        public NoEncontradoException() {
            super("Registro no encontrado");
        }
    }
}
