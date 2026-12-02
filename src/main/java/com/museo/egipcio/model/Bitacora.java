package com.museo.egipcio.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Evento de auditoría (solo se crea; la aplicación nunca lo edita ni lo borra).
 * El usuario es opcional: visitantes o correos inexistentes. En un intento de
 * inicio de sesión fallido, usuario es la cuenta intentada y el rol es ANONIMO.
 */
@Entity
@Table(name = "bitacora")
public class Bitacora {

    public static final int MAX_DETALLE = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(nullable = false, length = 100)
    private String accion;

    @Column(length = MAX_DETALLE)
    private String detalle;

    @Column(name = "ip_cliente", nullable = false, length = 45)
    private String ipCliente;

    @Column(name = "fecha_hora", nullable = false)
    private Instant fechaHora;

    /**
     * Rol del responsable EN EL MOMENTO del evento (CLIENTE, EMPLEADO, ADMINISTRADOR o
     * ANONIMO). Si después le cambian el rol, el evento sigue mostrando el de entonces.
     * Es null en los eventos anteriores a la Fase 10 ("No registrado").
     */
    @Column(name = "rol_responsable", length = 30)
    private String rolResponsable;

    protected Bitacora() {
        // Requerido por JPA.
    }

    public Bitacora(Usuario usuario, AccionBitacora accion, String detalle, String ipCliente) {
        this.usuario = usuario;
        this.accion = accion.name();
        this.detalle = recortar(detalle);
        this.ipCliente = ipCliente;
        this.fechaHora = Instant.now(); // siempre la hora del servidor
        this.rolResponsable = usuario == null || accion.esSinAutenticar() ? "ANONIMO" : usuario.getRol().getNombre();
    }

    private static String recortar(String texto) {
        if (texto == null) {
            return null;
        }
        return texto.length() <= MAX_DETALLE ? texto : texto.substring(0, MAX_DETALLE);
    }

    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public String getAccion() {
        return accion;
    }

    public String getDetalle() {
        return detalle;
    }

    public String getIpCliente() {
        return ipCliente;
    }

    public Instant getFechaHora() {
        return fechaHora;
    }

    public String getRolResponsable() {
        return rolResponsable;
    }
}
