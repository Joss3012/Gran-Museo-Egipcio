package com.museo.egipcio.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

/**
 * Solicitud de compra de un cliente. Nace siempre PENDIENTE; los campos de
 * revisión solo los podrá cambiar el administrador en una fase posterior.
 */
@Entity
@Table(name = "compras")
public class Compra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String codigo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "horario_id", nullable = false)
    private HorarioVisita horario;

    @Column(name = "fecha_compra", nullable = false)
    private Instant fechaCompra;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoCompra estado;

    @Column(name = "token_operacion", nullable = false, unique = true)
    private UUID tokenOperacion;

    @Column(name = "fecha_revision")
    private Instant fechaRevision;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "revisado_por")
    private Usuario revisadoPor;

    @Column(name = "observacion_revision", length = 500)
    private String observacionRevision;

    @OneToMany(mappedBy = "compra", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleCompra> detalles = new ArrayList<>();

    protected Compra() {
        // Requerido por JPA.
    }

    public Compra(String codigo, Usuario usuario, HorarioVisita horario, UUID tokenOperacion) {
        this.codigo = codigo;
        this.usuario = usuario;
        this.horario = horario;
        this.tokenOperacion = tokenOperacion;
        this.fechaCompra = Instant.now();
        this.estado = EstadoCompra.PENDIENTE;
    }

    /** Añade un detalle y recalcula el total con los subtotales del backend. */
    public void agregarDetalle(TipoEntrada tipo, int cantidad) {
        DetalleCompra detalle = new DetalleCompra(this, tipo, cantidad);
        detalles.add(detalle);
        total = total.add(detalle.getSubtotal());
    }

    /**
     * Decisión del administrador. Solo cambia los campos de revisión: el total,
     * los detalles y el horario nunca se tocan. Aprobar no vuelve a ocupar cupos y
     * rechazar los libera, porque la disponibilidad se calcula a partir del estado.
     */
    public void registrarRevision(EstadoCompra nuevoEstado, Usuario administrador, String observacion) {
        this.estado = nuevoEstado;
        this.revisadoPor = administrador;
        this.observacionRevision = observacion;
        this.fechaRevision = Instant.now();
    }

    public int getCantidadTotal() {
        return detalles.stream().mapToInt(DetalleCompra::getCantidad).sum();
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public HorarioVisita getHorario() {
        return horario;
    }

    public Instant getFechaCompra() {
        return fechaCompra;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public EstadoCompra getEstado() {
        return estado;
    }

    public UUID getTokenOperacion() {
        return tokenOperacion;
    }

    public Instant getFechaRevision() {
        return fechaRevision;
    }

    public Usuario getRevisadoPor() {
        return revisadoPor;
    }

    public String getObservacionRevision() {
        return observacionRevision;
    }

    public List<DetalleCompra> getDetalles() {
        return detalles;
    }
}
