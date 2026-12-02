# Fase 02 — Galería de imágenes: diseño

## Intención

Implementar exclusivamente la galería pública del proyecto Gran Museo Egipcio
sin reinicializar la aplicación ni alterar innecesariamente el Home. La página
debe cumplir RF-09: mostrar imágenes categorizadas y permitir ampliarlas en un
Lightbox accesible. El resultado debe ser atractivo, fácil de explicar por un
estudiante y estar preparado para sustituir los datos demostrativos por
persistencia y gestión de empleados en fases posteriores.

## Estado de partida

- La aplicación usa Java 17, Spring Boot 3.5.16, Spring MVC, Thymeleaf,
  Bootstrap 5.3.8 WebJar, JavaScript puro y empaquetado WAR.
- El paquete base es `com.museo.egipcio` y la inyección se realiza por
  constructor.
- Navbar, head, footer, tokens visuales, foco, fallback sin JavaScript y
  recursos locales ya existen y deben reutilizarse.
- `/galeria` y `/galeria/` pertenecen actualmente a
  `ModuloPendienteController`; ambas rutas deben retirarse de ese controlador
  antes de crear el controlador definitivo.
- Hay siete ilustraciones académicas en `static/img/exposiciones/` que pueden
  reutilizarse sin duplicarlas.

## Objetivos

- Servir `/galeria` y `/galeria/` mediante un controlador MVC definitivo.
- Renderizar doce imágenes activas desde un servicio Java mediante Thymeleaf.
- Ofrecer cuatro categorías: Exposiciones, Esculturas, Arquitectura y
  Artefactos; “Todas” será solo una opción de interfaz.
- Filtrar sin recargar la página, actualizar el contador y gestionar un estado
  vacío accesible.
- Usar un único Bootstrap Modal como Lightbox, con anterior, siguiente,
  cerrar, posición y navegación por teclado.
- Respetar el filtro activo dentro del Lightbox.
- Conservar la identidad visual, responsividad, accesibilidad, rutas relativas
  al contexto y funcionamiento del Home.

## No objetivos

- No se implementarán CRUD, subida de archivos, autenticación, autorización,
  auditoría, JPA, PostgreSQL ni paneles administrativos.
- No se incorporarán fotografías externas, URLs remotas, visores 3D, videos,
  jQuery ni librerías de Masonry o Lightbox.
- No se modificarán el contenido ni la composición visual del Home.
- No se avanzará a Historia u otro módulo.

## Enfoques considerados

### Elegido: servicio Java + atributos `data-*` + un Modal reutilizable

`GaleriaService` proporciona modelos tipados; Thymeleaf genera tarjetas y
metadatos seguros; `galeria.js` filtra los elementos existentes y rellena un
único Modal Bootstrap mediante `textContent`. Este enfoque aprovecha la pila
actual, evita dependencias y deja una separación clara entre datos, vista e
interacción.

### Descartado: un modal por fotografía

Sería más directo al principio, pero duplicaría doce estructuras complejas,
haría más difícil respetar el filtro activo y contradice el requisito de un
único visor reutilizable.

### Descartado: visor completamente personalizado

Permitiría control total, pero duplicaría gestión de foco, Escape, backdrop y
accesibilidad que Bootstrap ya resuelve. Añadiría complejidad sin beneficio
para este módulo académico.

## Arquitectura

### `CategoriaGaleria`

Enum con `EXPOSICIONES`, `ESCULTURAS`, `ARQUITECTURA` y `ARTEFACTOS`. Cada valor
expone una etiqueta española y un identificador estable en minúsculas para los
atributos `data-*`. No incluirá “Todas”.

### `ImagenGaleria`

Modelo Java sin JPA con estos campos:

- `id`, `titulo`, `descripcion`, `rutaImagen`, `textoAlternativo`.
- `categoria` de tipo `CategoriaGaleria`.
- `autor`, `fuente` y `licencia`, opcionales y nunca inventados.
- `activo` para controlar su publicación.

El constructor rechazará valores nulos o vacíos en los campos obligatorios y
permitirá `null` en los tres metadatos opcionales.

### `GaleriaService`

