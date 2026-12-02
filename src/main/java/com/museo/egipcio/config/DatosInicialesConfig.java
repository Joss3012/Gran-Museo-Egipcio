package com.museo.egipcio.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import com.museo.egipcio.model.Rol;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.repository.UsuarioRepository;
import com.museo.egipcio.service.RolService;

@Configuration
public class DatosInicialesConfig {

    private static final Logger LOG = LoggerFactory.getLogger(DatosInicialesConfig.class);

    /** Garantiza los tres roles en cualquier entorno sin duplicarlos. */
    @Bean
    @Order(1)
    public ApplicationRunner asegurarRoles(RolService rolService) {
        return argumentos -> rolService.asegurarRolesBase();
    }

    /**
     * Crea cuentas de prueba SOLO en el perfil dev y solo si museo.cuentas-prueba.habilitado=true.
     * Las credenciales llegan por variables de entorno; nunca se sobrescriben cuentas existentes.
     */
    @Bean
    @Order(2)
    @Profile("dev")
    @ConditionalOnProperty(name = "museo.cuentas-prueba.habilitado", havingValue = "true")
    public ApplicationRunner crearCuentasDePrueba(
            Environment entorno,
            UsuarioRepository usuarioRepository,
            RolService rolService,
            PasswordEncoder passwordEncoder,
            TransactionTemplate transaccion) {
        return argumentos -> transaccion.executeWithoutResult(estado -> {
            crearSiFalta(entorno, "ADMIN", Rol.ADMINISTRADOR, "Administrador", usuarioRepository, rolService, passwordEncoder);
            crearSiFalta(entorno, "EMPLEADO", Rol.EMPLEADO, "Empleado", usuarioRepository, rolService, passwordEncoder);
            crearSiFalta(entorno, "CLIENTE", Rol.CLIENTE, "Cliente", usuarioRepository, rolService, passwordEncoder);
        });
    }

    private static void crearSiFalta(Environment entorno, String prefijo, String nombreRol, String nombres,
            UsuarioRepository usuarioRepository, RolService rolService, PasswordEncoder passwordEncoder) {
        String correo = entorno.getProperty("MUSEO_" + prefijo + "_CORREO");
        String password = entorno.getProperty("MUSEO_" + prefijo + "_PASSWORD");
        if (correo == null || correo.isBlank() || password == null || password.length() < 8) {
            LOG.info("Cuenta de prueba {} omitida: faltan MUSEO_{}_CORREO o MUSEO_{}_PASSWORD (mín. 8).",
                    nombreRol, prefijo, prefijo);
            return;
        }
        if (usuarioRepository.existsByCorreo(Usuario.normalizarCorreo(correo))) {
            LOG.info("Cuenta de prueba {} ya existe; no se modifica.", nombreRol);
            return;
        }
        usuarioRepository.save(new Usuario(nombres, "de prueba", correo,
                passwordEncoder.encode(password), rolService.obtenerPorNombre(nombreRol)));
        LOG.info("Cuenta de prueba {} creada.", nombreRol);
    }
}
