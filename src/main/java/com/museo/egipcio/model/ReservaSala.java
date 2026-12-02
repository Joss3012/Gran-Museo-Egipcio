package com.museo.egipcio.model;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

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
import jakarta.persistence.Table;

/**
 * Solicitud de reserva de una sala. Nace siempre PENDIENTE; precio por hora y
 * total se fijan en el servidor y quedan como valores históricos.
 */
@Entity
@Table(name = "reservas_salas")
public class ReservaSala {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String codigo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sala_id", nullable = false)
    private Sala sala;

    @Column(name = "fecha_evento", nullable = false)
    private LocalDate fechaEvento;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;

    @Column(name = "numero_asistentes", nullable = false)
    private int numeroAsistentes;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_evento", nullable = false, length = 100)
    private TipoEvento tipoEvento;

    @Column(name = "motivo_evento", nullable = false, length = 500)
    private String motivoEvento;

    @Column(length = 500)
    private String observaciones;

    @Column(name = "precio_hora", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioHora;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoReserva estado;

    @Column(name = "fecha_solicitud", nullable = false)
    private Instant fechaSolicitud;

    @Column(name = "token_operacion", nullable = false, unique = true)
    private UUID tokenOperacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "revisado_por")
    private Usuario revisadoPor;

    @Column(name = "fecha_revision")
    private Instant fechaRevision;

    @Column(name = "observacion_revision", length = 500)
    private String observacionRevision;

    protected ReservaSala() {
        // Requerido por JPA.
    }

    public ReservaSala(String codigo, Usuario usuario, Sala sala, LocalDate fechaEvento, LocalTime horaInicio,
            LocalTime horaFin, int numeroAsistentes, TipoEvento tipoEvento, String motivoEvento,
            String observaciones, UUID tokenOperacion) {
        this.codigo = codigo;
        this.usuario = usuario;
        this.sala = sala;
        this.fechaEvento = fechaEvento;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
        this.numeroAsistentes = numeroAsistentes;
        this.tipoEvento = tipoEvento;
        this.motivoEvento = motivoEvento;
        this.observaciones = observaciones;
        this.tokenOperacion = tokenOperacion;
        // Precio histórico y total calculados en el servidor: total = precio por hora × horas.
        this.precioHora = sala.getPrecioHora();
        this.total = calcularTotal(sala.getPrecioHora(), horaInicio, horaFin);
        this.estado = EstadoReserva.PENDIENTE;
        this.fechaSolicitud = Instant.now();
    }

    public static long horasEntre(LocalTime inicio, LocalTime fin) {
        return Duration.between(inicio, fin).toHours();
    }

    public static BigDecimal calcularTotal(BigDecimal precioHora, LocalTime inicio, LocalTime fin) {
        return precioHora.multiply(BigDecimal.valueOf(horasEntre(inicio, fin)));
    }

    /**
     * Regla de superposición con intervalos [inicio, fin): dos reservas chocan si
     * inicioA &lt; finB y finA &gt; inicioB. Así 10:00-12:00 y 12:00-13:00 no chocan.
     */
    public static boolean seSuperponen(LocalTime inicioA, LocalTime finA, LocalTime inicioB, LocalTime finB) {
        return inicioA.isBefore(finB) && finA.isAfter(inicioB);
    }

    /**
     * Preparado para la futura revisión del administrador (aún sin rutas):
     * aprobar no vuelve a ocupar el horario y rechazar lo libera, porque la
     * disponibilidad se calcula a partir del estado.
     */
    public void registrarRevision(EstadoReserva nuevoEstado, Usuario administrador, String observacion) {
        this.estado = nuevoEstado;
        this.revisadoPor = administrador;
        this.observacionRevision = observacion;
        this.fechaRevision = Instant.now();
    }

    public long getHoras() {
        return horasEntre(horaInicio, horaFin);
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

    public Sala getSala() {
        return sala;
    }

    public LocalDate getFechaEvento() {
        return fechaEvento;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public int getNumeroAsistentes() {
        return numeroAsistentes;
    }

    public TipoEvento getTipoEvento() {
        return tipoEvento;
    }

    public String getMotivoEvento() {
        return motivoEvento;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public BigDecimal getPrecioHora() {
        return precioHora;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public EstadoReserva getEstado() {
        return estado;
    }

    public Instant getFechaSolicitud() {
        return fechaSolicitud;
    }

    public UUID getTokenOperacion() {
        return tokenOperacion;
    }

    public Usuario getRevisadoPor() {
        return revisadoPor;
    }

    public Instant getFechaRevision() {
        return fechaRevision;
    }

    public String getObservacionRevision() {
        return observacionRevision;
    }
}
