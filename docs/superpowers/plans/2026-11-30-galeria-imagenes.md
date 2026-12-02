# Galería de imágenes Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Convertir `/galeria` en una galería pública, accesible y responsiva con doce ilustraciones categorizadas, filtros sin recarga y un único Lightbox navegable por teclado.

**Architecture:** `GaleriaService` mantendrá datos demostrativos tipados y entregará solo imágenes activas; `GaleriaController` preparará el modelo y Thymeleaf generará filtros y tarjetas. Un JavaScript progresivo leerá los atributos `data-*` ya renderizados para filtrar y controlar un solo Modal de Bootstrap, sin duplicar datos ni agregar dependencias.

**Tech Stack:** Java 17, Spring Boot 3.5.16, Spring MVC, Thymeleaf, Bootstrap 5.3.8 WebJar, HTML5, CSS3, JavaScript puro, Maven, JUnit 5, AssertJ, MockMvc y `TestRestTemplate`.

**Spec:** `docs/superpowers/specs/2026-11-30-galeria-imagenes-design.md`

## Global Constraints

- Implementar exclusivamente la Fase 02: Galería de imágenes; no avanzar Historia, autenticación, reservas, tickets ni administración.
- Conservar Java 17, Spring Boot 3.5.16, el paquete `com.museo.egipcio`, inyección por constructor y empaquetado WAR.
- No agregar JPA, PostgreSQL, Spring Security, jQuery, Masonry, librerías de Lightbox, CDN ni nuevas dependencias Maven.
- Servir `/galeria` y `/galeria/` desde un controlador definitivo y retirar ambas variantes de `ModuloPendienteController` sin afectar sus otras cinco rutas.
- Renderizar doce imágenes activas mediante Thymeleaf: tres de Exposiciones, tres de Esculturas, tres de Arquitectura y tres de Artefactos.
- Reutilizar los siete SVG existentes y crear cinco ilustraciones SVG académicas locales provisionales; no inventar autor, fuente ni licencia.
- Reutilizar `head`, navbar y footer; no duplicar fragmentos ni modificar innecesariamente el Home.
- Usar expresiones Thymeleaf `@{...}` para enlaces, hojas de estilo, scripts e imágenes, de modo que funcionen con un context path.
- Mantener un solo `h1`, contenido visible sin JavaScript, foco visible, texto alternativo, `aria-pressed`, contador `aria-live` y controles táctiles de al menos 44 px.
- El filtro, contador, estado vacío y Lightbox deben funcionar sin recargar; el visor solo navega por las tarjetas visibles y se detiene en los extremos.
- Usar un solo Modal de Bootstrap; JavaScript actualizará texto con `textContent` y propiedades DOM, nunca con `innerHTML`.
- La cuadrícula tendrá una columna hasta 575 px, dos desde 576 px y tres desde 992 px, y respetará `prefers-reduced-motion`.

## Review Focus

- Un modelo con identificador, título, descripción, ruta o texto alternativo vacío, o categoría nula, debe rechazarse antes de llegar a la vista; Task 1 lo fija en `ImagenGaleriaTest`.
- Un registro inactivo nunca debe publicarse y los datos por defecto deben conservar doce IDs únicos, tres elementos por categoría y rutas locales; Task 1 lo fija en `GaleriaServiceTest`.
- `/galeria` no debe quedar reclamado simultáneamente por el controlador provisional y el definitivo, con o sin barra final; Task 2 lo fija con pruebas MVC e integración.
- Un filtro futuro sin coincidencias debe mostrar el estado vacío y “Ver todas las imágenes” debe restaurar las doce tarjetas; Task 3 lo implementa y Task 4 lo comprueba en navegador con una categoría controlada sin resultados.
- Flechas, límites, Escape y restauración de foco deben actuar solo dentro del conjunto filtrado, incluso con una sola tarjeta visible; Task 3 define ese contrato y Task 4 lo recorre en un navegador real.

---

### Task 1: Dominio y catálogo demostrativo de la galería

**Files:**
- Create: `src/main/java/com/museo/egipcio/model/CategoriaGaleria.java`
- Create: `src/main/java/com/museo/egipcio/model/ImagenGaleria.java`
- Create: `src/main/java/com/museo/egipcio/service/GaleriaService.java`
- Test: `src/test/java/com/museo/egipcio/model/CategoriaGaleriaTest.java`
- Test: `src/test/java/com/museo/egipcio/model/ImagenGaleriaTest.java`
- Test: `src/test/java/com/museo/egipcio/service/GaleriaServiceTest.java`

