package com.museo.egipcio.dto;

import java.nio.charset.StandardCharsets;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Formulario de cambio de contraseña. Solo contiene las tres contraseñas: el
 * usuario se obtiene de la sesión, nunca de un campo del formulario.
 */
public class CambioPasswordDTO {

    @NotBlank(message = "Ingresa tu contraseña actual")
    private String passwordActual;

    // Misma regla que el registro (RegistroUsuarioDTO).
    @NotBlank(message = "Ingresa la nueva contraseña")
    @Pattern(regexp = "^.{8,}$", message = "La nueva contraseña debe tener al menos 8 caracteres")
    private String nuevaPassword;

    @NotBlank(message = "Confirma la nueva contraseña")
    private String confirmarPassword;

    public boolean passwordsCoinciden() {
        return nuevaPassword != null && nuevaPassword.equals(confirmarPassword);
    }

    /** BCrypt solo usa los primeros 72 bytes; se rechaza lo que exceda para no truncar en silencio. */
    public boolean nuevaDentroDelLimite() {
        return nuevaPassword == null
                || nuevaPassword.getBytes(StandardCharsets.UTF_8).length <= RegistroUsuarioDTO.MAX_BYTES_PASSWORD;
    }

    public String getPasswordActual() {
        return passwordActual;
    }

    // Las contraseñas nunca se recortan ni se modifican.
    public void setPasswordActual(String passwordActual) {
        this.passwordActual = passwordActual;
    }

    public String getNuevaPassword() {
        return nuevaPassword;
    }

    public void setNuevaPassword(String nuevaPassword) {
        this.nuevaPassword = nuevaPassword;
    }

    public String getConfirmarPassword() {
        return confirmarPassword;
    }

    public void setConfirmarPassword(String confirmarPassword) {
        this.confirmarPassword = confirmarPassword;
    }

    /** Nunca incluye las contraseñas (por si se registra el objeto por error). */
    @Override
    public String toString() {
        return "CambioPasswordDTO{}";
    }
}
