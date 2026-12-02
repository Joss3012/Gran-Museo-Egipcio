package com.museo.egipcio.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Línea de una compra. Guarda el precio unitario del momento de la compra
 * (valor histórico): si luego cambia el precio del tipo, esta línea no cambia.
 */
@Entity
@Table(name = "detalle_compra",
        uniqueConstraints = @UniqueConstraint(name = "uq_detalle_compra_tipo", columnNames = { "compra_id", "tipo_entrada_id" }))
public class DetalleCompra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "compra_id", nullable = false)
    private Compra compra;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tipo_entrada_id", nullable = false)
    private TipoEntrada tipoEntrada;

    @Column(nullable = false)
    private int cantidad;

    @Column(name = "precio_unitario", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioUnitario;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;

    protected DetalleCompra() {
        // Requerido por JPA.
    }

    DetalleCompra(Compra compra, TipoEntrada tipoEntrada, int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero");
        }
        this.compra = compra;
        this.tipoEntrada = tipoEntrada;
        this.cantidad = cantidad;
        this.precioUnitario = tipoEntrada.getPrecio();
        // Subtotal = precio unitario × cantidad, calculado siempre en el servidor.
        this.subtotal = precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }

    public Long getId() {
        return id;
    }

    public Compra getCompra() {
        return compra;
    }

    public TipoEntrada getTipoEntrada() {
        return tipoEntrada;
    }

    public int getCantidad() {
        return cantidad;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }
}
