-- =====================================================================
-- Gran Museo Egipcio - Migración 003: módulo de reserva de salas
-- Requiere las migraciones 001 (usuarios) y 002 (tickets).
--
-- Idempotente: puede ejecutarse varias veces. No contiene DROP ni borra datos.
-- Salas, capacidades, precios (USD) y horarios son demostrativos del
-- proyecto académico; no son información oficial del museo.
-- =====================================================================

CREATE TABLE IF NOT EXISTS salas (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre            VARCHAR(100)  NOT NULL,
    descripcion       VARCHAR(1000) NOT NULL,
    capacidad         INTEGER       NOT NULL,
    precio_hora       NUMERIC(10,2) NOT NULL,
    ruta_imagen       VARCHAR(255),
    texto_alternativo VARCHAR(255),
    equipamiento      VARCHAR(500),
    hora_apertura     TIME          NOT NULL,
    hora_cierre       TIME          NOT NULL,
    activo            BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_salas_nombre UNIQUE (nombre),
    CONSTRAINT ck_salas_capacidad CHECK (capacidad > 0),
    CONSTRAINT ck_salas_precio CHECK (precio_hora >= 0),
    CONSTRAINT ck_salas_horario CHECK (hora_cierre > hora_apertura),
    -- Si hay imagen, debe tener texto alternativo.
    CONSTRAINT ck_salas_texto_alternativo CHECK (ruta_imagen IS NULL OR texto_alternativo IS NOT NULL)
);

CREATE TABLE IF NOT EXISTS reservas_salas (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo               VARCHAR(50)   NOT NULL,
    usuario_id           BIGINT        NOT NULL,
    sala_id              BIGINT        NOT NULL,
    fecha_evento         DATE          NOT NULL,
    hora_inicio          TIME          NOT NULL,
    hora_fin             TIME          NOT NULL,
    numero_asistentes    INTEGER       NOT NULL,
    tipo_evento          VARCHAR(100)  NOT NULL,
    motivo_evento        VARCHAR(500)  NOT NULL,
    observaciones        VARCHAR(500),
    precio_hora          NUMERIC(10,2) NOT NULL,
    total                NUMERIC(12,2) NOT NULL,
    estado               VARCHAR(20)   NOT NULL DEFAULT 'PENDIENTE',
    fecha_solicitud      TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    token_operacion      UUID          NOT NULL,
    revisado_por         BIGINT,
    fecha_revision       TIMESTAMPTZ,
    observacion_revision VARCHAR(500),
    CONSTRAINT uq_reservas_salas_codigo UNIQUE (codigo),
    CONSTRAINT uq_reservas_salas_token UNIQUE (token_operacion),
    CONSTRAINT ck_reservas_salas_horario CHECK (hora_fin > hora_inicio),
    CONSTRAINT ck_reservas_salas_asistentes CHECK (numero_asistentes > 0),
    CONSTRAINT ck_reservas_salas_precio CHECK (precio_hora >= 0),
    CONSTRAINT ck_reservas_salas_total CHECK (total >= 0),
    CONSTRAINT ck_reservas_salas_estado CHECK (estado IN ('PENDIENTE', 'APROBADA', 'RECHAZADA')),
    -- Sin ON DELETE CASCADE: el histórico de reservas nunca se borra en cadena.
    CONSTRAINT fk_reservas_salas_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id),
    CONSTRAINT fk_reservas_salas_sala FOREIGN KEY (sala_id) REFERENCES salas (id),
    CONSTRAINT fk_reservas_salas_revisado_por FOREIGN KEY (revisado_por) REFERENCES usuarios (id)
);

CREATE INDEX IF NOT EXISTS ix_reservas_salas_usuario ON reservas_salas (usuario_id);
CREATE INDEX IF NOT EXISTS ix_reservas_salas_sala_fecha ON reservas_salas (sala_id, fecha_evento);
CREATE INDEX IF NOT EXISTS ix_reservas_salas_estado ON reservas_salas (estado);
CREATE INDEX IF NOT EXISTS ix_reservas_salas_fecha_solicitud ON reservas_salas (fecha_solicitud DESC);

-- Imágenes: ilustraciones académicas locales ya existentes (provisionales).
INSERT INTO salas (nombre, descripcion, capacidad, precio_hora, ruta_imagen, texto_alternativo, equipamiento, hora_apertura, hora_cierre) VALUES
    ('Sala de conferencias',
     'Espacio destinado a conferencias, charlas académicas y presentaciones.',
     50, 40.00, '/img/galeria/galerias-interiores.svg',
     'Ilustración académica de un espacio interior del museo',
     'Proyector, pantalla, sistema de audio y asientos', '09:00', '18:00'),
    ('Sala de exposiciones',
     'Espacio destinado a exhibiciones culturales, artísticas y educativas.',
     100, 65.00, '/img/exposiciones/colecciones.svg',
     'Ilustración académica de una colección expuesta',
     'Iluminación, espacios de exhibición y áreas de circulación', '09:00', '18:00'),
    ('Sala de eventos',
     'Espacio destinado a encuentros institucionales, actividades culturales y eventos especiales.',
     150, 90.00, '/img/galeria/gran-escalinata.svg',
     'Ilustración académica de la gran escalinata del museo',
     'Sistema de audio, iluminación y mobiliario adaptable', '09:00', '18:00')
ON CONFLICT (nombre) DO NOTHING;
