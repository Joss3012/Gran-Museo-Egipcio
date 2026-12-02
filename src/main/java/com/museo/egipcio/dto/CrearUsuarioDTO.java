package com.museo.egipcio.dto;

import java.nio.charset.StandardCharsets;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Formulario de creación de usuarios del administrador. Id, fecha de registro y
 * estado los asigna el servidor; el administrador responsable sale de la sesión.
 */
public class CrearUsuarioDTO {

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

    // Mismas reglas que el registro público.
    @NotBlank(message = "La contraseña es obligatoria")
    @Pattern(regexp = "^.{8,}$", message = "La contraseña debe tener al menos 8 caracteres")
    private String password;

    @NotBlank(message = "Confirme la contraseña")
    private String confirmarPassword;

    @NotNull(message = "Selecciona un rol")
    private Long rolId;

    /** Contraseña del administrador: solo se exige para crear otro ADMINISTRADOR. */
    private String passwordAdmin;

    public boolean passwordsCoinciden() {
        return password != null && password.equals(confirmarPassword);
    }

    public boolean passwordDentroDelLimite() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= RegistroUsuarioDTO.MAX_BYTES_PASSWORD;
    }

    public String getNombres() { return nombres; }
    public void setNombres(String nombres) { this.nombres = nombres == null ? null : nombres.strip(); }
    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos == null ? null : apellidos.strip(); }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo == null ? null : correo.strip(); }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmarPassword() { return confirmarPassword; }
    public void setConfirmarPassword(String confirmarPassword) { this.confirmarPassword = confirmarPassword; }
    public Long getRolId() { return rolId; }
    public void setRolId(Long rolId) { this.rolId = rolId; }
    public String getPasswordAdmin() { return passwordAdmin; }
    public void setPasswordAdmin(String passwordAdmin) { this.passwordAdmin = passwordAdmin; }

    /** Nunca incluye contraseñas. */
    @Override
    public String toString() {
        return "CrearUsuarioDTO{correo='" + correo + "', rolId=" + rolId + "}";
    }
}