**Interfaces:**
- Consumes: ninguna interfaz nueva; reutiliza únicamente Spring `@Service`.
- Produces: `CategoriaGaleria#getEtiqueta()`, `CategoriaGaleria#getSlug()`, los getters de `ImagenGaleria`, `GaleriaService#obtenerImagenesActivas(): List<ImagenGaleria>` y `GaleriaService#obtenerCategorias(): List<CategoriaGaleria>`.

- [x] **Step 1: Escribir la prueba fallida del enum**

Crear `exponeCategoriasEnElOrdenYConLosSlugsDeLaInterfaz()` y comprobar exactamente:

```java
assertThat(CategoriaGaleria.values()).extracting(CategoriaGaleria::getEtiqueta)
        .containsExactly("Exposiciones", "Esculturas", "Arquitectura", "Artefactos");
assertThat(CategoriaGaleria.values()).extracting(CategoriaGaleria::getSlug)
        .containsExactly("exposiciones", "esculturas", "arquitectura", "artefactos");
```

- [x] **Step 2: Escribir las pruebas fallidas del modelo**

Crear `conservaTodosLosDatosDeUnaImagen()` para comprobar los diez getters y `rechazaCamposObligatoriosInvalidos()` para exigir `IllegalArgumentException` ante `null`, `""` o solo espacios en `id`, `titulo`, `descripcion`, `rutaImagen` y `textoAlternativo`, además de `categoria=null`. Crear `permiteMetadatosOpcionalesAusentes()` con `autor`, `fuente` y `licencia` en `null`.

- [x] **Step 3: Escribir las pruebas fallidas del servicio**

Crear pruebas que exijan doce imágenes activas, tres por cada `CategoriaGaleria`, IDs únicos, campos obligatorios no vacíos, rutas que comiencen por `/img/exposiciones/` o `/img/galeria/`, extensión `.svg`, textos alternativos no vacíos y `autor`, `fuente`, `licencia` nulos. Añadir `excluyeRegistrosInactivos()` mediante el constructor de prueba del servicio y comprobar que las listas devueltas no aceptan mutaciones.

- [x] **Step 4: Ejecutar las pruebas y confirmar el fallo**

Run: `mvn -q -Dtest=CategoriaGaleriaTest,ImagenGaleriaTest,GaleriaServiceTest test`

Expected: FAIL de compilación porque los tres tipos todavía no existen.

- [x] **Step 5: Implementar `CategoriaGaleria`**

Definir los valores `EXPOSICIONES`, `ESCULTURAS`, `ARQUITECTURA` y `ARTEFACTOS`, cada uno con `String etiqueta`, `String slug`, constructor privado y los dos getters públicos probados.

- [x] **Step 6: Implementar `ImagenGaleria`**

Crear un modelo Java sin anotaciones JPA con este constructor:

```java
public ImagenGaleria(String id, String titulo, String descripcion,
        String rutaImagen, String textoAlternativo, CategoriaGaleria categoria,
        String autor, String fuente, String licencia, boolean activo)
```

Validar los seis valores obligatorios y exponer getters con los nombres usados en la plantilla: `getId`, `getTitulo`, `getDescripcion`, `getRutaImagen`, `getTextoAlternativo`, `getCategoria`, `getAutor`, `getFuente`, `getLicencia` e `isActivo`.

- [x] **Step 7: Implementar `GaleriaService`**

Anotarlo con `@Service`, proporcionar un constructor público sin argumentos con la colección inmutable demostrativa y un constructor package-private `GaleriaService(List<ImagenGaleria> imagenes)` como seam de prueba. `obtenerImagenesActivas()` filtrará `ImagenGaleria::isActivo` y devolverá una lista inmutable; `obtenerCategorias()` devolverá `List.of(CategoriaGaleria.values())` en el orden del enum.

Los doce registros usarán los títulos y recursos definidos en el diseño, tres por categoría. Los siete recursos reutilizados apuntarán a `/img/exposiciones/`; los cinco nuevos a `/img/galeria/`. Los tres metadatos opcionales permanecerán en `null`.

- [x] **Step 8: Ejecutar las pruebas y confirmar que pasan**

Run: `mvn -q -Dtest=CategoriaGaleriaTest,ImagenGaleriaTest,GaleriaServiceTest test`

Expected: PASS, 0 fallos y 0 errores.

- [x] **Step 9: Commit**

```bash
git add src/main/java/com/museo/egipcio/model src/main/java/com/museo/egipcio/service/GaleriaService.java src/test/java/com/museo/egipcio/model src/test/java/com/museo/egipcio/service/GaleriaServiceTest.java
git commit -m "feat: add gallery domain and catalog"
```

