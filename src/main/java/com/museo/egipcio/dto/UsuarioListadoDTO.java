package com.museo.egipcio.dto;

/** Datos de un usuario para las vistas del administrador (sin hash de contraseña). */
public record UsuarioListadoDTO(
        Long id,
        String nombres,
        String apellidos,
        String correo,
        String rol,
        Long rolId,
        String fechaRegistro,
        boolean bloqueado) {

    public String nombreCompleto() {
        return nombres + " " + apellidos;
    }
}
