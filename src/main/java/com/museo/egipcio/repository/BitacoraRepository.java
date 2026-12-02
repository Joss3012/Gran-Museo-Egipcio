package com.museo.egipcio.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.museo.egipcio.model.Bitacora;

/**
 * Acceso a la bitácora. La aplicación solo inserta (BitacoraService.registrar) y
 * consulta: ningún controlador expone métodos de edición ni de borrado.
 */
public interface BitacoraRepository extends JpaRepository<Bitacora, Long> {

    List<Bitacora> findTop50ByOrderByFechaHoraDesc();

    /**
     * Filtro de la interfaz: rango [desde, hasta), acciones permitidas (resultan de
     * los filtros de módulo, acción y resultado), rol histórico ('' = todos,
     * 'NO_REGISTRADO' = eventos antiguos sin rol), usuario e IP ('%' = sin filtro).
     */
    String FILTRO = """
            WHERE b.fechaHora >= :desde AND b.fechaHora < :hasta AND b.accion IN :acciones
              AND (:rol = '' OR (:rol = 'NO_REGISTRADO' AND b.rolResponsable IS NULL) OR b.rolResponsable = :rol)
              AND (:usuario = '%' OR LOWER(u.correo) LIKE :usuario
                   OR LOWER(CONCAT(u.nombres, ' ', u.apellidos)) LIKE :usuario)
              AND (:ip = '%' OR b.ipCliente LIKE :ip)
            """;

    @Query(value = "SELECT b FROM Bitacora b LEFT JOIN FETCH b.usuario u " + FILTRO,
            countQuery = "SELECT COUNT(b) FROM Bitacora b LEFT JOIN b.usuario u " + FILTRO)
    Page<Bitacora> buscar(@Param("desde") Instant desde, @Param("hasta") Instant hasta,
            @Param("acciones") Collection<String> acciones, @Param("rol") String rol,
            @Param("usuario") String usuario, @Param("ip") String ip, Pageable pagina);

    /** Lo mismo que buscar, sin paginar, para la exportación (con un límite). */
    @Query("SELECT b FROM Bitacora b LEFT JOIN FETCH b.usuario u " + FILTRO + " ORDER BY b.fechaHora DESC, b.id DESC")
    List<Bitacora> paraExportar(@Param("desde") Instant desde, @Param("hasta") Instant hasta,
            @Param("acciones") Collection<String> acciones, @Param("rol") String rol,
            @Param("usuario") String usuario, @Param("ip") String ip, Pageable limite);

    @Query("SELECT b FROM Bitacora b LEFT JOIN FETCH b.usuario WHERE b.id = :id")
    Optional<Bitacora> buscarConUsuario(@Param("id") Long id);

    // ---------- Indicadores (consultas agregadas) ----------

    long countByFechaHoraGreaterThanEqual(Instant desde);

    long countByAccionInAndFechaHoraGreaterThanEqual(Collection<String> acciones, Instant desde);

    @Query("SELECT COUNT(DISTINCT b.usuario.id) FROM Bitacora b")
    long contarUsuariosConActividad();
}