### Task 2: Controlador definitivo y propiedad exclusiva de la ruta

**Files:**
- Create: `src/main/java/com/museo/egipcio/controller/GaleriaController.java`
- Modify: `src/main/java/com/museo/egipcio/controller/ModuloPendienteController.java`
- Create: `src/test/java/com/museo/egipcio/controller/GaleriaControllerTest.java`
- Modify: `src/test/java/com/museo/egipcio/controller/ModuloPendienteControllerTest.java`
- Modify: `src/test/java/com/museo/egipcio/view/HomeViewIntegrationTest.java`

**Interfaces:**
- Consumes: `GaleriaService#obtenerImagenesActivas()` y `GaleriaService#obtenerCategorias()` de Task 1.
- Produces: `GET /galeria` y `GET /galeria/` con vista `galeria` y atributos `imagenes`, `categorias`, `totalImagenes` y `paginaActiva="galeria"`.

- [x] **Step 1: Escribir la prueba MVC fallida del controlador**

En `GaleriaControllerTest`, construir el controlador con `new GaleriaService()` y usar una prueba parametrizada para `/galeria` y `/galeria/`. Para ambas rutas exigir estado 200, vista `galeria`, 12 `imagenes`, 4 `categorias`, `totalImagenes=12` y `paginaActiva="galeria"`.

- [x] **Step 2: Cambiar primero las pruebas de rutas provisionales**

Eliminar `/galeria` de `rutasPendientes()` y agregar `yaNoReclamaLaRutaDeGaleria()` para comprobar 404 de `/galeria` y `/galeria/` cuando `MockMvc` se construye solo con `ModuloPendienteController`. En `HomeViewIntegrationTest`, retirar `/galeria` de `todasLasRutasFuturasMuestranUnaVistaProvisional()`.

- [x] **Step 3: Ejecutar las pruebas y confirmar el fallo**

Run: `mvn -q -Dtest=GaleriaControllerTest,ModuloPendienteControllerTest,HomeViewIntegrationTest test`

Expected: FAIL porque `GaleriaController` no existe y el controlador provisional todavía reclama la galería.

- [x] **Step 4: Retirar la galería del controlador provisional**

Eliminar la entrada `galeria` de `MODULOS` y de ambas expresiones restringidas de `@GetMapping`, conservando intactas las otras cinco rutas y sus variantes con barra final.

- [x] **Step 5: Implementar `GaleriaController`**

Inyectar `GaleriaService` por constructor e implementar:

```java
@GetMapping({"/galeria", "/galeria/"})
public String mostrarGaleria(Model model)
```

Obtener la lista activa una sola vez, añadir exactamente los cuatro atributos probados y retornar `"galeria"`.

- [x] **Step 6: Ejecutar las pruebas y confirmar que pasan**

Run: `mvn -q -Dtest=GaleriaControllerTest,ModuloPendienteControllerTest,HomeViewIntegrationTest test`

Expected: PASS; las rutas provisionales restantes siguen en 200 y el controlador provisional aislado responde 404 para galería.

- [x] **Step 7: Commit**

```bash
git add src/main/java/com/museo/egipcio/controller src/test/java/com/museo/egipcio/controller src/test/java/com/museo/egipcio/view/HomeViewIntegrationTest.java
git commit -m "feat: add definitive gallery route"
```

### Task 3: Vista Thymeleaf, ilustraciones e interacción accesible

**Files:**
- Create: `src/main/resources/templates/galeria.html`
- Create: `src/main/resources/static/css/galeria.css`
- Create: `src/main/resources/static/js/galeria.js`
- Create: `src/main/resources/static/img/galeria/divinidades.svg`
- Create: `src/main/resources/static/img/galeria/fachada-museo.svg`
- Create: `src/main/resources/static/img/galeria/gran-escalinata.svg`
- Create: `src/main/resources/static/img/galeria/galerias-interiores.svg`
- Create: `src/main/resources/static/img/galeria/mascara-tutankamon.svg`
- Create: `src/test/java/com/museo/egipcio/view/GaleriaTemplateStructureTest.java`
- Create: `src/test/java/com/museo/egipcio/view/GaleriaViewIntegrationTest.java`

**Interfaces:**
- Consumes: los cuatro atributos del modelo producidos por Task 2 y todos los getters de `ImagenGaleria`/`CategoriaGaleria` de Task 1; reutiliza los fragmentos `head`, `navbar` y `footer` existentes.
- Produces: HTML completo de la galería, cinco SVG locales, estilos responsive y `galeria.js` progresivo sin API pública global.

