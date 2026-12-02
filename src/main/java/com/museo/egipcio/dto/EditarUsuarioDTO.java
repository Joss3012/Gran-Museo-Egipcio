package com.museo.egipcio.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Formulario de edición de usuarios. No incluye contraseña ni estado de bloqueo
 * (el bloqueo tiene su propia operación auditada).
 */
public class EditarUsuarioDTO {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String nombres;

    @NotBlank(message = "El apellido es obligatorio")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String apellidos;

    @NotBlank(message = "El correo electrónico es obligatorio")
    @Email(message = "Ingrese un correo electrónico válido")
    @Size(max = 254, message = "Máximo 254 caracteres")
    private String correo;

    @NotNull(message = "Selecciona un rol")
    private Long rolId;

    /** Contraseña del administrador: se exige si el cambio involucra el rol ADMINISTRADOR. */
    private String passwordAdmin;

    public String getNombres() { return nombres; }
    public void setNombres(String nombres) { this.nombres = nombres == null ? null : nombres.strip(); }
    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos == null ? null : apellidos.strip(); }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo == null ? null : correo.strip(); }
    public Long getRolId() { return rolId; }
    public void setRolId(Long rolId) { this.rolId = rolId; }
    public String getPasswordAdmin() { return passwordAdmin; }
    public void setPasswordAdmin(String passwordAdmin) { this.passwordAdmin = passwordAdmin; }

    @Override
    public String toString() {
        return "EditarUsuarioDTO{correo='" + correo + "', rolId=" + rolId + "}";
    }
}
