package com.museo.egipcio.dto;

import java.nio.charset.StandardCharsets;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos que el visitante puede enviar al registrarse.
 * No contiene rol, id ni estado bloqueado: el backend los asigna.
 */
public class RegistroUsuarioDTO {

    /** BCrypt solo usa los primeros 72 bytes; se rechaza lo que exceda para no truncar en silencio. */
    public static final int MAX_BYTES_PASSWORD = 72;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    private String nombres;

    @NotBlank(message = "El apellido es obligatorio")
    @Size(max = 100, message = "El apellido no puede superar los 100 caracteres")
    private String apellidos;

    @NotBlank(message = "El correo electrónico es obligatorio")
    @Email(message = "Ingrese un correo electrónico válido")
    @Size(max = 254, message = "El correo no puede superar los 254 caracteres")
    private String correo;

    @NotBlank(message = "La contraseña es obligatoria")
    @Pattern(regexp = "^.{8,}$", message = "La contraseña debe tener al menos 8 caracteres")
    private String password;

    @NotBlank(message = "Confirme su contraseña")
    private String confirmarPassword;

    @NotBlank(message = "Responde la pregunta de verificación")
    @Size(max = 10, message = "Respuesta no válida")
    private String respuestaVerificacion;

    public boolean passwordsCoinciden() {
        return password != null && password.equals(confirmarPassword);
    }

    public boolean passwordDentroDelLimite() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES_PASSWORD;
    }

    public String getNombres() {
        return nombres;
    }

    // Los textos se recortan al recibirlos; la contraseña nunca se modifica.
    public void setNombres(String nombres) {
        this.nombres = nombres == null ? null : nombres.strip();
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos == null ? null : apellidos.strip();
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo == null ? null : correo.strip();
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmarPassword() {
        return confirmarPassword;
    }

    public void setConfirmarPassword(String confirmarPassword) {
        this.confirmarPassword = confirmarPassword;
    }

    public String getRespuestaVerificacion() {
        return respuestaVerificacion;
    }

    public void setRespuestaVerificacion(String respuestaVerificacion) {
        this.respuestaVerificacion = respuestaVerificacion;
    }

    @Override
    public String toString() {
        return "RegistroUsuarioDTO{correo='" + correo + "'}";
    }
}