- [x] **Step 1: Escribir la prueba estructural fallida**

En `GaleriaTemplateStructureTest`, leer `galeria.html` y exigir: `lang="es"`, enlace de salto, fragmentos compartidos, exactamente un `<h1`, textos exactos del breadcrumb/eyebrow/título/descripción, `th:each="categoria : ${categorias}"`, `th:each="imagen : ${imagenes}"`, `th:src="@{${imagen.rutaImagen}}"`, filtros con `aria-pressed`, contador con `aria-live="polite"`, tarjetas con los atributos `data-categoria`, `data-titulo`, `data-descripcion`, `data-imagen`, `data-alt`, `data-autor`, `data-fuente` y `data-licencia`, exactamente un `class="modal`, estado vacío con `hidden`, botón “Ver todas las imágenes”, `noscript` y referencias `@{/css/galeria.css}`/`@{/js/galeria.js}`.

- [x] **Step 2: Escribir la prueba HTTP fallida**

En `GaleriaViewIntegrationTest` con puerto aleatorio, comprobar que `/galeria` y `/galeria/` responden 200, no contienen “Módulo en preparación”, contienen los cuatro textos exactos del encabezado, los doce títulos, cuatro filtros dinámicos, doce botones de tarjeta, un solo Modal y enlaces activos de galería. Comprobar también 200 y tipo compatible para `/css/galeria.css`, `/js/galeria.js` y los cinco SVG nuevos.

- [x] **Step 3: Ejecutar las pruebas y confirmar el fallo**

Run: `mvn -q -Dtest=GaleriaTemplateStructureTest,GaleriaViewIntegrationTest test`

Expected: FAIL porque la plantilla y los ocho recursos nuevos todavía no existen.

- [x] **Step 4: Crear la plantilla semántica**

Construir `galeria.html` con el encabezado exacto del diseño, “Todas” explícito y las cuatro categorías mediante `th:each`, contador inicial `Mostrando 12 imágenes`, grid de doce botones mediante `th:each`, estado vacío defensivo y un solo Modal Bootstrap. Usar `th:attr`/`th:text` para los datos, ocultar el bloque de créditos cuando los tres metadatos estén ausentes y conservar las tarjetas visibles sin JavaScript.

- [x] **Step 5: Crear las cinco ilustraciones SVG**

Cada archivo tendrá `viewBox`, `<title>` propio, paleta del Home, formas vectoriales locales y ningún script, URL externa, autor, fuente o licencia ficticios. Mantener estilos SVG autocontenidos para que los cinco recursos respondan sin dependencia adicional.

- [x] **Step 6: Implementar el filtro y estado vacío en `galeria.js`**

Dentro de una IIFE con `"use strict"`, inicializar solo si existen el grid, filtros y Modal. Mantener `categoriaActiva`, `tarjetasVisibles`, `indiceActual` y `disparadorActual`. Al filtrar, actualizar `hidden`, `aria-pressed`, el indicador textual de selección, el contador singular/plural y el estado vacío. “Ver todas las imágenes” invocará el mismo flujo del filtro `todas`; no recargará la página.

- [x] **Step 7: Implementar el Lightbox en `galeria.js`**

Abrir desde el botón nativo de cada tarjeta, leer únicamente sus `dataset`, actualizar imagen y textos mediante propiedades DOM/`textContent`, y navegar sobre `tarjetasVisibles`. Deshabilitar anterior en índice 0, siguiente en el último y ambos con un solo resultado. Atender flechas izquierda/derecha solo mientras el Modal esté visible; dejar Escape a Bootstrap y devolver el foco al disparador en `hidden.bs.modal`.

- [x] **Step 8: Crear los estilos responsive y accesibles**

Usar solo tokens de `styles.css`. Definir una columna por defecto, dos con `@media (min-width: 576px)` y tres con `@media (min-width: 992px)`; permitir wrap de filtros, texto permanente en tarjetas, imágenes con espacio reservado y `object-fit: cover`, Modal con `object-fit: contain`, estados `:focus-visible`, controles de al menos 44 px y anulación de transiciones/zoom en `prefers-reduced-motion: reduce`.

- [x] **Step 9: Ejecutar las pruebas específicas y confirmar que pasan**

Run: `mvn -q -Dtest=GaleriaTemplateStructureTest,GaleriaViewIntegrationTest test`

Expected: PASS; ambas rutas y los siete recursos CSS/JS/SVG comprobados responden correctamente.

- [x] **Step 10: Ejecutar las regresiones de Home y rutas**