Servicio Spring con una colección inmutable demostrativa. Expondrá:

- `obtenerImagenesActivas()`: solo elementos con `activo=true`.
- `obtenerCategorias()`: los cuatro valores del enum en orden de interfaz.

El controlador dependerá únicamente de estos métodos, por lo que una futura
implementación con repositorios podrá conservar el contrato de la vista.

### `GaleriaController`

Atenderá GET `/galeria` y `/galeria/`, inyectará `GaleriaService` por
constructor y enviará `imagenes`, `categorias`, `totalImagenes` y
`paginaActiva="galeria"`. Retornará `galeria`.

### Integración de la ruta provisional

`galeria` se eliminará tanto del mapa como de la expresión restringida de
`ModuloPendienteController`. Su prueba parametrizada dejará de incluirla. Una
prueba propia comprobará ambas variantes de la ruta definitiva y el estado
activo de navegación.

## Contenido demostrativo

Se mostrarán tres imágenes por categoría. Los siete SVG existentes se
reutilizarán y se crearán cinco ilustraciones locales nuevas:

| Categoría | Elementos | Recurso |
| --- | --- | --- |
| Exposiciones | Tesoros de Tutankamón; Colecciones del antiguo Egipto; Exposición de arte funerario | tres SVG existentes |
| Esculturas | Estatua de Ramsés II; Esculturas de faraones; Divinidades egipcias | dos existentes y `divinidades.svg` nuevo |
| Arquitectura | Fachada del museo; Gran escalinata; Galerías interiores | tres SVG nuevos |
| Artefactos | Máscara funeraria; Barca solar de Keops; Papiros y jeroglíficos | un SVG nuevo y dos existentes |

Los cinco archivos nuevos vivirán en `static/img/galeria/`. Todos los recursos
se identificarán en la documentación como ilustraciones académicas locales
provisionales. Autor, fuente y licencia permanecerán ausentes mientras no haya
datos verificables.

## Interfaz

### Encabezado

Cabecera compacta azul oscuro con breadcrumb `Inicio / Galería`, eyebrow
“Explora nuestro patrimonio”, un solo H1 “Galería de imágenes” y la descripción
“Descubre los tesoros, monumentos y maravillas que cuentan la historia del
antiguo Egipto”. El breadcrumb de Inicio usará `th:href="@{/}"`.

### Filtros y contador

“Todas” se renderiza explícitamente como filtro de interfaz y las demás
opciones se generan desde `categorias`. Cada botón utiliza `data-categoria`,
`aria-pressed` y texto visible; la selección añade fondo dorado y un símbolo
adicional, por lo que no depende solo del color. El contador usa
`aria-live="polite"` y parte en “Mostrando 12 imágenes”.

Al filtrar, JavaScript asigna `hidden` a las tarjetas no coincidentes. Así no
permanecen enfocables ni expuestas en el árbol accesible. Los botones se
distribuyen en varias filas en pantallas estrechas.

### Cuadrícula

CSS Grid mobile-first: una columna hasta 575 px, dos desde 576 px y tres desde
992 px. Las tarjetas mantienen orden DOM y de teclado idénticos. Cada tarjeta
es un botón con imagen, título, categoría e indicador de ampliar; el texto es
siempre visible, no solo en hover. Las imágenes usan dimensiones explícitas,
`loading="lazy"`, relación reservada y `object-fit: cover`.

La composición será editorial mediante variaciones moderadas de proporción en
CSS, sin cambiar el orden ni usar Masonry. `prefers-reduced-motion` desactiva
zoom y transiciones decorativas.

### Lightbox

Un único Modal Bootstrap oscuro contiene:

- imagen con `object-fit: contain`;
- categoría, título y descripción;
- bloque de créditos oculto cuando los metadatos no existan;
- posición “N de M”;
- botones cerrar, anterior y siguiente.

Cada tarjeta aporta los datos mediante atributos `data-*` resueltos por
Thymeleaf. JavaScript actualiza nodos solo con `textContent` y propiedades DOM;
no usa `innerHTML`. Anterior y siguiente recorren exclusivamente las tarjetas
no ocultas, se deshabilitan en los extremos y ambos quedan deshabilitados si
solo existe una imagen.

