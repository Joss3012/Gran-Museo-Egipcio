package com.museo.egipcio.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.museo.egipcio.dto.CambioPasswordDTO;
import com.museo.egipcio.dto.RegistroUsuarioDTO;
import com.museo.egipcio.model.AccionBitacora;
import com.museo.egipcio.model.Rol;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.UsuarioRepository;

import jakarta.servlet.http.HttpServletRequest;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolService rolService;
    private final BitacoraService bitacoraService;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            RolService rolService,
            BitacoraService bitacoraService,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.rolService = rolService;
        this.bitacoraService = bitacoraService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public boolean existeCorreo(String correo) {
        return usuarioRepository.existsByCorreo(Usuario.normalizarCorreo(correo));
    }

    /**
     * Registro público: siempre crea un CLIENTE no bloqueado. El usuario y su
     * evento de bitácora se guardan en la misma transacción.
     *
     * @throws CorreoDuplicadoException si el correo ya está registrado
     */
    @Transactional
    public Usuario registrarCliente(RegistroUsuarioDTO datos, HttpServletRequest request) {
        if (existeCorreo(datos.getCorreo())) {
            throw new CorreoDuplicadoException();
        }
        Rol cliente = rolService.obtenerPorNombre(Rol.CLIENTE);
        Usuario usuario = new Usuario(
                datos.getNombres(),
                datos.getApellidos(),
                datos.getCorreo(),
                passwordEncoder.encode(datos.getPassword()),
                cliente);
        // saveAndFlush hace que la restricción UNIQUE de PostgreSQL actúe aquí ante registros simultáneos.
        Usuario guardado = usuarioRepository.saveAndFlush(usuario);
        bitacoraService.registrar(guardado, AccionBitacora.REGISTRO_USUARIO, "Registro público como CLIENTE", request);
        return guardado;
    }

    /**
     * Cambia la contraseña del usuario autenticado. Todo ocurre en una transacción:
     * el nuevo hash y el evento CAMBIO_PASSWORD se confirman juntos o no se guarda nada.
     * Un resultado distinto de ACTUALIZADA nunca modifica la cuenta (solo puede dejar
     * un evento CAMBIO_PASSWORD_FALLIDO, sin contraseñas).
     *
     * @param correoAutenticado siempre el de la sesión, nunca un dato del formulario
     * @throws CuentaNoHabilitadaException si la cuenta no existe o está bloqueada
     */
    @Transactional
    public ResultadoCambioPassword cambiarPassword(String correoAutenticado, CambioPasswordDTO datos,
            HttpServletRequest request) {
        // Defensa adicional: el controlador ya validó formato, coincidencia y límite de BCrypt.
        String nueva = datos.getNuevaPassword();
        if (nueva == null || nueva.length() < 8 || !datos.passwordsCoinciden() || !datos.nuevaDentroDelLimite()
                || datos.getPasswordActual() == null) {
            throw new IllegalArgumentException("Datos de cambio de contraseña no válidos");
        }

        // 1-3. Usuario de la sesión, releído desde PostgreSQL.
        Usuario usuario = usuarioRepository.findByCorreo(Usuario.normalizarCorreo(correoAutenticado))
                .orElseThrow(CuentaNoHabilitadaException::new);
        if (usuario.isBloqueado()) {
            throw new CuentaNoHabilitadaException();
        }

        // 5. BCrypt compara la contraseña escrita con el hash guardado (nunca se descifra nada).
        if (!passwordEncoder.matches(datos.getPasswordActual(), usuario.getPasswordHash())) {
            bitacoraService.registrar(usuario, AccionBitacora.CAMBIO_PASSWORD_FALLIDO,
                    "Intento de cambio de contraseña con la contraseña actual incorrecta", request);
            return ResultadoCambioPassword.ACTUAL_INCORRECTA;
        }
        // 8. La nueva debe ser diferente de la actual.
        if (passwordEncoder.matches(nueva, usuario.getPasswordHash())) {
            return ResultadoCambioPassword.IGUAL_A_LA_ACTUAL;
        }

        // 9-11. Nuevo hash (con sal aleatoria) y evento de auditoría en la misma transacción.
        usuario.cambiarPasswordHash(passwordEncoder.encode(nueva));
        bitacoraService.registrar(usuario, AccionBitacora.CAMBIO_PASSWORD,
                "El usuario actualizó correctamente la contraseña de su cuenta", request);
        return ResultadoCambioPassword.ACTUALIZADA;
    }

    public enum ResultadoCambioPassword {
        ACTUALIZADA,
        ACTUAL_INCORRECTA,
        IGUAL_A_LA_ACTUAL
    }

    /** Señala que el correo ya pertenece a una cuenta. */
    public static class CorreoDuplicadoException extends RuntimeException {
        public CorreoDuplicadoException() {
            super("El correo ya está registrado");
        }
    }

    /** La cuenta de la sesión ya no existe, está bloqueada o no tiene el rol esperado. */
    public static class CuentaNoHabilitadaException extends RuntimeException {
        public CuentaNoHabilitadaException() {
            super("La cuenta no se encuentra habilitada");
        }
    }
}
