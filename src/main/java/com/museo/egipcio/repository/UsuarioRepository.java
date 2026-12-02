package com.museo.egipcio.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.museo.egipcio.model.Usuario;

/** Métodos derivados de Spring Data: las consultas siempre son parametrizadas. */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreo(String correo);

    boolean existsByCorreo(String correo);

    boolean existsByCorreoAndIdNot(String correo, Long id);

    /**
     * Listado del administrador: texto (nombre, apellido o correo), roles,
     * estados de bloqueo y rango de fecha de registro [desde, hasta).
     */
    @Query(value = """
            SELECT u FROM Usuario u
            WHERE u.rol.nombre IN :roles AND u.bloqueado IN :bloqueos
              AND u.fechaRegistro >= :desde AND u.fechaRegistro < :hasta
              AND (LOWER(CONCAT(u.nombres, ' ', u.apellidos)) LIKE :texto OR LOWER(u.correo) LIKE :texto)
            """, countQuery = """
            SELECT COUNT(u) FROM Usuario u
            WHERE u.rol.nombre IN :roles AND u.bloqueado IN :bloqueos
              AND u.fechaRegistro >= :desde AND u.fechaRegistro < :hasta
              AND (LOWER(CONCAT(u.nombres, ' ', u.apellidos)) LIKE :texto OR LOWER(u.correo) LIKE :texto)
            """)
    Page<Usuario> buscar(@Param("roles") Collection<String> roles, @Param("bloqueos") Collection<Boolean> bloqueos,
            @Param("desde") Instant desde, @Param("hasta") Instant hasta, @Param("texto") String texto,
            Pageable pagina);

    long countByRolNombre(String rol);

    long countByBloqueadoTrue();

    long countByRolNombreAndBloqueadoFalse(String rol);

    List<Usuario> findTop5ByOrderByFechaRegistroDesc();
}
