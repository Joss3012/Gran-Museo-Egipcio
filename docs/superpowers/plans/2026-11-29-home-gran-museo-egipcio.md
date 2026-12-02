# Home del Gran Museo Egipcio Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Crear un Home funcional, accesible y responsivo para el Gran Museo Egipcio, servido por Spring Boot y Thymeleaf con datos demostrativos en memoria.

**Architecture:** Una aplicación MVC pequeña separará modelos, datos demostrativos, controladores y plantillas. Thymeleaf renderizará las colecciones proporcionadas por `HomeService`; los módulos futuros compartirán una vista provisional y todos los recursos visuales serán locales.

**Tech Stack:** Java 17, Spring Boot 3.5.16, Spring MVC, Thymeleaf, Maven, Bootstrap 5.3.8 WebJar, HTML5, CSS3, JavaScript puro y JUnit 5/MockMvc.

**Spec:** `docs/superpowers/specs/2026-11-29-home-gran-museo-egipcio-design.md`

## Global Constraints

- Implementar exclusivamente el Home y vistas provisionales para `/tickets`, `/reservas`, `/galeria`, `/historia`, `/login` y `/registro`.
- Usar Java 17 y Spring Boot 3.5.16; esta versión requiere Java 17 y permite WAR según la [documentación oficial](https://docs.spring.io/spring-boot/3.5/system-requirements.html).
- Usar el paquete base `com.museo.egipcio`, inyección por constructor y empaquetado `war`.
- No incorporar JPA, PostgreSQL, Spring Security, JWT, pagos, CRUD ni credenciales.
- Usar exactamente `#0D172E`, `#172747`, `#C5A028`, `#F4EBCD` y `#FFFFFF` como paleta base.
- Servir Bootstrap 5.3.8 desde WebJars, sin jQuery ni dependencias de una CDN.
- Usar ilustraciones SVG locales y documentarlas como recursos provisionales académicos.
- Etiquetar horarios, fechas, ubicación y servicios demostrativos como no oficiales.
- Mantener un solo `h1`, HTML semántico, foco visible, enlace de salto, textos alternativos y compatibilidad con `prefers-reduced-motion`.
- No simular un modelo 3D: mostrar un estado accesible de recurso pendiente.

## Review Focus

- Una ruta futura escrita con o sin barra final debe responder sin 404 y mostrar el módulo correspondiente; Task 3 lo fija con pruebas parametrizadas.
- Las colecciones nunca deben exponer IDs duplicados, imágenes sin texto alternativo ni un modelo 3D inexistente; Task 2 lo fija en `HomeServiceTest`.
- Un despliegue con context path debe conservar enlaces y recursos relativos; Task 4 exige expresiones Thymeleaf `@{...}` y una prueba de plantilla.
- El Home debe seguir siendo comprensible sin JavaScript y no debe ocultar contenido esencial en móvil; Task 4 lo fija en la estructura HTML y la revisión de estilos.
- Los recursos locales principales deben responder correctamente y el WAR debe empaquetarse; Tasks 4 y 5 lo fijan con pruebas HTTP y `mvn package`.

---

### Task 1: Base ejecutable y empaquetado WAR

**Files:**
- Create: `.gitignore`
- Create: `pom.xml`
- Create: `src/main/java/com/museo/egipcio/MuseoApplication.java`
- Create: `src/main/resources/application.properties`
- Test: `src/test/java/com/museo/egipcio/MuseoApplicationTests.java`

**Interfaces:**
- Consumes: Java 17 y Maven 3.6.3 o superior instalados localmente.
- Produces: `MuseoApplication extends SpringBootServletInitializer`, un contexto Spring ejecutable y un WAR llamado `gran-museo-egipcio.war`.

- [x] **Step 1: Inicializar Git para proteger los incrementos**

Run: `git init`
Expected: repositorio creado en la carpeta actual sin modificar archivos existentes.

- [x] **Step 2: Escribir la prueba de contexto inicialmente fallida**

Crear `MuseoApplicationTests.contextLoads()` con `@SpringBootTest`, antes de crear la clase principal.

- [x] **Step 3: Ejecutar la prueba y confirmar el fallo**

Run: `mvn -q -Dtest=MuseoApplicationTests test`
Expected: FAIL porque el proyecto o `MuseoApplication` todavía no existen.

- [x] **Step 4: Crear la configuración Maven mínima**

Configurar `spring-boot-starter-parent:3.5.16`, `java.version=17`, `packaging=war`, `spring-boot-starter-web`, `spring-boot-starter-thymeleaf`, `spring-boot-starter-tomcat` con alcance `provided`, `org.webjars:bootstrap:5.3.8` y `spring-boot-starter-test`.

- [x] **Step 5: Implementar la clase principal desplegable**

Crear `MuseoApplication`, su `main(String[] args)` y `configure(SpringApplicationBuilder builder)` apuntando a la misma clase.

- [x] **Step 6: Configurar nombre y caché de desarrollo**

Definir `spring.application.name=gran-museo-egipcio` y `spring.thymeleaf.cache=false`; no agregar configuración de base de datos.

- [x] **Step 7: Ejecutar la prueba y confirmar que pasa**

Run: `mvn -q -Dtest=MuseoApplicationTests test`
Expected: PASS, 1 prueba, 0 fallos.

- [x] **Step 8: Commit**

```bash
git add .gitignore pom.xml src/main src/test docs
git commit -m "chore: initialize Spring Boot museum project"
```

### Task 2: Modelos y contenido demostrativo del Home

**Files:**
- Create: `src/main/java/com/museo/egipcio/model/Exposicion.java`
- Create: `src/main/java/com/museo/egipcio/model/ServicioMuseo.java`
- Create: `src/main/java/com/museo/egipcio/service/HomeService.java`
- Test: `src/test/java/com/museo/egipcio/service/HomeServiceTest.java`

**Interfaces:**
- Consumes: contenedor Spring creado en Task 1.
- Produces: `List<Exposicion> obtenerExposicionesTemporales()`, `List<Exposicion> obtenerExposicionesPermanentes()` y `List<ServicioMuseo> obtenerServicios()`.

- [x] **Step 1: Escribir pruebas fallidas para cantidades y contenido base**

En `HomeServiceTest`, comprobar 3 temporales, 4 permanentes, 4 servicios y los nombres obligatorios `Tesoros de Tutankamón`, `Estatua de Ramsés II`, `Barca solar de Keops` y `Colecciones del antiguo Egipto`.

- [x] **Step 2: Escribir pruebas fallidas para invariantes de recursos**

Comprobar IDs no vacíos y únicos dentro de cada colección, rutas de imagen locales, textos alternativos no vacíos, tipos correctos y ausencia de una ruta 3D mientras el recurso sea pendiente.

- [x] **Step 3: Ejecutar las pruebas y confirmar el fallo**

Run: `mvn -q -Dtest=HomeServiceTest test`
Expected: FAIL porque los modelos y el servicio no existen.

- [x] **Step 4: Crear `Exposicion`**

Implementar constructor y getters para `String id`, `String nombre`, `String descripcion`, `String rutaImagen`, `String textoAlternativo`, `String tipo`, `String disponibilidad` y `String rutaModelo3d`; permitir `null` solo en `rutaModelo3d`.

- [x] **Step 5: Crear `ServicioMuseo`**

Implementar constructor y getters para `String id`, `String nombre`, `String descripcion` y `String icono`.

- [x] **Step 6: Implementar `HomeService`**

Anotarlo con `@Service` y devolver listas inmutables con el contenido demostrativo acordado. Usar rutas bajo `/img/exposiciones/` y nombres de icono controlados por CSS.

- [x] **Step 7: Ejecutar las pruebas y confirmar que pasan**

Run: `mvn -q -Dtest=HomeServiceTest test`
Expected: PASS, sin fallos ni errores.

- [x] **Step 8: Commit**

```bash
git add src/main/java/com/museo/egipcio/model src/main/java/com/museo/egipcio/service src/test/java/com/museo/egipcio/service
git commit -m "feat: add demonstrative museum content"
```

### Task 3: Controladores y rutas sin 404

**Files:**
- Create: `src/main/java/com/museo/egipcio/controller/HomeController.java`
- Create: `src/main/java/com/museo/egipcio/controller/ModuloPendienteController.java`
- Test: `src/test/java/com/museo/egipcio/controller/HomeControllerTest.java`
- Test: `src/test/java/com/museo/egipcio/controller/ModuloPendienteControllerTest.java`

**Interfaces:**
- Consumes: los tres métodos públicos de `HomeService` definidos en Task 2.
- Produces: `GET / -> index` con `exposicionesTemporales`, `exposicionesPermanentes`, `servicios` y `paginaActiva`; las rutas futuras devuelven `pendiente` con `tituloModulo`, `descripcionModulo` y `paginaActiva`.

- [x] **Step 1: Escribir la prueba MVC fallida del Home**

Con `@WebMvcTest(HomeController.class)` y `@MockitoBean HomeService`, verificar estado 200, vista `index`, los cuatro atributos de modelo y una invocación a cada método del servicio.

- [x] **Step 2: Escribir pruebas MVC fallidas para rutas futuras**

Usar una prueba parametrizada para las seis rutas y sus variantes con barra final; comprobar estado 200, vista `pendiente`, título no vacío y `paginaActiva` correspondiente.

- [x] **Step 3: Ejecutar las pruebas y confirmar el fallo**

Run: `mvn -q -Dtest=HomeControllerTest,ModuloPendienteControllerTest test`
Expected: FAIL porque los controladores no existen.

- [x] **Step 4: Implementar `HomeController`**

Inyectar `HomeService` por constructor e implementar `String mostrarHome(Model model)` para poblar exactamente los atributos probados.

- [x] **Step 5: Implementar `ModuloPendienteController`**

Mantener un mapa inmutable interno de ruta a metadatos del módulo y un método MVC que atienda las rutas con y sin barra final sin crear contenido definitivo.

- [x] **Step 6: Ejecutar las pruebas y confirmar que pasan**

Run: `mvn -q -Dtest=HomeControllerTest,ModuloPendienteControllerTest test`
Expected: PASS, todas las rutas devuelven 200.

- [x] **Step 7: Commit**

```bash
git add src/main/java/com/museo/egipcio/controller src/test/java/com/museo/egipcio/controller
git commit -m "feat: add home and placeholder routes"
```

### Task 4: Interfaz Thymeleaf, recursos locales y accesibilidad

**Files:**
- Create: `src/main/resources/templates/fragments/head.html`
- Create: `src/main/resources/templates/fragments/navbar.html`
- Create: `src/main/resources/templates/fragments/footer.html`
- Create: `src/main/resources/templates/index.html`
- Create: `src/main/resources/templates/pendiente.html`
- Create: `src/main/resources/static/css/styles.css`
- Create: `src/main/resources/static/css/home.css`
- Create: `src/main/resources/static/js/home.js`
- Create: `src/main/resources/static/img/home/hero-museo.svg`
- Create: `src/main/resources/static/img/exposiciones/faraones.svg`
- Create: `src/main/resources/static/img/exposiciones/arte-funerario.svg`
- Create: `src/main/resources/static/img/exposiciones/jeroglificos.svg`
- Create: `src/main/resources/static/img/exposiciones/tutankamon.svg`
- Create: `src/main/resources/static/img/exposiciones/ramses-ii.svg`
- Create: `src/main/resources/static/img/exposiciones/barca-solar.svg`
- Create: `src/main/resources/static/img/exposiciones/colecciones.svg`
- Test: `src/test/java/com/museo/egipcio/view/HomeViewIntegrationTest.java`
- Test: `src/test/java/com/museo/egipcio/view/HomeTemplateStructureTest.java`

**Interfaces:**
- Consumes: atributos de modelo y rutas producidos en Task 3, getters de los modelos de Task 2.
- Produces: HTML renderizado, fragmentos reutilizables, estilos globales/Home, interacción progresiva y ocho ilustraciones SVG locales.

- [x] **Step 1: Escribir la prueba de integración inicialmente fallida**

Con `@SpringBootTest(webEnvironment = RANDOM_PORT)` y cliente HTTP de prueba, comprobar que `/` contiene el `h1` exacto, las siete exposiciones, los cuatro servicios, la nota `Proyecto académico no oficial`, enlaces context-relative y el estado `Recurso 3D pendiente`.

- [x] **Step 2: Escribir la prueba estructural inicialmente fallida**

Leer `index.html` y verificar `lang="es"`, enlace de salto, elementos `header`, `main`, `section`, `article`, un solo `<h1`, `th:each` para las tres colecciones, `loading="lazy"` fuera del hero y referencias `@{...}` para recursos/rutas.

- [x] **Step 3: Ampliar la prueba HTTP a recursos y placeholders**

Comprobar 200 y tipo de contenido adecuado para `/css/styles.css`, `/css/home.css`, `/js/home.js`, `/img/home/hero-museo.svg` y las seis rutas provisionales.

- [x] **Step 4: Ejecutar las pruebas y confirmar el fallo**

Run: `mvn -q -Dtest=HomeViewIntegrationTest,HomeTemplateStructureTest test`
Expected: FAIL porque las plantillas y recursos no existen.

- [x] **Step 5: Crear los fragmentos compartidos**

Implementar `head`, `navbar` y `footer` con Bootstrap WebJar, rutas Thymeleaf, collapse móvil, estado activo textual y visual, cuatro columnas de footer, nota académica y modal genérico del equipo.

- [x] **Step 6: Crear `index.html` y `pendiente.html`**

Implementar todas las secciones obligatorias, tarjetas con `th:each`, modales de detalle, estado 3D pendiente y enlaces funcionales. Mantener contenido esencial visible sin JavaScript.

- [x] **Step 7: Crear estilos globales y específicos**

Definir tokens, foco, botones, navbar y footer en `styles.css`; definir hero, tarjetas, grids, relaciones de aspecto y breakpoints 375/788/1920 en `home.css`; respetar `prefers-reduced-motion`.

- [x] **Step 8: Crear JavaScript progresivo**

Implementar solo desplazamiento hacia `#exposiciones-temporales`, respetando movimiento reducido; dejar collapse y modales al bundle Bootstrap.

- [x] **Step 9: Crear las ocho ilustraciones SVG**

Usar `viewBox`, paleta acordada, formas simples y títulos internos; no incluir scripts, enlaces externos ni texto que pretenda ser información oficial.

- [x] **Step 10: Ejecutar las pruebas y confirmar que pasan**

Run: `mvn -q -Dtest=HomeViewIntegrationTest,HomeTemplateStructureTest test`
Expected: PASS, Home y recursos principales responden correctamente.

- [x] **Step 11: Commit**

```bash
git add src/main/resources src/test/java/com/museo/egipcio/view
git commit -m "feat: build accessible museum home interface"
```

### Task 5: Documentación y verificación final

**Files:**
- Create: `README.md`
- Modify: `docs/superpowers/plans/2026-11-29-home-gran-museo-egipcio.md`

**Interfaces:**
- Consumes: aplicación completa de Tasks 1-4.
- Produces: instrucciones reproducibles, inventario de archivos/recursos pendientes y evidencia real de pruebas.

- [x] **Step 1: Escribir el README**

Documentar requisitos, `mvn spring-boot:run`, `mvn test`, `mvn package`, rutas disponibles, arquitectura, responsabilidad de carpetas, naturaleza provisional de los SVG y del recurso 3D, y ausencia intencional de PostgreSQL/seguridad.

- [x] **Step 2: Ejecutar toda la suite**

Run: `mvn test`
Expected: BUILD SUCCESS, 0 fallos y 0 errores.

- [x] **Step 3: Empaquetar el WAR**

Run: `mvn package`
Expected: BUILD SUCCESS y `target/gran-museo-egipcio.war` existente.

- [x] **Step 4: Iniciar la aplicación y comprobar respuestas reales**

Run: `mvn spring-boot:run`
Expected: aplicación iniciada en el puerto configurado; `/`, las seis rutas provisionales y los recursos locales responden 200.

- [x] **Step 5: Realizar inspección visual disponible**

Comprobar 375×667, 788×1024 y 1920×1080, menú móvil, foco de teclado, modales, desplazamiento, ausencia de desbordamiento horizontal y consola sin errores. Si el entorno no permite navegador, documentar expresamente que estas verificaciones siguen pendientes.

- [x] **Step 6: Actualizar casillas y resultados reales**

Marcar solo pasos ejecutados; registrar cualquier limitación sin afirmar Lighthouse ni pruebas visuales no realizadas.

- [x] **Step 7: Commit**

```bash
git add README.md docs/superpowers/plans/2026-11-29-home-gran-museo-egipcio.md
git commit -m "docs: add museum home setup and verification guide"
```

## Resultados reales de verificación

- Suite completa: 30 pruebas ejecutadas, 0 fallos y 0 errores.
- Empaquetado: `target/gran-museo-egipcio.war` generado correctamente.
- Comprobación HTTP real: `/`, las seis rutas provisionales, los tres recursos
  CSS/JavaScript principales, la ilustración del hero y Bootstrap WebJar
  respondieron con estado 200 en el puerto de verificación `18080`.
- Inspección visual: escritorio (1920×1080) y tableta (788×1024) revisados sin
  incidencias visibles. La emulación mediante DevTools confirmó un viewport
  efectivo de 375×667, `scrollWidth` de 375 px, menú móvil expandible y enlaces
  de autenticación visibles, además del fallback sin JavaScript.
- Auditoría headless de Edge: `/favicon.svg` respondió 200 y no se registraron
  errores de red ni excepciones JavaScript (`BROWSER_ISSUES=0`).
- Pendiente para una revisión manual en navegador: recorrido completo por
  teclado, interacción de todos los modales y Lighthouse.
