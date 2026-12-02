package com.museo.egipcio.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.museo.egipcio.model.DetalleCompra;
import com.museo.egipcio.model.EstadoCompra;

public interface DetalleCompraRepository extends JpaRepository<DetalleCompra, Long> {

    /** Entradas ocupadas de un horario (solo cuentan los estados indicados). */
    @Query("""
            SELECT COALESCE(SUM(d.cantidad), 0) FROM DetalleCompra d
            WHERE d.compra.horario.id = :horarioId AND d.compra.estado IN :estados
            """)
    long sumarEntradasOcupadas(@Param("horarioId") Long horarioId,
            @Param("estados") Collection<EstadoCompra> estados);

    /** Entradas ocupadas de varios horarios en una sola consulta: [horarioId, cantidad]. */
    @Query("""
            SELECT d.compra.horario.id, SUM(d.cantidad) FROM DetalleCompra d
            WHERE d.compra.horario.id IN :horarioIds AND d.compra.estado IN :estados
            GROUP BY d.compra.horario.id
            """)
    List<Object[]> sumarEntradasOcupadasPorHorario(@Param("horarioIds") Collection<Long> horarioIds,
            @Param("estados") Collection<EstadoCompra> estados);

    /** Entradas de todas las compras del filtro general (se suma por detalle: no se multiplican totales). */
    @Query("SELECT COALESCE(SUM(d.cantidad), 0) FROM DetalleCompra d JOIN d.compra c JOIN c.usuario u "
            + CompraRepository.FILTRO_GENERAL)
    long sumarEntradasHistorialGeneral(@Param("estados") Collection<EstadoCompra> estados,
            @Param("desde") java.time.Instant desde, @Param("hasta") java.time.Instant hasta,
            @Param("texto") String texto);

    /** Cantidad de entradas de varias compras en una sola consulta: [compraId, cantidad]. */
    @Query("""
            SELECT d.compra.id, SUM(d.cantidad) FROM DetalleCompra d
            WHERE d.compra.id IN :compraIds
            GROUP BY d.compra.id
            """)
    List<Object[]> sumarEntradasPorCompra(@Param("compraIds") Collection<Long> compraIds);
}
