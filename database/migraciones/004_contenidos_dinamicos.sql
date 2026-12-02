-- =====================================================================
-- Migración 004: contenidos dinámicos administrados por el EMPLEADO.
-- Idempotente: puede ejecutarse varias veces. Sin DROP y sin borrar datos.
-- Los INSERT usan ON CONFLICT (clave) DO NOTHING: nunca sobrescriben lo que
-- un empleado haya modificado. "clave" solo identifica los datos iniciales.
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
