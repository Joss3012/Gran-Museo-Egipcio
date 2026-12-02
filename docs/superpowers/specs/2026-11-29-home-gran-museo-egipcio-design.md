# Diseño del Home del Gran Museo Egipcio

## Intención

Construir la primera fase de una aplicación académica sobre el Gran Museo
Egipcio. El Home debe presentar el museo, sus exposiciones y servicios con una
apariencia cultural, elegante y contemporánea, a la vez que establece una base
Spring Boot sencilla que pueda ampliarse en los siguientes módulos.

El código debe ser comprensible para un estudiante universitario y permitir
explicar con claridad el flujo controlador-servicio-modelo-vista.

## Objetivos

- Inicializar una aplicación Maven con Java 17, Spring Boot 3.x, Spring MVC y
  Thymeleaf, preparada para empaquetarse como WAR y ejecutarse localmente.
- Implementar exclusivamente el Home y una vista provisional compartida para
  las rutas de futuros módulos.
- Renderizar desde el backend tres exposiciones temporales, cuatro permanentes
  y cuatro servicios del museo.
- Crear una interfaz Mobile-First basada en Bootstrap 5.3, con la identidad
  azul oscuro, dorado, beige y blanco definida en el requerimiento.
- Mantener navbar, cabecera común y footer como fragmentos Thymeleaf.
- Proporcionar navegación por teclado, foco visible, HTML semántico, textos
  alternativos y comportamiento compatible con `prefers-reduced-motion`.
- Incluir pruebas automatizadas del contexto, controlador y servicio, además
  de verificaciones manuales razonables en las resoluciones solicitadas.

## No objetivos de esta fase

- No se implementarán autenticación, autorización, sesiones ni Spring Security.
- No se usarán JPA, PostgreSQL, repositorios ni datos persistentes.
- Tickets, reservas, galería, historia, login y registro no tendrán contenido
  definitivo: compartirán una vista de "módulo pendiente".
- No habrá pagos, paneles de usuario, CRUD, bitácora ni despliegue institucional.
- No se afirmarán horarios, servicios, puntuaciones Lighthouse ni datos no
  comprobados como información oficial.

## Restricciones y decisiones acordadas

- El repositorio de trabajo está vacío; la aplicación se creará desde cero.
- El paquete base será `com.museo.egipcio` y el artefacto
  `gran-museo-egipcio`.
- Se empleará inyección por constructor y clases Java ordinarias, sin DTO,
  interfaces o abstracciones innecesarias.
- Las listas demostrativas vivirán temporalmente en `HomeService`.
- Bootstrap se servirá localmente mediante WebJars para que la interfaz no
  dependa de una CDN; no se incorporará jQuery.
- Los tokens visuales partirán exactamente de `#0D172E` (azul principal),
  `#172747` (azul secundario), `#C5A028` (dorado), `#F4EBCD` (beige) y
  `#FFFFFF` (blanco). El constructor podrá definir únicamente tonos auxiliares
  de contraste que cumplan WCAG 2.2 AA.
- Las imágenes serán ilustraciones SVG locales, ligeras y creadas para este
  proyecto. Se identificarán en el README como recursos académicos
  provisionales que pueden reemplazarse por fotografías finales.
- No se incluirá un archivo 3D ficticio. Una exposición mostrará un estado
  accesible de "recurso 3D pendiente" y la estructura quedará preparada para
  recibir posteriormente una ruta GLB o glTF válida.
- Todos los horarios, fechas, servicios y ubicaciones demostrativos se
  etiquetarán claramente como parte de la propuesta académica no oficial.

## Enfoques considerados

### 1. Ilustraciones SVG locales (elegido)

Es la opción más rápida y controlable. Evita descargas, licencias, enlaces
rotos y peso excesivo, y permite que el proyecto funcione sin conexión para sus
recursos visuales. Su contrapartida es una apariencia más ilustrada que
fotográfica. El usuario eligió este enfoque por rapidez y sencillez.

### 2. Imágenes rasterizadas generadas