Run: `mvn -q -Dtest=HomeControllerTest,HomeServiceTest,HomeTemplateStructureTest,HomeViewIntegrationTest,ModuloPendienteControllerTest test`

Expected: PASS; el Home y las cinco rutas provisionales conservan su comportamiento.

- [x] **Step 11: Commit**

```bash
git add src/main/resources/templates/galeria.html src/main/resources/static/css/galeria.css src/main/resources/static/js/galeria.js src/main/resources/static/img/galeria src/test/java/com/museo/egipcio/view
git commit -m "feat: build accessible filtered gallery"
```

### Task 4: Documentación y verificación integral de la fase

**Files:**
- Modify: `README.md`
- Modify: `docs/superpowers/plans/2026-11-30-galeria-imagenes.md`

**Interfaces:**
- Consumes: aplicación completa de Tasks 1-3.
- Produces: instrucciones actualizadas, recursos provisionales declarados y evidencia reproducible para los 14 puntos del checklist.

- [x] **Step 1: Actualizar el README**

Renombrar el alcance a Fases 01–02, documentar `/galeria` como ruta definitiva, explicar modelo/servicio/controlador/vista, identificar los doce SVG como ilustraciones académicas locales provisionales sin autoría/licencia inventada y mantener los demás módulos como provisionales. No registrar resultados de pruebas todavía.

- [x] **Step 2: Ejecutar toda la suite**

Run: `mvn test`

Expected: BUILD SUCCESS, 0 fallos y 0 errores; registrar el número real de pruebas sin estimarlo.

- [x] **Step 3: Empaquetar el WAR**

Run: `mvn package`

Expected: BUILD SUCCESS y `target/gran-museo-egipcio.war` existente.

- [x] **Step 4: Iniciar la aplicación y comprobar HTTP real**

Run: `mvn spring-boot:run`

Expected: `/`, `/galeria`, `/galeria/`, los cinco módulos provisionales, CSS, JavaScript, los doce SVG y el Bootstrap WebJar responden 200; `/galeria` no contiene la vista provisional.

- [x] **Step 5: Auditar la interacción en navegador real**

En 375×667, 788×1024 y 1920×1080 comprobar: 1/2/3 columnas, navbar móvil, ausencia de desbordamiento horizontal, filtro sin navegación de página, contador 12→3→12, las cuatro categorías, Modal único, posición `N de M`, anterior/siguiente y límites, navegación restringida a los tres elementos filtrados, flechas, Enter/espacio, Escape y foco restaurado. Ocultar temporalmente dos de las tres tarjetas filtradas desde DevTools, volver a abrir la restante y comprobar que ambos controles de navegación quedan deshabilitados. Para el caso defensivo, asignar temporalmente una categoría inexistente a un filtro, comprobar el texto “No hay imágenes disponibles en esta categoría” y que “Ver todas las imágenes” restaure las doce tarjetas; recargar después sin guardar esas mutaciones.

- [x] **Step 6: Auditar consola, red y regresión del Home**

Recorrer Home y galería con DevTools abierto; exigir 0 excepciones JavaScript, 0 recursos 4xx/5xx y 0 errores de consola. Confirmar visualmente que navbar, footer, identidad y contenido del Home permanecen coherentes.

- [x] **Step 7: Registrar solo resultados observados**

Añadir al README y a la sección final de este plan el número real de pruebas, estado del WAR, respuestas HTTP y verificaciones de navegador realmente ejecutadas. No afirmar Lighthouse ni revisión manual que no se haya realizado.

- [x] **Step 8: Ejecutar la verificación final después de documentar**

Run: `mvn test && mvn package`

Expected: ambos comandos terminan en BUILD SUCCESS y no aparecen cambios funcionales inesperados.

- [x] **Step 9: Commit**

```bash
git add README.md docs/superpowers/plans/2026-11-30-galeria-imagenes.md
git commit -m "docs: document gallery phase verification"
```

## Resultados reales de verificación

Ejecutados el 30/11/2026 (detalle en el README, sección "Verificación de esta entrega"):

- 64 pruebas, 0 fallos, 0 errores; WAR generado.
- Filtros, contador, Lightbox (límites, teclado, Escape, foco), caso de una sola imagen y estado vacío verificados en Chromium.
- 1/2/3 columnas en 375×667, 788×1024 y 1920×1080 sin desbordamiento horizontal.
- 0 errores de consola y 0 recursos 4xx/5xx; Home sin regresiones visibles.
- Ajuste durante la verificación: el contador ahora incluye el nombre de la categoría ("Mostrando 3 imágenes de Esculturas"), tal como pedía el requerimiento.
- Lighthouse y lector de pantalla: no ejecutados.
