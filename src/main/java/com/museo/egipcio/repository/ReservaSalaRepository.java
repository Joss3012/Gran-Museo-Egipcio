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

import com.museo.egipcio.model.EstadoReserva;
import com.museo.egipcio.model.ReservaSala;

import jakarta.persistence.LockModeType;

public interface ReservaSalaRepository extends JpaRepository<ReservaSala, Long> {

    @EntityGraph(attributePaths = { "usuario", "sala" })
    Optional<ReservaSala> findByCodigo(String codigo);

    @EntityGraph(attributePaths = { "usuario", "sala" })
    Optional<ReservaSala> findByTokenOperacion(UUID tokenOperacion);

    boolean existsByCodigo(String codigo);

    /**
     * Reservas que se superponen con [inicio, fin) en la misma sala y fecha.
     * Condición: inicio_existente &lt; fin_solicitado AND fin_existente &gt; inicio_solicitado.
     */
    @Query("""
            SELECT COUNT(r) FROM ReservaSala r
            WHERE r.sala.id = :salaId AND r.fechaEvento = :fecha AND r.estado IN :estados
              AND r.horaInicio < :fin AND r.horaFin > :inicio
            """)
    long contarSuperpuestas(@Param("salaId") Long salaId, @Param("fecha") LocalDate fecha,
            @Param("inicio") LocalTime inicio, @Param("fin") LocalTime fin,
            @Param("estados") Collection<EstadoReserva> estados);

    /** Solo lo necesario para la disponibilidad de un día (sin datos personales). */
    List<ReservaSala> findBySalaIdAndFechaEventoAndEstadoInOrderByHoraInicio(Long salaId, LocalDate fecha,
            Collection<EstadoReserva> estados);

    /** Histórico paginado de un cliente, filtrado por estados y por fecha de solicitud [desde, hasta). */
    @Query(value = """
            SELECT r FROM ReservaSala r JOIN FETCH r.sala
            WHERE r.usuario.id = :usuarioId AND r.estado IN :estados
              AND r.fechaSolicitud >= :desde AND r.fechaSolicitud < :hasta
            """, countQuery = """
            SELECT COUNT(r) FROM ReservaSala r
            WHERE r.usuario.id = :usuarioId AND r.estado IN :estados
              AND r.fechaSolicitud >= :desde AND r.fechaSolicitud < :hasta
            """)
    Page<ReservaSala> buscarHistorial(@Param("usuarioId") Long usuarioId,
            @Param("estados") Collection<EstadoReserva> estados,
            @Param("desde") Instant desde, @Param("hasta") Instant hasta, Pageable pagina);

    /** Conteo agregado por estado de las reservas de un cliente: [estado, cantidad]. */
    @Query("SELECT r.estado, COUNT(r) FROM ReservaSala r WHERE r.usuario.id = :usuarioId GROUP BY r.estado")
    List<Object[]> contarPorEstado(@Param("usuarioId") Long usuarioId);

    @EntityGraph(attributePaths = { "sala" })
    List<ReservaSala> findTop5ByUsuarioIdOrderByFechaSolicitudDesc(Long usuarioId);

    /** Reservas futuras de un cliente en un estado (fecha posterior, o hoy con inicio posterior). */
    @Query("""
            SELECT r FROM ReservaSala r JOIN FETCH r.sala
            WHERE r.usuario.id = :usuarioId AND r.estado = :estado
              AND (r.fechaEvento > :hoy OR (r.fechaEvento = :hoy AND r.horaInicio > :ahora))
            ORDER BY r.fechaEvento, r.horaInicio
            """)
    List<ReservaSala> proximasReservas(@Param("usuarioId") Long usuarioId, @Param("estado") EstadoReserva estado,
            @Param("hoy") LocalDate hoy, @Param("ahora") LocalTime ahora, Pageable limite);

    /** Reservas que ocupan la sala desde una fecha (para validar cambios de capacidad u horario). */
    List<ReservaSala> findBySalaIdAndFechaEventoGreaterThanEqualAndEstadoIn(Long salaId, LocalDate desde,
            Collection<EstadoReserva> estados);

    /**
     * Histórico general del empleado: estados, fecha de solicitud [desde, hasta),
     * sala (0 = todas) y texto en código, correo o nombre del cliente.
     */
    @Query(value = """
            SELECT r FROM ReservaSala r JOIN FETCH r.usuario u JOIN FETCH r.sala s
            WHERE r.estado IN :estados AND r.fechaSolicitud >= :desde AND r.fechaSolicitud < :hasta
              AND (:salaId = 0 OR s.id = :salaId)
              AND (LOWER(r.codigo) LIKE :texto OR LOWER(u.correo) LIKE :texto
                   OR LOWER(CONCAT(u.nombres, ' ', u.apellidos)) LIKE :texto)
            """, countQuery = """
            SELECT COUNT(r) FROM ReservaSala r JOIN r.usuario u JOIN r.sala s
            WHERE r.estado IN :estados AND r.fechaSolicitud >= :desde AND r.fechaSolicitud < :hasta
              AND (:salaId = 0 OR s.id = :salaId)
              AND (LOWER(r.codigo) LIKE :texto OR LOWER(u.correo) LIKE :texto
                   OR LOWER(CONCAT(u.nombres, ' ', u.apellidos)) LIKE :texto)
            """)
    Page<ReservaSala> buscarHistorialGeneral(@Param("estados") Collection<EstadoReserva> estados,
            @Param("desde") Instant desde, @Param("hasta") Instant hasta, @Param("salaId") Long salaId,
            @Param("texto") String texto, Pageable pagina);

    /** Preparado para la revisión del administrador. */
    @EntityGraph(attributePaths = { "usuario", "sala" })
    List<ReservaSala> findByEstadoOrderByFechaSolicitudAsc(EstadoReserva estado);

    @EntityGraph(attributePaths = { "usuario", "sala" })
    List<ReservaSala> findByFechaEventoOrderByHoraInicio(LocalDate fecha);

    List<ReservaSala> findBySalaIdOrderByFechaEventoDescHoraInicioDesc(Long salaId);

    long countByEstado(EstadoReserva estado);

    /** Sala de una reserva (para bloquearla antes que la propia reserva, igual que al reservar). */
    @Query("SELECT r.sala.id FROM ReservaSala r WHERE r.codigo = :codigo")
    Optional<Long> salaIdDe(@Param("codigo") String codigo);

    /** Lee la reserva bloqueando su fila: dos revisiones simultáneas se atienden de una en una. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM ReservaSala r WHERE r.codigo = :codigo")
    Optional<ReservaSala> bloquearPorCodigo(@Param("codigo") String codigo);

    @EntityGraph(attributePaths = { "usuario", "sala" })
    List<ReservaSala> findTop5ByEstadoOrderByFechaSolicitudDesc(EstadoReserva estado);

    /** Igual que contarSuperpuestas, pero sin contar la propia reserva (para aprobarla). */
    @Query("""
            SELECT COUNT(r) FROM ReservaSala r
            WHERE r.sala.id = :salaId AND r.fechaEvento = :fecha AND r.estado IN :estados AND r.id <> :id
              AND r.horaInicio < :fin AND r.horaFin > :inicio
            """)
    long contarSuperpuestasExcepto(@Param("id") Long id, @Param("salaId") Long salaId, @Param("fecha") LocalDate fecha,
            @Param("inicio") LocalTime inicio, @Param("fin") LocalTime fin,
            @Param("estados") Collection<EstadoReserva> estados);
}