Ofrecerían mayor realismo visual y seguirían siendo locales, pero aumentarían
el tiempo de generación, selección, compresión y revisión. Se descartó para esta
primera entrega incremental.

### 3. Fotografías reales con licencia verificada

Darían mayor fidelidad documental, pero obligarían a investigar licencias,
guardar atribuciones y optimizar cada archivo. Se pospone para una etapa de
pulido de contenidos.

## Diseño técnico

### Flujo MVC

`HomeController` atenderá `/`, solicitará a `HomeService` las colecciones
demostrativas y las incorporará al `Model`. `index.html` recorrerá esas
colecciones con `th:each` y presentará sus propiedades mediante `th:text` y
`th:src`.

Un segundo controlador atenderá `/tickets`, `/reservas`, `/galeria`,
`/historia`, `/login` y `/registro`. Reutilizará `pendiente.html`, enviando el
nombre y una descripción del módulo, para que ningún enlace produzca 404.

### Modelo temporal

`Exposicion` contendrá identificador, nombre, descripción, ruta de imagen,
texto alternativo, tipo, disponibilidad y ruta opcional del modelo 3D.
`ServicioMuseo` contendrá identificador, nombre, descripción e identificador de
icono. No tendrán anotaciones de persistencia.

### Plantillas y fragmentos

- `head.html`: metadatos, Bootstrap local y hojas de estilo compartidas.
- `navbar.html`: identidad, enlaces, estado activo y collapse móvil.
- `footer.html`: cuatro columnas, nota académica y modal de desarrolladores sin
  inventar perfiles o enlaces externos. Como no se proporcionaron identidades,
  el modal usará una atribución genérica al equipo académico y explicará que los
  perfiles profesionales y el repositorio podrán incorporarse más adelante.
- `index.html`: hero, información para visitantes, exposiciones temporales,
  permanentes, servicios y llamado a la acción.
- `pendiente.html`: mensaje reutilizable para los seis módulos futuros.

Los detalles de exposiciones se mostrarán en modales Bootstrap generados desde
las colecciones. Las identificaciones de los modales derivarán de IDs
controlados por el servicio, evitando introducir HTML arbitrario.

### Presentación

`styles.css` contendrá tokens de color, tipografía, botones, foco, navbar,
footer y utilidades compartidas. `home.css` contendrá exclusivamente la
composición del hero, tarjetas, secciones y ajustes responsivos del Home.

El hero usará dos columnas en escritorio y una columna en móvil. Las tarjetas
permanentes usarán una, dos o cuatro columnas según el ancho disponible. Las
imágenes fuera del hero tendrán carga diferida y todas declararán dimensiones o
relación de aspecto para evitar saltos visuales.

`home.js` se limitará al desplazamiento accesible hacia las exposiciones y a
pequeños ajustes que Bootstrap no cubra. El menú y los modales dependerán del
bundle local de Bootstrap.

## Verificación

- Ejecutar `mvn test` y comprobar las pruebas del contexto, servicio y rutas
  MVC, incluyendo la presencia de atributos dinámicos y respuestas sin 404.
- Ejecutar `mvn package` para validar la generación del WAR.
- Iniciar la aplicación y verificar `/` y todas las rutas provisionales.
- Revisar el HTML renderizado y comprobar que los recursos CSS, JavaScript y
  SVG locales respondan correctamente.
- Cuando el entorno lo permita, inspeccionar el Home a 375×667, 788×1024 y
  1920×1080, y revisar la consola del navegador.
- Documentar con exactitud cualquier verificación visual o Lighthouse que no
  pueda ejecutarse; no se inventarán resultados.

## Decisiones que quedan al constructor

- Elegir una versión estable concreta de Spring Boot 3.x que conserve soporte
  para Java 17 y verificarla mediante la compilación.
- Redactar los textos demostrativos concretos sin presentarlos como oficiales.
- Definir las composiciones SVG exactas respetando la paleta acordada.
- Ajustar espaciados y puntos de ruptura dentro de las reglas responsivas de
  Bootstrap para conseguir una presentación equilibrada.
