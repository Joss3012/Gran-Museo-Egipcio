package com.museo.egipcio.repository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.museo.egipcio.model.Compra;
import com.museo.egipcio.model.EstadoCompra;

import jakarta.persistence.LockModeType;

/**
 * Los @EntityGraph cargan en la misma consulta los datos que la vista necesita,
 * evitando consultas N+1 y LazyInitializationException (open-in-view=false).
 */
public interface CompraRepository extends JpaRepository<Compra, Long> {

    @EntityGraph(attributePaths = { "usuario", "horario", "detalles", "detalles.tipoEntrada" })
    Optional<Compra> findByCodigo(String codigo);

    @EntityGraph(attributePaths = { "usuario", "horario", "detalles", "detalles.tipoEntrada" })
    Optional<Compra> findByTokenOperacion(UUID tokenOperacion);

    boolean existsByCodigo(String codigo);

    /**
     * Histórico paginado de un cliente, filtrado por estados y por fecha de compra
     * [desde, hasta). El orden y el tamaño de página llegan en el Pageable.
     */
    @Query(value = """
            SELECT c FROM Compra c JOIN FETCH c.horario
            WHERE c.usuario.id = :usuarioId AND c.estado IN :estados
              AND c.fechaCompra >= :desde AND c.fechaCompra < :hasta
            """, countQuery = """
            SELECT COUNT(c) FROM Compra c
            WHERE c.usuario.id = :usuarioId AND c.estado IN :estados
              AND c.fechaCompra >= :desde AND c.fechaCompra < :hasta
            """)
    Page<Compra> buscarHistorial(@Param("usuarioId") Long usuarioId,
            @Param("estados") Collection<EstadoCompra> estados,
            @Param("desde") Instant desde, @Param("hasta") Instant hasta, Pageable pagina);

    /** Conteo agregado por estado de las compras de un cliente: [estado, cantidad]. */
    @Query("SELECT c.estado, COUNT(c) FROM Compra c WHERE c.usuario.id = :usuarioId GROUP BY c.estado")
    List<Object[]> contarPorEstado(@Param("usuarioId") Long usuarioId);

    @EntityGraph(attributePaths = { "horario" })
    List<Compra> findTop5ByUsuarioIdOrderByFechaCompraDesc(Long usuarioId);

    /** Visitas futuras de un cliente en un estado (fecha posterior, o hoy a una hora posterior). */
    @Query("""
            SELECT c FROM Compra c JOIN FETCH c.horario h
            WHERE c.usuario.id = :usuarioId AND c.estado = :estado
              AND (h.fecha > :hoy OR (h.fecha = :hoy AND h.hora > :ahora))
            ORDER BY h.fecha, h.hora
            """)
    List<Compra> proximasVisitas(@Param("usuarioId") Long usuarioId, @Param("estado") EstadoCompra estado,
            @Param("hoy") LocalDate hoy, @Param("ahora") LocalTime ahora, Pageable limite);

    // ---------- Histórico general del empleado (todos los clientes) ----------

    /** Filtro común: estados, fecha de compra [desde, hasta) y texto en código, correo o nombre. */
    String FILTRO_GENERAL = """
            WHERE c.estado IN :estados AND c.fechaCompra >= :desde AND c.fechaCompra < :hasta
              AND (LOWER(c.codigo) LIKE :texto OR LOWER(u.correo) LIKE :texto
                   OR LOWER(CONCAT(u.nombres, ' ', u.apellidos)) LIKE :texto)
            """;

    @Query(value = "SELECT c FROM Compra c JOIN FETCH c.usuario u JOIN FETCH c.horario " + FILTRO_GENERAL,
            countQuery = "SELECT COUNT(c) FROM Compra c JOIN c.usuario u " + FILTRO_GENERAL)
    Page<Compra> buscarHistorialGeneral(@Param("estados") Collection<EstadoCompra> estados,
            @Param("desde") Instant desde, @Param("hasta") Instant hasta, @Param("texto") String texto,
            Pageable pagina);

    /**
     * Indicadores sobre TODAS las compras del filtro (no solo la página actual):
     * [total, pendientes, aprobadas, rechazadas, importe aprobado].
     */
    @Query("""
            SELECT COUNT(c),
                   SUM(CASE WHEN c.estado = :pendiente THEN 1 ELSE 0 END),
                   SUM(CASE WHEN c.estado = :aprobada THEN 1 ELSE 0 END),
                   SUM(CASE WHEN c.estado = :rechazada THEN 1 ELSE 0 END),
                   SUM(CASE WHEN c.estado = :aprobada THEN c.total ELSE 0 END)
            FROM Compra c JOIN c.usuario u
            """ + FILTRO_GENERAL)
    List<Object[]> indicadoresGenerales(@Param("estados") Collection<EstadoCompra> estados,
            @Param("desde") Instant desde, @Param("hasta") Instant hasta, @Param("texto") String texto,
            @Param("pendiente") EstadoCompra pendiente, @Param("aprobada") EstadoCompra aprobada,
            @Param("rechazada") EstadoCompra rechazada);

    @EntityGraph(attributePaths = { "usuario", "horario" })
    List<Compra> findTop5ByOrderByFechaCompraDesc();

    /** Fechas de las compras recientes (para el resumen de los últimos 7 días). */
    @Query("SELECT c.fechaCompra FROM Compra c WHERE c.fechaCompra >= :desde")
    List<Instant> fechasDeCompraDesde(@Param("desde") Instant desde);

    /** Preparado para la revisión del administrador. */
    @EntityGraph(attributePaths = { "usuario", "horario" })
    List<Compra> findByEstadoOrderByFechaCompraAsc(EstadoCompra estado);

    List<Compra> findByHorarioId(Long horarioId);

    long countByEstado(EstadoCompra estado);

    /** Horario de una compra (para bloquearlo antes que la propia compra, igual que al comprar). */
    @Query("SELECT c.horario.id FROM Compra c WHERE c.codigo = :codigo")
    Optional<Long> horarioIdDe(@Param("codigo") String codigo);

    /** Lee la compra bloqueando su fila: dos revisiones simultáneas se atienden de una en una. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Compra c WHERE c.codigo = :codigo")
    Optional<Compra> bloquearPorCodigo(@Param("codigo") String codigo);

    /** Solicitudes pendientes más recientes para el dashboard del administrador. */
    @EntityGraph(attributePaths = { "usuario", "horario" })
    List<Compra> findTop5ByEstadoOrderByFechaCompraDesc(EstadoCompra estado);
}
