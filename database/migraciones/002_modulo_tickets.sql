-- =====================================================================
-- Gran Museo Egipcio - Migración 002: módulo de compra de tickets
-- Requiere la migración 001 (database/esquema.sql: roles, usuarios, bitacora).
--
-- Idempotente: puede ejecutarse varias veces. No contiene DROP ni borra datos.
-- Los horarios de visita NO se insertan aquí: los genera la aplicación para
-- los próximos días (ver README), así nunca quedan fechas desactualizadas.
-- Precios demostrativos en USD; no son tarifas oficiales del museo.
-- =====================================================================

CREATE TABLE IF NOT EXISTS tipos_entrada (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre      VARCHAR(50)   NOT NULL,
    descripcion VARCHAR(250),
    precio      NUMERIC(10,2) NOT NULL,
    activo      BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_tipos_entrada_nombre UNIQUE (nombre),
    CONSTRAINT ck_tipos_entrada_precio CHECK (precio >= 0)
);

CREATE TABLE IF NOT EXISTS horarios_visita (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fecha     DATE    NOT NULL,
    hora      TIME    NOT NULL,
    capacidad INTEGER NOT NULL,
    activo    BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_horarios_visita_fecha_hora UNIQUE (fecha, hora),
    CONSTRAINT ck_horarios_visita_capacidad CHECK (capacidad > 0)
);

CREATE TABLE IF NOT EXISTS compras (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo               VARCHAR(50)   NOT NULL,
    usuario_id           BIGINT        NOT NULL,
    horario_id           BIGINT        NOT NULL,
    fecha_compra         TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    total                NUMERIC(12,2) NOT NULL,
    estado               VARCHAR(20)   NOT NULL DEFAULT 'PENDIENTE',
    token_operacion      UUID          NOT NULL,
    fecha_revision       TIMESTAMPTZ,
    revisado_por         BIGINT,
    observacion_revision VARCHAR(500),
    CONSTRAINT uq_compras_codigo UNIQUE (codigo),
    CONSTRAINT uq_compras_token_operacion UNIQUE (token_operacion),
    CONSTRAINT ck_compras_total CHECK (total >= 0),
    CONSTRAINT ck_compras_estado CHECK (estado IN ('PENDIENTE', 'APROBADA', 'RECHAZADA')),
    -- Sin ON DELETE CASCADE: el histórico de compras nunca se borra en cadena.
    CONSTRAINT fk_compras_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id),
    CONSTRAINT fk_compras_horario FOREIGN KEY (horario_id) REFERENCES horarios_visita (id),
    CONSTRAINT fk_compras_revisado_por FOREIGN KEY (revisado_por) REFERENCES usuarios (id)
);

CREATE INDEX IF NOT EXISTS ix_compras_usuario_id ON compras (usuario_id);
CREATE INDEX IF NOT EXISTS ix_compras_fecha_compra ON compras (fecha_compra DESC);
CREATE INDEX IF NOT EXISTS ix_compras_estado ON compras (estado);
CREATE INDEX IF NOT EXISTS ix_compras_horario_id ON compras (horario_id);

CREATE TABLE IF NOT EXISTS detalle_compra (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    compra_id       BIGINT        NOT NULL,
    tipo_entrada_id BIGINT        NOT NULL,
    cantidad        INTEGER       NOT NULL,
    precio_unitario NUMERIC(10,2) NOT NULL,
    subtotal        NUMERIC(12,2) NOT NULL,
    CONSTRAINT uq_detalle_compra_tipo UNIQUE (compra_id, tipo_entrada_id),
    CONSTRAINT ck_detalle_compra_cantidad CHECK (cantidad > 0),
    CONSTRAINT ck_detalle_compra_precio CHECK (precio_unitario >= 0),
    CONSTRAINT ck_detalle_compra_subtotal CHECK (subtotal >= 0),
    CONSTRAINT fk_detalle_compra_compra FOREIGN KEY (compra_id) REFERENCES compras (id),
    CONSTRAINT fk_detalle_compra_tipo FOREIGN KEY (tipo_entrada_id) REFERENCES tipos_entrada (id)
);

CREATE INDEX IF NOT EXISTS ix_detalle_compra_tipo ON detalle_compra (tipo_entrada_id);

INSERT INTO tipos_entrada (nombre, descripcion, precio) VALUES
    ('Adulto', 'Entrada general', 20.00),
    ('Estudiante', 'Con carné estudiantil vigente', 12.00),
    ('Niño', 'Menores de 12 años', 8.00)
ON CONFLICT (nombre) DO NOTHING;
