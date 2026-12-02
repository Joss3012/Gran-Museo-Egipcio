-- =====================================================================
-- Gran Museo Egipcio - Script consolidado (instalación desde cero)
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

-- ---------------------------------------------------------------------
-- Módulo de tickets (migración 002)
-- ---------------------------------------------------------------------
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

-- ---------------------------------------------------------------------
-- Módulo de reservas de salas (migración 003)
-- ---------------------------------------------------------------------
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

-- =====================================================================
-- Fase 08: contenidos dinámicos (igual que migraciones/004_contenidos_dinamicos.sql)
-- =====================================================================

CREATE TABLE IF NOT EXISTS exposiciones (
    id                  BIGSERIAL PRIMARY KEY,
    clave               VARCHAR(60) UNIQUE,
    nombre              VARCHAR(150) NOT NULL,
    descripcion         VARCHAR(1000) NOT NULL,
    tipo                VARCHAR(20) NOT NULL,
    ruta_imagen         VARCHAR(255) NOT NULL,
    texto_alternativo   VARCHAR(255) NOT NULL,
    disponibilidad      VARCHAR(150) NOT NULL,
    fecha_inicio        DATE,
    fecha_fin           DATE,
    orden_visualizacion INTEGER NOT NULL DEFAULT 0,
    activo              BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT ck_exposiciones_tipo CHECK (tipo IN ('TEMPORAL', 'PERMANENTE')),
    CONSTRAINT ck_exposiciones_fechas CHECK (fecha_inicio IS NULL OR fecha_fin IS NULL OR fecha_fin >= fecha_inicio)
);
CREATE INDEX IF NOT EXISTS ix_exposiciones_tipo_activo ON exposiciones (tipo, activo);

CREATE TABLE IF NOT EXISTS imagenes_galeria (
    id                  BIGSERIAL PRIMARY KEY,
    clave               VARCHAR(60) UNIQUE,
    titulo              VARCHAR(150) NOT NULL,
    descripcion         VARCHAR(1000) NOT NULL,
    ruta_imagen         VARCHAR(255) NOT NULL,
    texto_alternativo   VARCHAR(255) NOT NULL,
    categoria           VARCHAR(30) NOT NULL,
    autor               VARCHAR(150),
    fuente              VARCHAR(255),
    licencia            VARCHAR(150),
    orden_visualizacion INTEGER NOT NULL DEFAULT 0,
    activo              BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT ck_imagenes_galeria_categoria CHECK (categoria IN ('EXPOSICIONES', 'ESCULTURAS', 'ARQUITECTURA', 'ARTEFACTOS'))
);
CREATE INDEX IF NOT EXISTS ix_imagenes_galeria_activo ON imagenes_galeria (activo);

CREATE TABLE IF NOT EXISTS contenidos_historicos (
    id                  BIGSERIAL PRIMARY KEY,
    clave               VARCHAR(60) UNIQUE,
    seccion             VARCHAR(30) NOT NULL,
    titulo              VARCHAR(150) NOT NULL,
    subtitulo           VARCHAR(150),
    descripcion         VARCHAR(2000) NOT NULL,
    ruta_imagen         VARCHAR(255),
    texto_alternativo   VARCHAR(255),
    fuente              VARCHAR(255),
    icono               VARCHAR(30),
    orden_visualizacion INTEGER NOT NULL DEFAULT 0,
    activo              BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT ck_contenidos_historicos_seccion CHECK (seccion IN ('HISTORIA', 'INDICADOR', 'BARCA', 'LEGADO', 'IMAGEN_BARCA'))
);
CREATE INDEX IF NOT EXISTS ix_contenidos_historicos_seccion ON contenidos_historicos (seccion, activo);