Bootstrap gestiona Escape y el foco del Modal. El script conserva además el
botón de origen y le devuelve el foco al evento `hidden.bs.modal`. Flecha
izquierda y derecha navegan solo mientras el visor está abierto. Enter y
espacio funcionan mediante el comportamiento nativo del botón de tarjeta.

### Estado vacío y degradación progresiva

El estado vacío comienza oculto e incluye el texto requerido y un botón “Ver
todas las imágenes”. El texto exacto será “No hay imágenes disponibles en esta
categoría”. El script lo muestra cuando el resultado es cero y el botón
restablece el filtro. Con tres imágenes en cada categoría, el estado no será
alcanzable mediante los filtros normales de esta entrega; se implementará como
defensa para datos futuros y se verificará mediante manipulación controlada del
DOM en la auditoría de navegador. Sin JavaScript, las doce imágenes, títulos y
categorías siguen visibles; una nota `noscript` explica que filtros y visor
requieren JavaScript.

## JavaScript

`galeria.js` mantendrá un estado mínimo: categoría activa, lista visible,
índice actual y disparador del Modal. Sus funciones tendrán responsabilidades
directas: inicializar, filtrar, actualizar contador/estado vacío, obtener
visibles, abrir, mostrar y navegar. No contendrá una segunda copia de los datos
del backend ni utilizará almacenamiento local.

## Estilos

`galeria.css` consumirá exclusivamente los tokens ya definidos en
`styles.css`. Usará azul marino, azul secundario, dorado, beige y blanco, con
sombras discretas, controles táctiles de al menos 44 px y contraste visible.
Navbar y footer no se duplican ni reciben variantes específicas innecesarias.

## Context path y seguridad

- Plantilla, CSS, JS, imágenes y enlaces utilizarán expresiones Thymeleaf
  `@{...}`.
- No habrá URLs `localhost`, recursos remotos, credenciales ni HTML dinámico
  no confiable.
- Los datos se consideran demostrativos y se escapan mediante Thymeleaf o
  `textContent`.

## Pruebas y verificación

El desarrollo seguirá TDD y añadirá:

- pruebas del enum, validación del modelo, IDs únicos, doce imágenes activas,
  tres por categoría, rutas locales, textos alternativos y metadatos honestos;
- pruebas MVC de `/galeria` y `/galeria/`, atributos de modelo y vista;
- actualización de la prueba de rutas provisionales para garantizar que no hay
  doble mapeo;
- pruebas de integración HTTP para HTML, CSS, JS y cinco SVG nuevos;
- prueba estructural de un solo H1, `th:each`, fragmentos, filtros dinámicos,
  un solo Modal, `aria-pressed`, `aria-live`, `hidden` y rutas de contexto;
- suite completa y empaquetado WAR;
- ejecución real y respuestas 200;
- auditoría de navegador a 375×667, 788×1024 y 1920×1080 para filtros,
  contador, Lightbox, límites, teclado, foco, estado vacío, consola y recursos.

No se afirmará Lighthouse ni una interacción que no se haya ejecutado.

## Criterio de cierre

La fase queda cerrada cuando los 14 puntos del checklist estén sustentados por
pruebas o verificaciones reales, el Home continúe verde, no haya mapeos
duplicados ni errores de navegador, los recursos provisionales estén
documentados y no se haya avanzado a otro módulo.

Checklist exacto:

1. La ruta `/galeria` funciona correctamente.
2. El Home sigue funcionando sin modificaciones innecesarias.
3. Se mantiene la identidad visual del Home.
4. Se reutilizan navbar y footer.
5. Las imágenes se cargan dinámicamente mediante Thymeleaf.
6. Los filtros funcionan sin recargar la página.
7. El contador de imágenes se actualiza.
8. El Lightbox permite ampliar las fotografías.
9. Los botones anterior y siguiente funcionan correctamente.
10. La navegación respeta la categoría seleccionada.
11. El visor funciona mediante teclado.
12. La galería se adapta a celulares, tablets y computadoras.
13. No existen errores en la consola del navegador.
14. Se respeta la arquitectura en capas y MVC.
