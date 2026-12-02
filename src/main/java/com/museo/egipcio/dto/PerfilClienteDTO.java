package com.museo.egipcio.dto;

/** Información personal que puede ver el propio cliente (sin id, hash ni datos técnicos). */
public record PerfilClienteDTO(
        String nombres,
        String apellidos,
        String correo,
        String rol,
        String fechaRegistro,
        String estadoCuenta) {

    public String nombreCompleto() {
        return nombres + " " + apellidos;
    }

    public String iniciales() {
        return inicial(nombres) + inicial(apellidos);
    }

    private static String inicial(String texto) {
        return texto == null || texto.isBlank() ? "" : texto.substring(0, 1).toUpperCase();
    }
}