CREATE TABLE IF NOT EXISTS modelos_tridimensionales (
    id                 BIGSERIAL PRIMARY KEY,
    clave              VARCHAR(60) UNIQUE,
    nombre             VARCHAR(150) NOT NULL,
    descripcion        VARCHAR(1000) NOT NULL,
    ruta_modelo        VARCHAR(255) NOT NULL,
    ruta_imagen_previa VARCHAR(255) NOT NULL,
    texto_alternativo  VARCHAR(255) NOT NULL,
    autor              VARCHAR(255),
    fuente             VARCHAR(255),
    licencia           VARCHAR(150),
    activo             BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS servicios_museo (
    id                  BIGSERIAL PRIMARY KEY,
    clave               VARCHAR(60) UNIQUE,
    nombre              VARCHAR(150) NOT NULL,
    descripcion         VARCHAR(500) NOT NULL,
    icono               VARCHAR(30) NOT NULL,
    orden_visualizacion INTEGER NOT NULL DEFAULT 0,
    activo              BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS informacion_museo (
    id                  BIGSERIAL PRIMARY KEY,
    clave               VARCHAR(60) NOT NULL UNIQUE,
    icono               VARCHAR(10) NOT NULL,
    etiqueta            VARCHAR(100) NOT NULL,
    titulo              VARCHAR(150) NOT NULL,
    descripcion         VARCHAR(255) NOT NULL,
    nota                VARCHAR(150),
    orden_visualizacion INTEGER NOT NULL DEFAULT 0,
    activo              BOOLEAN NOT NULL DEFAULT TRUE
);

-- ---------------------------------------------------------------------
-- Datos iniciales: los mismos contenidos que antes estaban en listas Java.
-- ---------------------------------------------------------------------

INSERT INTO exposiciones (clave, nombre, descripcion, tipo, ruta_imagen, texto_alternativo, disponibilidad, orden_visualizacion) VALUES
('faraones', 'El legado de los faraones', 'Un recorrido ilustrado por los símbolos de poder, las ceremonias y el gobierno del antiguo Egipto.', 'TEMPORAL', '/img/exposiciones/faraones.svg', 'Ilustración académica de una figura faraónica frente a un templo', 'Muestra demostrativa · Fechas por confirmar', 1),
('arte-funerario', 'Arte para la eternidad', 'Objetos, colores y rituales que expresaban la visión egipcia del viaje hacia la vida eterna.', 'TEMPORAL', '/img/exposiciones/arte-funerario.svg', 'Ilustración académica de una máscara funeraria egipcia', 'Muestra demostrativa · Fechas por confirmar', 2),
('jeroglificos', 'Voces escritas en piedra', 'Una introducción visual a los jeroglíficos, sus formas y su valor para comprender la historia.', 'TEMPORAL', '/img/exposiciones/jeroglificos.svg', 'Ilustración académica de jeroglíficos sobre piedra', 'Muestra demostrativa · Fechas por confirmar', 3),
('tutankamon', 'Tesoros de Tutankamón', 'Una propuesta visual sobre el ajuar, el arte y los símbolos asociados al joven faraón.', 'PERMANENTE', '/img/exposiciones/tutankamon.svg', 'Ilustración académica de los tesoros de Tutankamón', 'Colección propuesta para el proyecto académico', 1),
('ramses-ii', 'Estatua de Ramsés II', 'Una mirada a la monumentalidad y al legado político de uno de los faraones más reconocidos.', 'PERMANENTE', '/img/exposiciones/ramses-ii.svg', 'Ilustración académica de una estatua monumental de Ramsés II', 'Colección propuesta para el proyecto académico', 2),
('barca-solar', 'Barca solar de Keops', 'Una representación de la embarcación ceremonial y su relación con el viaje solar del faraón.', 'PERMANENTE', '/img/exposiciones/barca-solar.svg', 'Ilustración académica de la barca solar de Keops', 'Colección propuesta para el proyecto académico', 3),
('colecciones', 'Colecciones del antiguo Egipto', 'Piezas demostrativas que conectan la vida cotidiana, la artesanía y las creencias de distintas dinastías.', 'PERMANENTE', '/img/exposiciones/colecciones.svg', 'Ilustración académica de vasijas y objetos del antiguo Egipto', 'Colección propuesta para el proyecto académico', 4)
ON CONFLICT (clave) DO NOTHING;

INSERT INTO imagenes_galeria (clave, titulo, descripcion, ruta_imagen, texto_alternativo, categoria, orden_visualizacion) VALUES
('tesoros-tutankamon', 'Tesoros de Tutankamón', 'Una selección visual inspirada en el legado funerario del joven faraón.', '/img/exposiciones/tutankamon.svg', 'Ilustración académica de los tesoros de Tutankamón', 'EXPOSICIONES', 1),
('colecciones-antiguo-egipto', 'Colecciones del antiguo Egipto', 'Objetos representativos que recorren distintos periodos de la civilización egipcia.', '/img/exposiciones/colecciones.svg', 'Ilustración académica de una colección del antiguo Egipto', 'EXPOSICIONES', 2),
('arte-funerario', 'Exposición de arte funerario', 'Símbolos y formas asociados con las creencias egipcias sobre la vida eterna.', '/img/exposiciones/arte-funerario.svg', 'Ilustración académica de una exposición de arte funerario egipcio', 'EXPOSICIONES', 3),
('ramses-ii', 'Estatua de Ramsés II', 'Representación monumental inspirada en uno de los faraones más reconocidos de Egipto.', '/img/exposiciones/ramses-ii.svg', 'Ilustración académica de la estatua de Ramsés II', 'ESCULTURAS', 4),
('esculturas-faraones', 'Esculturas de faraones', 'Retratos idealizados que comunicaban autoridad, permanencia y vínculo con lo divino.', '/img/exposiciones/faraones.svg', 'Ilustración académica de esculturas de faraones egipcios', 'ESCULTURAS', 5),
('divinidades-egipcias', 'Divinidades egipcias', 'Figuras simbólicas inspiradas en el amplio universo religioso del antiguo Egipto.', '/img/galeria/divinidades.svg', 'Ilustración académica de divinidades del antiguo Egipto', 'ESCULTURAS', 6),
('fachada-museo', 'Fachada del museo', 'Una interpretación geométrica de la entrada y la escala monumental del museo.', '/img/galeria/fachada-museo.svg', 'Ilustración académica de la fachada de un museo egipcio', 'ARQUITECTURA', 7),
('gran-escalinata', 'Gran escalinata', 'Recorrido ascendente concebido como encuentro entre arquitectura y piezas monumentales.', '/img/galeria/gran-escalinata.svg', 'Ilustración académica de una gran escalinata de museo', 'ARQUITECTURA', 8),
('galerias-interiores', 'Galerías interiores', 'Espacios expositivos inspirados en la luz, el ritmo y los materiales del paisaje egipcio.', '/img/galeria/galerias-interiores.svg', 'Ilustración académica de galerías interiores de museo', 'ARQUITECTURA', 9),
('mascara-funeraria', 'Máscara funeraria', 'Pieza ilustrada inspirada en los objetos ceremoniales destinados a preservar la memoria.', '/img/galeria/mascara-tutankamon.svg', 'Ilustración académica de una máscara funeraria egipcia', 'ARTEFACTOS', 10),
('barca-solar-keops', 'Barca solar de Keops', 'Embarcación ceremonial asociada simbólicamente con el viaje solar y la eternidad.', '/img/exposiciones/barca-solar.svg', 'Ilustración académica de la barca solar de Keops', 'ARTEFACTOS', 11),
('papiros-jeroglificos', 'Papiros y jeroglíficos', 'Signos y soportes que preservaron relatos, administración y conocimiento durante siglos.', '/img/exposiciones/jeroglificos.svg', 'Ilustración académica de papiros y jeroglíficos egipcios', 'ARTEFACTOS', 12)
ON CONFLICT (clave) DO NOTHING;

INSERT INTO contenidos_historicos (clave, seccion, titulo, subtitulo, descripcion, ruta_imagen, texto_alternativo, fuente, icono, orden_visualizacion) VALUES
('origen', 'HISTORIA', 'Origen y propósito', NULL, 'Ubicado a unos dos kilómetros de las pirámides de Guiza, el museo reúne colecciones que abarcan desde el periodo predinástico hasta la Antigüedad tardía. Su inauguración oficial se celebró el 1 de noviembre de 2025.', NULL, NULL, 'Wikipedia, «Grand Egyptian Museum» (consultado el 30/11/2026)', NULL, 1),
('arquitectura', 'HISTORIA', 'Arquitectura', NULL, 'El edificio fue diseñado por los arquitectos Róisín Heneghan y Shih-Fu Peng. Su gran atrio, con techo de vidrio y fachada transparente, recibe al visitante con la estatua colosal de Ramsés II, y una gran escalinata con estatuas reales conduce hacia las galerías.', NULL, NULL, 'Wikipedia, «Grand Egyptian Museum» (consultado el 30/11/2026)', NULL, 2),
('preservacion', 'HISTORIA', 'Preservación del patrimonio', NULL, 'Por primera vez, la colección completa de Tutankamón se exhibe en un solo lugar, junto a miles de piezas que se presentan al público por primera vez.', NULL, NULL, 'Wikipedia, «Grand Egyptian Museum» (consultado el 30/11/2026)', NULL, 3),
('piezas', 'INDICADOR', 'Más de 100.000', 'Piezas arqueológicas estimadas', 'Total aproximado de objetos reunidos en el museo.', NULL, NULL, 'Wikipedia, «Grand Egyptian Museum» (consultado el 30/11/2026)', NULL, 1),
('galerias', 'INDICADOR', '12', 'Galerías principales', 'Salas permanentes que recorren la historia del antiguo Egipto.', NULL, NULL, 'Wikipedia, «Grand Egyptian Museum» (consultado el 30/11/2026)', NULL, 2),
('hallazgo', 'BARCA', 'Un hallazgo documentado', NULL, 'En 1954, Kamal el-Mallakh descubrió la barca sellada en una fosa junto a la Gran Pirámide de Guiza, intacta desde la época del faraón Keops. Fue una de las dos barcas halladas ese año.', NULL, NULL, 'Wikipedia, «Khufu ship» (consultado el 30/11/2026)', NULL, 1),
('construccion', 'BARCA', 'Técnicas de construcción', NULL, 'Construida principalmente con madera de cedro del Líbano, la embarcación, de unos 43,4 metros, se encontró desmontada en 1.224 piezas ordenadas lógicamente. El restaurador Ahmed Youssef Moustafa dirigió su reconstrucción, que permite estudiar cómo se ensamblaban los grandes barcos egipcios.', NULL, NULL, 'Wikipedia, «Khufu ship» (consultado el 30/11/2026)', NULL, 2),
('simbolismo', 'BARCA', 'Significado simbólico (interpretación)', NULL, 'Se cree que los antiguos egipcios la concebían como un navío ritual para llevar al rey resucitado a través de los cielos junto al dios Ra. Sin embargo, presenta señales de uso en el agua, por lo que también se plantea que pudo transportar el cuerpo embalsamado del faraón. Su función exacta sigue en debate.', NULL, NULL, 'Wikipedia, «Khufu ship» (consultado el 30/11/2026)', NULL, 3),
('conservacion', 'BARCA', 'Conservación', NULL, 'En agosto de 2021 la barca fue trasladada al Gran Museo Egipcio, donde se conserva y exhibe como uno de los testimonios mejor preservados de la arquitectura naval del antiguo Egipto.', NULL, NULL, 'Wikipedia, «Khufu ship» (consultado el 30/11/2026)', NULL, 4),
('legado-preservacion', 'LEGADO', 'Preservación del patrimonio', NULL, 'Conservar las piezas en condiciones adecuadas para que las próximas generaciones puedan conocerlas.', NULL, NULL, NULL, 'preservacion', 1),
('legado-difusion', 'LEGADO', 'Difusión cultural', NULL, 'Acercar la historia del antiguo Egipto a visitantes de todo el mundo mediante exposiciones accesibles.', NULL, NULL, NULL, 'difusion', 2),
('legado-educacion', 'LEGADO', 'Educación e investigación', NULL, 'Ofrecer recursos para estudiantes e investigadores que amplían el conocimiento sobre esta civilización.', NULL, NULL, NULL, 'educacion', 3),
('imagen-barca', 'IMAGEN_BARCA', 'Ilustración de la barca solar', NULL, 'Ilustración académica provisional; se reemplazará por una fotografía con licencia verificada.', '/img/exposiciones/barca-solar.svg', 'Ilustración de una barca solar egipcia de madera con proa y popa elevadas', NULL, NULL, 1)
ON CONFLICT (clave) DO NOTHING;

INSERT INTO modelos_tridimensionales (clave, nombre, descripcion, ruta_modelo, ruta_imagen_previa, texto_alternativo, autor, fuente, licencia) VALUES
('barca-solar-ilustrativa', 'Barca solar de Keops (modelo ilustrativo)', 'Modelo 3D estilizado de una barca funeraria egipcia con casco de extremos elevados en forma de papiro, una cabina central, un toldo en la proa, diez remos y dos timones en la popa. Es una interpretación simplificada creada para este proyecto y no una réplica arqueológica exacta.', '/models/historia/barca-solar-keops.glb', '/img/historia/barca-solar-previa.webp', 'Vista previa del modelo 3D ilustrativo de la barca solar de Keops', 'Proyecto académico Gran Museo Egipcio (modelo generado por código)', 'tools/generar-barca-solar.mjs', NULL)
ON CONFLICT (clave) DO NOTHING;

INSERT INTO servicios_museo (clave, nombre, descripcion, icono, orden_visualizacion) VALUES
('tienda', 'Tienda de recuerdos', 'Espacio propuesto con publicaciones y recuerdos inspirados en las colecciones.', 'shopping-bag', 1),
('lengua-senas', 'Atención en lengua de señas', 'Servicio de acompañamiento inclusivo propuesto para el proyecto académico.', 'sign-language', 2),
('accesibilidad-visual', 'Accesibilidad visual', 'Recursos y asistencia propuestos para visitantes con discapacidad visual.', 'accessibility', 3),
('visitas-guiadas', 'Visitas guiadas', 'Recorridos temáticos propuestos para descubrir las historias detrás de cada colección.', 'compass', 4)
ON CONFLICT (clave) DO NOTHING;

INSERT INTO informacion_museo (clave, icono, etiqueta, titulo, descripcion, nota, orden_visualizacion) VALUES
('horario', '◷', 'Horario demostrativo', 'Todos los días', '9:00 a 18:00', 'Sujeto a confirmación oficial', 1),
('ubicacion', '◉', 'Ubicación de referencia', 'Guiza, Egipto', 'Cercanías de las pirámides', 'Consulta el acceso oficial', 2),
('ultimo-ingreso', '⌛', 'Ingreso demostrativo', 'Hasta las 17:00', 'Planifica tiempo para el recorrido', 'Horario no oficial', 3),
('visitas-especiales', '✦', 'Experiencias propuestas', 'Visitas especiales', 'Eventos y recorridos temáticos', 'Programación demostrativa', 4)
ON CONFLICT (clave) DO NOTHING;

-- =====================================================================
-- Fase 10: auditoría integral (igual que migraciones/005_auditoria_integral.sql)
-- =====================================================================
ALTER TABLE bitacora ADD COLUMN IF NOT EXISTS rol_responsable VARCHAR(30);
CREATE INDEX IF NOT EXISTS ix_bitacora_rol_responsable ON bitacora (rol_responsable);
CREATE INDEX IF NOT EXISTS ix_bitacora_ip_cliente ON bitacora (ip_cliente);

-- =====================================================================
-- Imágenes reales de la web (igual que migraciones/006_imagenes_web.sql)
-- =====================================================================
-- Fotografías reales de Wikimedia Commons (licencias libres) en lugar de las
-- ilustraciones SVG. Créditos completos: docs/creditos-imagenes.md y página /creditos.
-- Idempotente: solo actualiza datos (rutas, textos alternativos y créditos).
UPDATE exposiciones SET ruta_imagen = '/img/exposiciones/faraones.jpg', texto_alternativo = 'Estatuas colosales de Ramsés II en la fachada del templo de Abu Simbel', descripcion = 'Un recorrido por los símbolos de poder, las ceremonias y el gobierno del antiguo Egipto.' WHERE clave = 'faraones';
UPDATE exposiciones SET ruta_imagen = '/img/exposiciones/arte-funerario.jpg', texto_alternativo = 'Sarcófago pintado de Tetet, de las dinastías XXII a XXIV' WHERE clave = 'arte-funerario';
UPDATE exposiciones SET ruta_imagen = '/img/exposiciones/jeroglificos.jpg', texto_alternativo = 'Muro del templo de Karnak cubierto de jeroglíficos tallados' WHERE clave = 'jeroglificos';
UPDATE exposiciones SET ruta_imagen = '/img/exposiciones/tutankamon.jpg', texto_alternativo = 'Trono dorado de Tutankamón con incrustaciones de colores' WHERE clave = 'tutankamon';
UPDATE exposiciones SET ruta_imagen = '/img/exposiciones/ramses-ii.jpg', texto_alternativo = 'Estatua colosal de Ramsés II en el atrio del Gran Museo Egipcio' WHERE clave = 'ramses-ii';
UPDATE exposiciones SET ruta_imagen = '/img/exposiciones/barca-solar.jpg', texto_alternativo = 'Barca solar de Keops exhibida en el Gran Museo Egipcio' WHERE clave = 'barca-solar';
UPDATE exposiciones SET ruta_imagen = '/img/exposiciones/colecciones.jpg', texto_alternativo = 'Sala del Museo Egipcio de El Cairo con vitrinas y piezas antiguas' WHERE clave = 'colecciones';
UPDATE imagenes_galeria SET ruta_imagen = '/img/exposiciones/tutankamon.jpg', texto_alternativo = 'Trono dorado de Tutankamón con incrustaciones de colores', autor = 'Yveke', fuente = 'https://commons.wikimedia.org/wiki/File:Tutankhamun_throne.jpg', licencia = 'CC BY-SA 2.0', descripcion = 'Trono dorado hallado en la tumba del joven faraón, parte de su ajuar funerario.' WHERE clave = 'tesoros-tutankamon';
UPDATE imagenes_galeria SET ruta_imagen = '/img/exposiciones/colecciones.jpg', texto_alternativo = 'Sala del Museo Egipcio de El Cairo con vitrinas y piezas antiguas', autor = 'Шухрат Саъдиев', fuente = 'https://commons.wikimedia.org/wiki/File:Egyptian_Museum_Halls_(Cairo)_02.jpg', licencia = 'CC BY-SA 4.0' WHERE clave = 'colecciones-antiguo-egipto';
UPDATE imagenes_galeria SET ruta_imagen = '/img/exposiciones/arte-funerario.jpg', texto_alternativo = 'Sarcófago pintado de Tetet, de las dinastías XXII a XXIV', autor = 'sailko', fuente = 'https://commons.wikimedia.org/wiki/File:Xxii-xxiv_dinastia,_sarcofago_di_tetet,_01.JPG', licencia = 'CC BY-SA 3.0' WHERE clave = 'arte-funerario';
UPDATE imagenes_galeria SET ruta_imagen = '/img/exposiciones/ramses-ii.jpg', texto_alternativo = 'Estatua colosal de Ramsés II en el atrio del Gran Museo Egipcio', autor = 'Slyronit', fuente = 'https://commons.wikimedia.org/wiki/File:Statue_of_Ramesses_II_at_the_Grand_Egyptian_Museum.jpg', licencia = 'CC BY-SA 4.0', descripcion = 'Estatua colosal de granito de Ramsés II, ubicada en el atrio del Gran Museo Egipcio.' WHERE clave = 'ramses-ii';
UPDATE imagenes_galeria SET ruta_imagen = '/img/exposiciones/faraones.jpg', texto_alternativo = 'Estatuas colosales de Ramsés II en la fachada del templo de Abu Simbel', autor = 'Diego Delso', fuente = 'https://commons.wikimedia.org/wiki/File:Templo_de_Rams%C3%A9s_II,_Abu_Simbel,_Egipto,_2022-04-02,_DD_03.jpg', licencia = 'CC BY-SA 4.0', descripcion = 'Colosos de Ramsés II tallados en la roca del templo de Abu Simbel.' WHERE clave = 'esculturas-faraones';
UPDATE imagenes_galeria SET ruta_imagen = '/img/galeria/divinidades.jpg', texto_alternativo = 'Estatua de piedra de la diosa Sekhmet con cabeza de leona', autor = 'Gary Todd', fuente = 'https://commons.wikimedia.org/wiki/File:Ancient_Egypt_Stone_Statue_of_Sekhmet.jpg', licencia = 'CC0', descripcion = 'Estatua de Sekhmet, diosa con cabeza de leona asociada a la guerra y la curación.' WHERE clave = 'divinidades-egipcias';
UPDATE imagenes_galeria SET ruta_imagen = '/img/galeria/fachada-museo.jpg', texto_alternativo = 'Entrada principal del Gran Museo Egipcio bajo un cielo despejado', autor = 'فاطمة ايمن', fuente = 'https://commons.wikimedia.org/wiki/File:Entrance_to_Tha_Grand_Egyptian_Museum.jpg', licencia = 'CC0', descripcion = 'Entrada del museo, con una fachada de triángulos que evoca las pirámides de Guiza.' WHERE clave = 'fachada-museo';
UPDATE imagenes_galeria SET ruta_imagen = '/img/galeria/gran-escalinata.jpg', texto_alternativo = 'Gran escalinata del Gran Museo Egipcio con estatuas faraónicas a ambos lados', autor = 'Richard Mortel from Riyadh, Saudi Arabia', fuente = 'https://commons.wikimedia.org/wiki/File:Grand_Staircase_(GEM).jpg', licencia = 'CC BY 2.0' WHERE clave = 'gran-escalinata';
UPDATE imagenes_galeria SET ruta_imagen = '/img/galeria/galerias-interiores.jpg', texto_alternativo = 'Capilla funeraria con paredes pintadas exhibida en el Gran Museo Egipcio', autor = 'Alena Belova for Exhibo', fuente = 'https://commons.wikimedia.org/wiki/File:Grand_Egyptian_Museum_-_Painted_tomb_chapel_interior.jpg', licencia = 'CC BY-SA 4.0', descripcion = 'Capilla funeraria pintada que se exhibe en las galerías interiores del museo.' WHERE clave = 'galerias-interiores';
UPDATE imagenes_galeria SET ruta_imagen = '/img/galeria/mascara-tutankamon.jpg', texto_alternativo = 'Máscara funeraria de oro de Tutankamón', autor = 'Roland Unger', fuente = 'https://commons.wikimedia.org/wiki/File:CairoEgMuseumTaaMaskMostlyPhotographed.jpg', licencia = 'Public domain', descripcion = 'Máscara de oro que cubría el rostro de la momia de Tutankamón.' WHERE clave = 'mascara-funeraria';
UPDATE imagenes_galeria SET ruta_imagen = '/img/exposiciones/barca-solar.jpg', texto_alternativo = 'Barca solar de Keops exhibida en el Gran Museo Egipcio', autor = 'Alena Belova for Exhibo', fuente = 'https://commons.wikimedia.org/wiki/File:Grand_Egyptian_Museum_-_Khufu_ship.jpg', licencia = 'CC BY-SA 4.0' WHERE clave = 'barca-solar-keops';
UPDATE imagenes_galeria SET ruta_imagen = '/img/exposiciones/jeroglificos.jpg', texto_alternativo = 'Muro del templo de Karnak cubierto de jeroglíficos tallados', autor = 'Mmelouk', fuente = 'https://commons.wikimedia.org/wiki/File:Karnak_temple_wall_hieroglyphic_script.jpg', licencia = 'CC BY-SA 4.0' WHERE clave = 'papiros-jeroglificos';
UPDATE salas SET ruta_imagen = '/img/galeria/galerias-interiores.jpg', texto_alternativo = 'Capilla funeraria con paredes pintadas exhibida en el Gran Museo Egipcio' WHERE ruta_imagen = '/img/galeria/galerias-interiores.svg';
UPDATE salas SET ruta_imagen = '/img/exposiciones/colecciones.jpg', texto_alternativo = 'Sala del Museo Egipcio de El Cairo con vitrinas y piezas antiguas' WHERE ruta_imagen = '/img/exposiciones/colecciones.svg';
UPDATE salas SET ruta_imagen = '/img/galeria/gran-escalinata.jpg', texto_alternativo = 'Gran escalinata del Gran Museo Egipcio con estatuas faraónicas a ambos lados' WHERE ruta_imagen = '/img/galeria/gran-escalinata.svg';
UPDATE contenidos_historicos SET titulo = 'Fotografía de la barca solar', descripcion = 'Barca solar de Keops en el Gran Museo Egipcio. Foto: Alena Belova for Exhibo (CC BY-SA 4.0), Wikimedia Commons.', ruta_imagen = '/img/exposiciones/barca-solar.jpg', texto_alternativo = 'Barca solar de Keops exhibida en el Gran Museo Egipcio', fuente = 'https://commons.wikimedia.org/wiki/File:Grand_Egyptian_Museum_-_Khufu_ship.jpg' WHERE clave = 'imagen-barca';
UPDATE modelos_tridimensionales SET ruta_imagen_previa = '/img/historia/barca-solar-previa.jpg' WHERE ruta_imagen_previa = '/img/historia/barca-solar-previa.webp';
-- Registros creados por el empleado que apuntaban a una ilustración eliminada.
UPDATE exposiciones SET ruta_imagen = '/img/galeria/fachada-museo.jpg' WHERE ruta_imagen = '/img/galeria/fachada-museo.svg';
UPDATE imagenes_galeria SET ruta_imagen = '/img/galeria/fachada-museo.jpg' WHERE ruta_imagen = '/img/galeria/fachada-museo.svg';
UPDATE contenidos_historicos SET ruta_imagen = '/img/galeria/fachada-museo.jpg' WHERE ruta_imagen = '/img/galeria/fachada-museo.svg';
UPDATE exposiciones SET ruta_imagen = '/img/galeria/gran-escalinata.jpg' WHERE ruta_imagen = '/img/galeria/gran-escalinata.svg';
UPDATE imagenes_galeria SET ruta_imagen = '/img/galeria/gran-escalinata.jpg' WHERE ruta_imagen = '/img/galeria/gran-escalinata.svg';
UPDATE contenidos_historicos SET ruta_imagen = '/img/galeria/gran-escalinata.jpg' WHERE ruta_imagen = '/img/galeria/gran-escalinata.svg';
UPDATE exposiciones SET ruta_imagen = '/img/galeria/galerias-interiores.jpg' WHERE ruta_imagen = '/img/galeria/galerias-interiores.svg';
UPDATE imagenes_galeria SET ruta_imagen = '/img/galeria/galerias-interiores.jpg' WHERE ruta_imagen = '/img/galeria/galerias-interiores.svg';
UPDATE contenidos_historicos SET ruta_imagen = '/img/galeria/galerias-interiores.jpg' WHERE ruta_imagen = '/img/galeria/galerias-interiores.svg';
UPDATE exposiciones SET ruta_imagen = '/img/galeria/divinidades.jpg' WHERE ruta_imagen = '/img/galeria/divinidades.svg';
UPDATE imagenes_galeria SET ruta_imagen = '/img/galeria/divinidades.jpg' WHERE ruta_imagen = '/img/galeria/divinidades.svg';
UPDATE contenidos_historicos SET ruta_imagen = '/img/galeria/divinidades.jpg' WHERE ruta_imagen = '/img/galeria/divinidades.svg';
UPDATE exposiciones SET ruta_imagen = '/img/galeria/mascara-tutankamon.jpg' WHERE ruta_imagen = '/img/galeria/mascara-tutankamon.svg';
UPDATE imagenes_galeria SET ruta_imagen = '/img/galeria/mascara-tutankamon.jpg' WHERE ruta_imagen = '/img/galeria/mascara-tutankamon.svg';
UPDATE contenidos_historicos SET ruta_imagen = '/img/galeria/mascara-tutankamon.jpg' WHERE ruta_imagen = '/img/galeria/mascara-tutankamon.svg';
UPDATE exposiciones SET ruta_imagen = '/img/exposiciones/ramses-ii.jpg' WHERE ruta_imagen = '/img/exposiciones/ramses-ii.svg';
UPDATE imagenes_galeria SET ruta_imagen = '/img/exposiciones/ramses-ii.jpg' WHERE ruta_imagen = '/img/exposiciones/ramses-ii.svg';
UPDATE contenidos_historicos SET ruta_imagen = '/img/exposiciones/ramses-ii.jpg' WHERE ruta_imagen = '/img/exposiciones/ramses-ii.svg';
UPDATE exposiciones SET ruta_imagen = '/img/exposiciones/barca-solar.jpg' WHERE ruta_imagen = '/img/exposiciones/barca-solar.svg';
UPDATE imagenes_galeria SET ruta_imagen = '/img/exposiciones/barca-solar.jpg' WHERE ruta_imagen = '/img/exposiciones/barca-solar.svg';
UPDATE contenidos_historicos SET ruta_imagen = '/img/exposiciones/barca-solar.jpg' WHERE ruta_imagen = '/img/exposiciones/barca-solar.svg';
UPDATE exposiciones SET ruta_imagen = '/img/exposiciones/tutankamon.jpg' WHERE ruta_imagen = '/img/exposiciones/tutankamon.svg';
UPDATE imagenes_galeria SET ruta_imagen = '/img/exposiciones/tutankamon.jpg' WHERE ruta_imagen = '/img/exposiciones/tutankamon.svg';
UPDATE contenidos_historicos SET ruta_imagen = '/img/exposiciones/tutankamon.jpg' WHERE ruta_imagen = '/img/exposiciones/tutankamon.svg';
UPDATE exposiciones SET ruta_imagen = '/img/exposiciones/arte-funerario.jpg' WHERE ruta_imagen = '/img/exposiciones/arte-funerario.svg';
UPDATE imagenes_galeria SET ruta_imagen = '/img/exposiciones/arte-funerario.jpg' WHERE ruta_imagen = '/img/exposiciones/arte-funerario.svg';
UPDATE contenidos_historicos SET ruta_imagen = '/img/exposiciones/arte-funerario.jpg' WHERE ruta_imagen = '/img/exposiciones/arte-funerario.svg';
UPDATE exposiciones SET ruta_imagen = '/img/exposiciones/jeroglificos.jpg' WHERE ruta_imagen = '/img/exposiciones/jeroglificos.svg';
UPDATE imagenes_galeria SET ruta_imagen = '/img/exposiciones/jeroglificos.jpg' WHERE ruta_imagen = '/img/exposiciones/jeroglificos.svg';
UPDATE contenidos_historicos SET ruta_imagen = '/img/exposiciones/jeroglificos.jpg' WHERE ruta_imagen = '/img/exposiciones/jeroglificos.svg';
UPDATE exposiciones SET ruta_imagen = '/img/exposiciones/colecciones.jpg' WHERE ruta_imagen = '/img/exposiciones/colecciones.svg';
UPDATE imagenes_galeria SET ruta_imagen = '/img/exposiciones/colecciones.jpg' WHERE ruta_imagen = '/img/exposiciones/colecciones.svg';
UPDATE contenidos_historicos SET ruta_imagen = '/img/exposiciones/colecciones.jpg' WHERE ruta_imagen = '/img/exposiciones/colecciones.svg';
UPDATE exposiciones SET ruta_imagen = '/img/exposiciones/faraones.jpg' WHERE ruta_imagen = '/img/exposiciones/faraones.svg';
UPDATE imagenes_galeria SET ruta_imagen = '/img/exposiciones/faraones.jpg' WHERE ruta_imagen = '/img/exposiciones/faraones.svg';
UPDATE contenidos_historicos SET ruta_imagen = '/img/exposiciones/faraones.jpg' WHERE ruta_imagen = '/img/exposiciones/faraones.svg';
