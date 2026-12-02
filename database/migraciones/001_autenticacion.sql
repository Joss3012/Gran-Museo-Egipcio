-- =====================================================================
-- Gran Museo Egipcio - Migración 001: autenticación (roles, usuarios, bitácora)
-- PostgreSQL 13 o superior.
--
-- El script es idempotente: puede ejecutarse varias veces sin duplicar
-- datos ni borrar información. No contiene DROP ni contraseñas.
-- Las tablas se crean en el esquema activo (search_path). Para usar un
-- esquema asignado, ejecute antes:  SET search_path TO nombre_esquema;
-- =====================================================================

CREATE TABLE IF NOT EXISTS roles (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre      VARCHAR(30)  NOT NULL,
    descripcion VARCHAR(150),
    CONSTRAINT uq_roles_nombre UNIQUE (nombre)
);

CREATE TABLE IF NOT EXISTS usuarios (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombres        VARCHAR(100) NOT NULL,
    apellidos      VARCHAR(100) NOT NULL,
    correo         VARCHAR(254) NOT NULL,
    password_hash  VARCHAR(255) NOT NULL,
    bloqueado      BOOLEAN      NOT NULL DEFAULT FALSE,
    rol_id         BIGINT       NOT NULL,
    fecha_registro TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_usuarios_correo UNIQUE (correo),
    -- El correo se guarda siempre normalizado (sin espacios y en minúsculas).
    CONSTRAINT ck_usuarios_correo_normalizado CHECK (correo = LOWER(BTRIM(correo))),
    CONSTRAINT fk_usuarios_rol FOREIGN KEY (rol_id) REFERENCES roles (id)
);

CREATE INDEX IF NOT EXISTS ix_usuarios_rol_id ON usuarios (rol_id);

CREATE TABLE IF NOT EXISTS bitacora (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id BIGINT,
    accion     VARCHAR(100) NOT NULL,
    detalle    VARCHAR(500),
    ip_cliente VARCHAR(45)  NOT NULL,
    fecha_hora TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    -- Si se elimina un usuario, sus eventos se conservan sin la referencia.
    CONSTRAINT fk_bitacora_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS ix_bitacora_fecha_hora ON bitacora (fecha_hora DESC);
CREATE INDEX IF NOT EXISTS ix_bitacora_usuario_id ON bitacora (usuario_id);
CREATE INDEX IF NOT EXISTS ix_bitacora_accion ON bitacora (accion);

-- Roles iniciales (sin prefijo ROLE_; Spring Security lo añade al crear las autoridades).
INSERT INTO roles (nombre, descripcion) VALUES
    ('CLIENTE', 'Visitante registrado: compra tickets y reserva salas'),
    ('EMPLEADO', 'Personal del museo: gestiona contenidos e histórico de compras'),
    ('ADMINISTRADOR', 'Gestiona usuarios, bloqueos, aprobaciones y la bitácora')
ON CONFLICT (nombre) DO NOTHING;
