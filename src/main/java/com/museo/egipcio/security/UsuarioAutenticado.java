package com.museo.egipcio.security;

import java.util.List;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import com.museo.egipcio.model.Usuario;

/**
 * Datos del usuario que Spring Security guarda en el contexto de seguridad.
 * Añade el nombre para mostrarlo en el navbar; no conserva la entidad completa.
 */
public class UsuarioAutenticado extends User {

    private final String nombreCompleto;
    private final String rol;

    public UsuarioAutenticado(Usuario usuario) {
        super(
                usuario.getCorreo(),
                usuario.getPasswordHash(),
                true,                   // habilitado
                true,                   // cuenta no expirada
                true,                   // credenciales no expiradas
                !usuario.isBloqueado(), // bloqueado = true -> cuenta bloqueada
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().getNombre())));
        this.nombreCompleto = usuario.getNombreCompleto();
        this.rol = usuario.getRol().getNombre();
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public String getRol() {
        return rol;
    }

    // equals y hashCode heredados de User se basan en el correo (username).
    @Override
    public boolean equals(Object otro) {
        return super.equals(otro);
    }

    @Override
    public int hashCode() {
        return super.hashCode();
    }
}
