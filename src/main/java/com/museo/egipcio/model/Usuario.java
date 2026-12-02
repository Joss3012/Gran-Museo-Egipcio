package com.museo.egipcio.model;

import java.time.Instant;
import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombres;

    @Column(nullable = false, length = 100)
    private String apellidos;

    @Column(nullable = false, unique = true, length = 254)
    private String correo;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(nullable = false)
    private boolean bloqueado = false;

    // Cada usuario tiene un único rol; un rol puede pertenecer a muchos usuarios.
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "rol_id", nullable = false)
    private Rol rol;

    @Column(name = "fecha_registro", nullable = false)
    private Instant fechaRegistro;

    protected Usuario() {
        // Requerido por JPA.
    }

    public Usuario(String nombres, String apellidos, String correo, String passwordHash, Rol rol) {
        this.nombres = nombres.strip();
        this.apellidos = apellidos.strip();
        this.correo = normalizarCorreo(correo);
        this.passwordHash = passwordHash;
        this.rol = rol;
        this.bloqueado = false;
        this.fechaRegistro = Instant.now();
    }

    /** Elimina espacios exteriores y convierte a minúsculas para guardar y buscar siempre igual. */
    public static String normalizarCorreo(String correo) {
        return correo == null ? null : correo.strip().toLowerCase(Locale.ROOT);
    }

    public Long getId() {
        return id;
    }

    public String getNombres() {
        return nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public String getNombreCompleto() {
        return nombres + " " + apellidos;
    }

    public String getCorreo() {
        return correo;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isBloqueado() {
        return bloqueado;
    }

    /** Bloqueo lógico: true impide iniciar sesión y usar rutas privadas (sustituye al borrado). */
    public void setBloqueado(boolean bloqueado) {
        this.bloqueado = bloqueado;
    }

    /** Edición administrativa de datos personales (el id y la fecha de registro nunca cambian). */
    public void actualizarDatos(String nombres, String apellidos, String correo) {
        this.nombres = nombres.strip();
        this.apellidos = apellidos.strip();
        this.correo = normalizarCorreo(correo);
    }

    /** Cambio de rol hecho por un administrador (AdminService aplica las reglas de seguridad). */
    public void cambiarRol(Rol rol) {
        this.rol = rol;
    }

    /** Solo recibe un hash BCrypt ya generado por UsuarioService; nunca texto plano. */
    public void cambiarPasswordHash(String nuevoHash) {
        this.passwordHash = nuevoHash;
    }

    public Rol getRol() {
        return rol;
    }

    public Instant getFechaRegistro() {
        return fechaRegistro;
    }

    // Nunca incluye la contraseña ni su hash.
    @Override
    public String toString() {
        return "Usuario{id=" + id + ", correo='" + correo + "', rol=" + (rol != null ? rol.getNombre() : null)
                + ", bloqueado=" + bloqueado + "}";
    }
}
