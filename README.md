# Gran Museo Egipcio — Fases 01 a 11

Aplicación web académica construida con Spring Boot y Thymeleaf. La Fase 01
implementa el Home y la Fase 02 incorpora una galería pública con doce
ilustraciones categorizadas, filtros sin recarga y un Lightbox accesible. La
Fase 03 añade la página Historia con un visor 3D interactivo (Model Viewer).
La Fase 04 incorpora PostgreSQL, registro público, inicio y cierre de sesión
con Spring Security, roles, bloqueo lógico y la bitácora de autenticación.
La Fase 05 añade la compra simulada de tickets con disponibilidad, QR y
comprobante. La Fase 06 incorpora la reserva de salas con control de cruces y
concurrencia. Las Fases 07 a 09 agregan los paneles del cliente, el empleado y
el administrador; la Fase 10, la bitácora y auditoría; y la Fase 11, la
validación integral con pruebas y evidencias (ver `docs/informe-pruebas.md`).

> **Aviso:** este proyecto no es oficial, no representa al Gran Museo Egipcio
> y no procesa transacciones monetarias reales.

## Tecnologías

- Java 17.
- Spring Boot 3.5.16 y Spring MVC.
- Thymeleaf.
- Bootstrap 5.3.8 servido localmente mediante WebJars.
- Model Viewer 4.2.0 (licencia Apache 2.0) guardado en
  `static/vendor/model-viewer/` para funcionar sin Internet.
- HTML5, CSS3 y JavaScript puro.
- Maven y empaquetado WAR.
- Spring Security (sesiones, BCrypt, CSRF) y Thymeleaf Extras Spring Security 6.
- Spring Data JPA / Hibernate, Jakarta Bean Validation y PostgreSQL.
- H2 en memoria, solo para las pruebas automatizadas.
- ZXing 3.5.3 para generar los códigos QR localmente.

## Requisitos locales

- JDK 17.
- Maven 3.6.3 o superior.
- PostgreSQL 13 o superior (en desarrollo se usa Neon; vale también uno local).

Comprueba las instalaciones con:

```powershell
java -version
mvn -version
```

## Ejecutar el proyecto

> **Guía paso a paso para otra computadora: [EJECUTAR.md](EJECUTAR.md)**
> (Java 17, archivo `.env` a partir de `.env.example` y solución de problemas).

Desde la carpeta raíz, con el archivo `.env` creado:

```powershell
.\mvnw.cmd spring-boot:run
```

Abre `http://localhost:8080/` para el Home o
`http://localhost:8080/galeria` para la galería o
`http://localhost:8080/historia` para la historia y el visor 3D. Detén la aplicación con
`Ctrl+C`.

## Pruebas y empaquetado

Ejecuta toda la suite automatizada:

```powershell
mvn test
```

Hay 107 pruebas automatizadas con JUnit 5, MockMvc y Spring Security Test. Se
ejecutan contra H2 en memoria y nunca tocan PostgreSQL real.

Genera el archivo desplegable:

```powershell
mvn package
```

El resultado se crea en `target/gran-museo-egipcio.war`. La versión exacta
del Tomcat institucional debe confirmarse antes del despliegue.

## Rutas disponibles

| Ruta | Contenido |
| --- | --- |
| `/` | Home completo |
| `/galeria` | Galería definitiva con filtros y Lightbox |
| `/login` | Inicio de sesión (POST lo procesa Spring Security) |
| `/registro` | Registro público (siempre rol CLIENTE) |
| `/logout` | Cierre de sesión (solo POST con token CSRF) |
| `/cliente`, `/empleado`, `/admin` | Paneles provisionales protegidos por rol |
| `/tickets` | Compra de tickets (consulta pública; confirmar exige rol CLIENTE) |
| `/api/tickets/fechas`, `/api/tickets/horarios` | Disponibilidad pública (solo GET) |
| `/cliente/compras/{codigo}` y `/qr` | Comprobante y QR (solo el propietario) |
| `/reservas` | Reserva de salas (consulta pública; solicitar exige rol CLIENTE) |
| `/cliente/reservas/{codigo}` | Comprobante de reserva (solo el propietario) |
| `/historia` | Historia del museo con visor 3D interactivo |

`/galeria/`, `/historia/`, `/tickets/` y `/reservas/` también están admitidas.

## Arquitectura

```text
src/main/java/com/museo/egipcio/
├── controller/    Recibe solicitudes y prepara el modelo de las vistas
├── model/         Exposiciones, servicios, imágenes de galería, contenidos
│                  históricos y metadatos de modelos 3D
├── service/       Proporciona datos demostrativos en memoria
└── MuseoApplication.java

src/main/resources/
├── templates/     Vistas y fragmentos Thymeleaf reutilizables
└── static/        CSS, JavaScript, imágenes, modelos GLB y librerías locales

tools/generar-barca-solar.mjs   Genera el modelo GLB de la barca (Node, sin dependencias)
```

El flujo de la galería es:

1. `GaleriaController` atiende `/galeria` y `/galeria/`.
2. `GaleriaService` entrega solo imágenes activas y las cuatro categorías.
3. `galeria.html` recorre ambas colecciones con Thymeleaf.
4. `galeria.js` filtra las tarjetas ya renderizadas y controla un único
   Lightbox de galería sin mantener otra copia de los datos.

`ImagenGaleria` y `CategoriaGaleria` son modelos Java sin anotaciones JPA. El
contrato entre servicio, controlador y vista permite incorporar persistencia
en otra fase sin mezclarla con esta entrega.

El flujo de Historia es:

1. `HistoriaController` atiende `/historia` y `/historia/`.
2. `HistoriaService` entrega las secciones históricas, los indicadores, los
   contenidos de la barca de Keops, el legado (reutiliza `ServicioMuseo`) y el
   `ModeloTridimensional` activo. Todos citan su fuente.
3. `historia.html` renderiza todo con Thymeleaf; el GLB se indica en
   `data-src` mediante `@{...}`, compatible con cualquier context path.
4. `historia.js` asigna el `src` del `<model-viewer>` solo cuando el usuario
   pulsa «Explorar modelo 3D» (carga diferida), muestra el progreso, gestiona
   errores con imagen alternativa y reintento, y añade Acercar, Alejar y
   Restablecer vista con la API documentada de Model Viewer.
   La rotación y el zoom con ratón, gestos táctiles y teclado los aporta
   `camera-controls`; `touch-action="pan-y"` mantiene el desplazamiento vertical
   en móviles.

## Fase 04: base de datos, seguridad y roles

### 1. Crear la base y ejecutar el esquema

El esquema está versionado en [`database/esquema.sql`](database/esquema.sql):
crea `roles`, `usuarios` y `bitacora` con claves, restricciones e índices, e
inserta los roles CLIENTE, EMPLEADO y ADMINISTRADOR. Es idempotente (puede
ejecutarse varias veces) y no contiene `DROP` ni contraseñas.

- **psql:** `psql -h HOST -U USUARIO -d museo_egipcio -f database/esquema.sql`
- **pgAdmin / DBeaver:** abrir la base, abrir el archivo en el editor SQL y ejecutarlo completo.
- Para un esquema distinto de `public`, ejecutar antes `SET search_path TO nombre_esquema;`.

En desarrollo se usa un proyecto de **Neon** (PostgreSQL 17 en la nube) con la
base `museo_egipcio`; funciona igual con un PostgreSQL local.

### 2. Variables de entorno

| Variable | Uso |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://HOST/museo_egipcio?sslmode=require` (Neon exige SSL) |
| `DB_USERNAME`, `DB_PASSWORD` | Credenciales de PostgreSQL |
| `SESSION_TIMEOUT` | Opcional, inactividad de sesión (por defecto `30m`) |
| `MUSEO_CUENTAS_PRUEBA` | `true` para crear cuentas de prueba (solo perfil dev) |
| `MUSEO_ADMIN_CORREO`, `MUSEO_ADMIN_PASSWORD` | Cuenta de prueba de administrador |
| `MUSEO_EMPLEADO_CORREO`, `MUSEO_EMPLEADO_PASSWORD` | Cuenta de prueba de empleado |
| `MUSEO_CLIENTE_CORREO`, `MUSEO_CLIENTE_PASSWORD` | Cuenta de prueba de cliente (opcional) |

Guárdalas en un archivo `.env` en la raíz (está en `.gitignore`) o como
variables de entorno de Windows / de la configuración de ejecución del IDE
(IntelliJ: *Run → Edit Configurations → Environment variables*). Para cargar el
`.env` en PowerShell antes de ejecutar:

```powershell
Get-Content .env | Where-Object { $_ -match '^[A-Z_]+=' } | ForEach-Object { $k,$v = $_ -split '=',2; Set-Item "env:$k" $v }
mvn spring-boot:run
```

### 3. Perfiles

- **dev** (por defecto): HTTP local, cookie de sesión sin `Secure`, cuentas de
  prueba solo si `MUSEO_CUENTAS_PRUEBA=true`.
- **prod** (`SPRING_PROFILES_ACTIVE=prod`): la conexión se arma con `DB_HOST`,
  `DB_PORT`, `DB_NAME`, `DB_SCHEMA`, `DB_USERNAME`, `DB_PASSWORD` y
  `DB_SSLMODE`, preparada para el servidor institucional (172.17.42.121:5432)
  sin conectarse aún. Cookie `Secure`, plantillas en caché y nunca cuentas de
  prueba. `FORWARD_HEADERS=native` solo si un proxy confiable termina HTTPS.

### 4. Cuentas de prueba y primer administrador de producción

Con `MUSEO_CUENTAS_PRUEBA=true` en dev, al arrancar se crean las cuentas
definidas por variables de entorno: contraseña con BCrypt, sin duplicar y sin
modificar cuentas existentes. Los clientes también pueden crearse desde
`/registro`.

En producción nunca se crean cuentas automáticamente. Para el primer
administrador: registrarse por `/registro` y luego, con acceso autorizado a la
base, ejecutar
`UPDATE usuarios SET rol_id = (SELECT id FROM roles WHERE nombre = 'ADMINISTRADOR') WHERE correo = 'correo@institucion';`.

### 5. Cómo funciona

- **Registro:** `AuthController` recibe `RegistroUsuarioDTO` (solo cinco
  campos; un `@InitBinder` ignora cualquier parámetro extra como `rol` o
  `bloqueado`). Valida con Bean Validation (correo `@Email`, contraseña
  `^.{8,}$`), comprueba coincidencia, límite de 72 bytes de BCrypt y correo
  duplicado. `UsuarioService` asigna CLIENTE, `bloqueado=false`, la fecha del
  servidor y el hash BCrypt, y guarda usuario y evento de bitácora en una
  misma transacción. La restricción UNIQUE de PostgreSQL cubre los registros
  simultáneos.
- **BCrypt:** guarda un hash con sal aleatoria y factor de coste (`$2a$10$…`);
  no se puede descifrar. Al iniciar sesión, Spring Security vuelve a calcular
  el hash con la sal guardada y lo compara.
- **Autenticación:** `CustomUserDetailsService` carga el usuario por correo
  normalizado y construye `UsuarioAutenticado` con la autoridad `ROLE_<rol>` y
  la cuenta bloqueada si `bloqueado=true`. Spring Security compara la
  contraseña; no hay código propio que lo haga.
- **Sesiones:** gestionadas por Spring Security; el identificador se renueva
  tras el login (protección contra fijación), expira tras 30 min de
  inactividad, la cookie es `HttpOnly` y `SameSite=Lax`, y en prod `Secure`.
  HTTPS se verificará en el despliegue institucional.
- **Autorización (`SecurityConfig`):** Home, Galería, Historia, login,
  registro, tickets, reservas y recursos estáticos son públicos;
  `/cliente/**`, `/empleado/**` y `/admin/**` exigen su rol; todo lo demás se
  deniega. Sin jerarquía: un administrador no entra al panel del cliente.
- **Bitácora:** `BitacoraService` guarda acción, detalle, IP
  (`getRemoteAddr`, IPv4 o IPv6, sin confiar en `X-Forwarded-For`), fecha y
  usuario si existe. Eventos: `REGISTRO_USUARIO`, `LOGIN_EXITOSO`,
  `LOGIN_FALLIDO`, `ACCESO_CUENTA_BLOQUEADA`, `LOGOUT` y `ACCESO_DENEGADO`.
  Nunca se guardan contraseñas, hashes, cookies ni tokens.
- **Límite de registro:** `LimiteIntentosRegistro` permite 10 envíos de
  `/registro` por IP y hora (configurable con `REGISTRO_MAX_INTENTOS` y
  `REGISTRO_VENTANA`); al superarlo responde 429. Mitiga que alguien pruebe
  correos en masa para saber cuáles están registrados, ya que el registro sí
  informa de correos duplicados. IPv6 se agrupa por prefijo /64 (un cliente
  no puede rotar direcciones dentro de su bloque). Además, un presupuesto
  global cuenta solo los envíos con correos ya registrados (50 por hora,
  `REGISTRO_MAX_COINCIDENCIAS_GLOBAL`): al agotarse, el registro sigue
  funcionando para todos pero el formulario muestra un mensaje genérico en vez
  de confirmar que el correo existe, y se escribe una advertencia en el log.
  Así nadie puede bloquear el registro de los demás. La tabla de orígenes se purga y no supera 10.000 entradas. El contador
  vive en memoria (un solo servidor). Pendiente para cuando exista envío de correos: responder siempre
  con un mensaje genérico y avisar al titular por correo.
- **Bloqueo:** preparado para el futuro CRUD administrativo. Ese bloqueo
  también deberá invalidar las sesiones ya abiertas del usuario.

Consultas de verificación (sin hashes):

```sql
SELECT u.id, u.nombres, u.apellidos, u.correo, r.nombre AS rol, u.bloqueado, u.fecha_registro
FROM usuarios u INNER JOIN roles r ON u.rol_id = r.id;

SELECT b.id, u.correo, b.accion, b.detalle, b.ip_cliente, b.fecha_hora
FROM bitacora b LEFT JOIN usuarios u ON b.usuario_id = u.id
ORDER BY b.fecha_hora DESC;
```

## Fase 05: compra simulada de tickets

> Las compras son **simuladas**: no se realiza ningún cargo real. Toda compra
> nueva queda **PENDIENTE** de aprobación del administrador. El QR es solo una
> **referencia de compra**, no una entrada válida. Precios, horarios y
> capacidades son **demostrativos** (no son datos oficiales del museo).

### Migración y datos

Ejecutar en orden sobre la base (idempotentes, sin `DROP`):

1. `database/migraciones/001_autenticacion.sql` (ya aplicada en la Fase 04).
2. `database/migraciones/002_modulo_tickets.sql`: crea `tipos_entrada`,
   `horarios_visita`, `compras` y `detalle_compra` e inserta los tipos
   Adulto USD 20.00, Estudiante USD 12.00 y Niño USD 8.00.

`database/esquema.sql` es el script consolidado para instalar desde cero.

Los horarios no se insertan con fechas fijas: con `museo.horarios.generar-al-iniciar=true`
(activo en el perfil dev) la aplicación crea al arrancar los que falten para
los próximos `HORARIOS_DIAS` días (30) a las 09:00, 10:00, 12:00, 14:00, 16:00 y
18:00, con `HORARIOS_CAPACIDAD` (50) plazas. No duplica, no cambia capacidades
ni reactiva horarios desactivados. Para generar más días basta con reiniciar.

### Modelo relacional

- Un **usuario** tiene muchas **compras**; cada compra pertenece a un único
  cliente y a un único **horario**.
- Una compra tiene varios **detalles** (uno por tipo, `UNIQUE(compra_id,
  tipo_entrada_id)`), cada uno con su `precio_unitario` histórico.
- `revisado_por`, `fecha_revision` y `observacion_revision` quedan listos para
  la aprobación del administrador. No hay borrados en cascada: el histórico
  se conserva.

### Flujo y reglas

1. **Fecha y horario** (`/tickets`, público): calendario propio con CSS Grid;
   las fechas y cupos llegan de `GET /api/tickets/fechas` y
   `GET /api/tickets/horarios?fecha=AAAA-MM-DD`.
2. **Entradas**: tipos renderizados con `th:each` desde PostgreSQL; total
   informativo en centavos; máximo `TICKETS_MAX_ENTRADAS` (10) y nunca más que
   los cupos.
3. **Confirmación**: solo para `ROLE_CLIENTE` (invitados ven enlaces a login y
   registro; empleados y administradores, un aviso). `POST /cliente/compras`
   con CSRF; sin datos bancarios.
4. **Comprobante** (`/cliente/compras/{codigo}`) con QR, estado e impresión
   (`window.print()` + `@media print`).

- **Precios y total:** el navegador solo envía horario, tipos, cantidades y el
  token. `CompraService` lee los precios en PostgreSQL y calcula subtotales y
  total con `BigDecimal`. Usuario, estado y precios enviados se ignoran.
- **Disponibilidad:** `cupos = capacidad − entradas de compras PENDIENTES y
  APROBADAS` (las RECHAZADAS liberan cupo), en una única consulta agregada.
- **Sobreventa:** la compra se crea en una transacción que bloquea el horario
  con `PESSIMISTIC_WRITE` (`SELECT … FOR UPDATE`), recalcula cupos y guarda
  compra, detalles y bitácora juntos.
- **Duplicados:** botón deshabilitado al enviar, Post/Redirect/Get y un token
  de operación UUID emitido por el servidor en la sesión, con `UNIQUE` en
  PostgreSQL. Reenviar el mismo token con los mismos datos devuelve la misma
  compra; con otros datos o sin haber sido emitido, se rechaza.
- **Código:** `GME-XXXXXXXX-XXXX` con 48 bits aleatorios (`SecureRandom`),
  `UNIQUE` y reintento ante colisión.
- **QR:** generado localmente con ZXing 3.5.3 (`/cliente/compras/{codigo}/qr`,
  PNG `no-store`); contiene solo `GME:COMPRA:<codigo>`.
- **Propiedad:** comprobante y QR comprueban que la compra sea del usuario
  autenticado; si no, responden **404**.
- **Bitácora:** `COMPRA_TICKET_REGISTRADA` con usuario, IP, fecha y detalle
  (código, entradas, total y estado), en la misma transacción de la compra.
- **Zona horaria:** "hoy" y "horario pasado" usan `MUSEO_ZONA_HORARIA`
  (Africa/Cairo), no la zona del servidor.
- **Histórico:** `CompraService.comprasDelUsuario` y las consultas por fecha,
  estado y horario quedan preparadas para los paneles futuros.

Consultas de verificación:

```sql
SELECT c.codigo, u.correo, h.fecha AS fecha_visita, h.hora, c.total, c.estado, c.fecha_compra
FROM compras c JOIN usuarios u ON c.usuario_id = u.id JOIN horarios_visita h ON c.horario_id = h.id
ORDER BY c.fecha_compra DESC;

SELECT c.codigo, t.nombre AS tipo_entrada, d.cantidad, d.precio_unitario, d.subtotal
FROM detalle_compra d JOIN compras c ON d.compra_id = c.id JOIN tipos_entrada t ON d.tipo_entrada_id = t.id
ORDER BY c.id DESC;

SELECT u.correo, b.accion, b.detalle, b.ip_cliente, b.fecha_hora
FROM bitacora b LEFT JOIN usuarios u ON b.usuario_id = u.id
WHERE b.accion = 'COMPRA_TICKET_REGISTRADA' ORDER BY b.fecha_hora DESC;
```

## Fase 06: reserva de salas

> Las reservas son **simuladas**: no se realiza ningún cargo real. Toda
> solicitud nueva queda **PENDIENTE**; la revisión del administrador se
> implementará más adelante. Salas, capacidades, precios y horarios son
> **demostrativos**. Las reservas PENDIENTES y APROBADAS ocupan su horario; las
> RECHAZADAS lo liberan. No hay expiración automática: una solicitud pendiente
> sigue así hasta que un administrador la revise.

### Migración y catálogo

`database/migraciones/003_modulo_reservas.sql` (idempotente, sin `DROP`) crea
`salas` y `reservas_salas` e inserta tres salas (09:00 a 18:00):

| Sala | Capacidad | Precio por hora |
| --- | --- | --- |
| Sala de conferencias | 50 | USD 40.00 |
| Sala de exposiciones | 100 | USD 65.00 |
| Sala de eventos | 150 | USD 90.00 |

Las imágenes reutilizan ilustraciones académicas locales (provisionales). Un
usuario tiene muchas reservas; una sala, muchas reservas en horarios distintos;
cada reserva guarda su `precio_hora` histórico y los campos de revisión
(`revisado_por`, `fecha_revision`, `observacion_revision`) quedan listos para el
administrador. No hay borrados en cascada.

### Reglas (centralizadas en `ReglasReserva`)

- Horizonte de `RESERVAS_HORIZONTE_DIAS` (90) días, en la zona horaria del museo.
- Bloques de una hora; inicio y fin en punto; de 1 a 4 horas seguidas.
- Dentro del horario de la sala, sin bloques ya transcurridos y sin superar la
  capacidad.
- Total = precio por hora (PostgreSQL) × horas, con `BigDecimal`. Si el precio
  cambió desde el resumen (`totalEsperado`), se pide confirmar de nuevo.

### Superposición y concurrencia

- Intervalos `[inicio, fin)`: hay cruce si
  `inicio_existente < fin_solicitado AND fin_existente > inicio_solicitado`,
  en la misma sala, fecha y estados PENDIENTE/APROBADA (JPQL parametrizado).
  Con una reserva de 10:00 a 12:00 se rechazan 09-11, 11-13 y 10-12, y se
  aceptan 09-10 y 12-13.
- La solicitud se guarda en una transacción que bloquea la sala con
  `PESSIMISTIC_WRITE`, vuelve a consultar los cruces y guarda la reserva y su
  evento de bitácora juntos.
- Duplicados: mismo mecanismo que tickets (token de operación del servidor en
  la sesión con `UNIQUE`, Post/Redirect/Get y botón deshabilitado).

### Rutas y seguridad

| Ruta | Acceso |
| --- | --- |
| `GET /reservas` | Público (catálogo, calendario y bloques) |
| `GET /api/reservas/disponibilidad`, `/api/reservas/cotizacion` | Público, solo GET y sin datos personales |
| `POST /reservas/borrador` | Público con CSRF (guarda la selección del invitado) |
| `POST /cliente/reservas` | CLIENTE |
| `GET /cliente/reservas/{codigo}` | Solo el propietario (404 en otro caso) |

La disponibilidad pública devuelve solo bloques y estados: nunca nombres,
correos, motivos, observaciones ni códigos de otras reservas. Motivo y
observaciones se muestran con `th:text` (escapados).

**Bitácora:** `RESERVA_SALA_REGISTRADA` con usuario, IP, fecha y detalle
(código, sala, fecha, horario, asistentes, total y estado), sin el texto del
motivo ni de las observaciones.

**Preparado para fases posteriores:** `ReservaService.reservasDelUsuario`
(con filtro por estado), consultas por estado, fecha y sala, y
`ReservaSala.registrarRevision` para el administrador. Los futuros cambios de
capacidad u horario de una sala deberán comprobar su compatibilidad con las
reservas existentes y respetar el mismo bloqueo.

Consultas de verificación:

```sql
SELECT r.codigo, u.correo, s.nombre AS sala, r.fecha_evento, r.hora_inicio, r.hora_fin,
       r.numero_asistentes, r.total, r.estado
FROM reservas_salas r JOIN usuarios u ON r.usuario_id = u.id JOIN salas s ON r.sala_id = s.id
ORDER BY r.fecha_solicitud DESC;

-- Debe devolver cero filas:
SELECT r1.codigo, r2.codigo FROM reservas_salas r1
JOIN reservas_salas r2 ON r1.sala_id = r2.sala_id AND r1.fecha_evento = r2.fecha_evento AND r1.id < r2.id
 AND r1.hora_inicio < r2.hora_fin AND r1.hora_fin > r2.hora_inicio
WHERE r1.estado IN ('PENDIENTE','APROBADA') AND r2.estado IN ('PENDIENTE','APROBADA');
```

### Mejoras transversales de esta entrega

- **Verificación humana en el registro:** una suma generada y comprobada en el
  servidor (un solo uso). El aviso de "correo ya registrado" solo aparece tras
  superarla, lo que frena altas automáticas y la enumeración de correos.
- **Selección conservada tras el login:** tickets y reservas guardan la
  selección del invitado en la sesión del servidor y la restauran una sola vez
  al volver (`DestinoTrasLogin` solo admite `/tickets` y `/reservas`).
- **Calendario compartido** (`calendario.js`) y tokens de operación comunes
  (`TokensOperacion`) para tickets y reservas.
- Se eliminó el controlador de páginas provisionales: ya no queda ninguna.

## Fase 07: panel del cliente

Espacio personal del perfil CLIENTE (RF-04). Reutiliza los servicios, entidades
y comprobantes de las fases 05 y 06; no crea tablas nuevas.

| Ruta | Función |
| --- | --- |
| `GET /cliente` | Resumen: estadísticas, actividad reciente, próximas visitas y reservas, accesos rápidos |
| `GET /cliente/compras` | Histórico de compras con filtros y paginación |
| `GET /cliente/reservas` | Histórico de reservas con filtros y paginación |
| `GET /cliente/perfil` | Datos personales (solo lectura) |
| `GET /cliente/seguridad` · `POST /cliente/seguridad/password` | Cambio de contraseña |
| `GET /cliente/compras/{codigo}`, `/qr`, `/cliente/reservas/{codigo}` | Comprobantes existentes (solo el propietario) |

- **Estadísticas:** se calculan en PostgreSQL con `COUNT ... GROUP BY estado`
  sobre los registros del cliente; no se guardan contadores. "Pendientes" y
  "Aprobadas" suman compras y reservas.
- **Próximas visitas y reservas:** solo las APROBADAS con fecha futura (las
  pendientes aparecen en la actividad, no como visitas confirmadas).
- **Históricos:** consulta JPQL paginada (10 por página, más recientes primero)
  que siempre incluye `usuario.id` del cliente de la sesión. Filtros: estado y
  rango de fechas de **compra/solicitud** (desde 00:00 inclusive hasta el inicio
  del día siguiente, hora del museo). Los totales son los históricos guardados.
- **Propiedad:** el usuario sale siempre de la sesión; ningún formulario acepta
  un id de usuario. Un comprobante ajeno responde 404.
- **Cambio de contraseña** (`UsuarioService.cambiarPassword`, `@Transactional`):
  valida la actual con `passwordEncoder.matches`, exige 8+ caracteres,
  coincidencia y que sea diferente; guarda `passwordEncoder.encode(nueva)` y
  registra `CAMBIO_PASSWORD` (usuario, fecha, IP) en la misma transacción. Un
  intento con la contraseña actual incorrecta registra `CAMBIO_PASSWORD_FALLIDO`.
  Nunca se guardan contraseñas en la bitácora.
- **Sesión:** tras el cambio se cierran todas las sesiones del usuario (también
  en otros navegadores, ver Fase 08) y se vuelve a `/login?passwordActualizada`.
  Si una cuenta se bloquea, el panel lo detecta en la siguiente petición y
  cierra la sesión.
- **Vistas:** `templates/cliente/*`, fragmentos `panel-header`,
  `cliente-sidebar` y `panel` (estado, filtros, paginación), estilos
  `panel.css` (reutilizable por los demás paneles) y `cliente.css`.

## Fase 08: panel del empleado

Gestión de la información dinámica del sitio (RF-03). Todo `/empleado/**` exige
`ROLE_EMPLEADO`; además, cada operación relee al empleado en PostgreSQL y la
rechaza si su cuenta fue bloqueada.

### Contenidos migrados a PostgreSQL

Antes, exposiciones, galería, historia, modelo 3D y servicios estaban en listas
Java. `database/migraciones/004_contenidos_dinamicos.sql` (idempotente, sin
`DROP`) crea `exposiciones`, `imagenes_galeria`, `contenidos_historicos`,
`modelos_tridimensionales`, `servicios_museo` e `informacion_museo`, e inserta
los mismos textos e imágenes que había antes (`ON CONFLICT (clave) DO NOTHING`:
nunca sobrescribe cambios de un empleado). `HomeService`, `GaleriaService` e
`HistoriaService` leen ahora solo de PostgreSQL: un cambio se ve en la siguiente
visita, sin reiniciar ni recompilar. Aplicada en Neon dos veces sin duplicados.

### Rutas

| Módulo | Ruta | Operaciones |
| --- | --- | --- |
| Resumen | `/empleado` | 8 indicadores (COUNT), compras de los últimos 7 días, compras recientes |
| Exposiciones | `/empleado/exposiciones` | crear, editar, desactivar/reactivar; filtros por tipo y estado |
| Galería | `/empleado/galeria` | crear, editar, desactivar/reactivar; filtros por categoría y estado |
| Historia | `/empleado/historia`, `/empleado/modelos/{id}` | contenidos por sección y datos del modelo 3D |
| Servicios | `/empleado/servicios` | crear, editar, desactivar/reactivar (icono de una lista fija) |
| Información | `/empleado/informacion` | editar textos de las tarjetas del Home |
| Salas | `/empleado/salas` | crear, editar, desactivar/reactivar |
| Tipos de entrada | `/empleado/entradas` | crear, editar precio, desactivar/reactivar |
| Horarios | `/empleado/horarios` | crear, capacidad, activar/desactivar, generar por rango (máx. 30 días) |
| Históricos | `/empleado/historial/compras`, `/empleado/historial/reservas` | todos los clientes, filtros, paginación, detalle de solo lectura |

Crear y editar usan la misma plantilla; los cambios de estado son POST con CSRF
y piden confirmación. Nada se borra: se desactiva (`activo = false`).

### Reglas que protegen los datos históricos

- **Precios:** compras (`detalle_compra.precio_unitario`) y reservas
  (`reservas_salas.precio_hora`, `total`) guardan su precio; cambiarlo solo
  afecta a operaciones nuevas. Si un precio cambia mientras un cliente tiene el
  resumen abierto, la compra pide confirmar de nuevo (`totalEsperado`).
- **Salas:** no se puede reducir la capacidad por debajo de los asistentes de una
  reserva futura PENDIENTE/APROBADA, ni dejarla fuera del nuevo horario, ni
  desactivar la sala si tiene reservas futuras. Se usa el mismo bloqueo
  `PESSIMISTIC_WRITE` que las reservas.
- **Horarios:** la capacidad no baja de las entradas ocupadas (PENDIENTE +
  APROBADA); fecha y hora no se editan; no se desactiva un horario futuro con
  compras. Mismo bloqueo que las compras. La generación por rango no duplica, no
  cambia capacidades ni reactiva horarios.
- **Historia:** las secciones Historia, Indicadores, Barca y Legado no pueden
  quedarse sin contenido activo.

### Recursos multimedia

Se eligió el **selector de recursos existentes** (sin subida de archivos):
`RecursosMultimedia` lista las imágenes de `static/img` y los modelos GLB/glTF de
`static/models`, y el servidor rechaza cualquier ruta que no esté en esa lista.

### Histórico general de compras

Compras de todos los clientes con filtros por **fecha de compra** (desde las
00:00 del día inicial hasta el comienzo del día siguiente al final, hora del
museo), estado y texto (código, nombre o correo; los comodines `%` y `_` se
eliminan). Diez registros por página. Los indicadores (compras, entradas,
pendientes, aprobadas, rechazadas e importe aprobado) se calculan con consultas
agregadas sobre todo el filtro; las entradas se suman por detalle para no
multiplicar totales. El detalle es de solo lectura y no usa las rutas del cliente.

### Bitácora

Cada creación, edición y cambio de estado registra un evento en la misma
transacción (`EXPOSICION_CREADA`, `SALA_ACTUALIZADA`, `HORARIOS_GENERADOS`…) con
el empleado, la IP, la fecha y un detalle que incluye el ID y lo que cambió (por
ejemplo, `precio: 20.00 → 25.00`). Una operación rechazada no deja evento de éxito.

### Corrección incluida

Al cambiar la contraseña del cliente ahora se cierran **todas** sus sesiones
(`SessionRegistry` de Spring Security), no solo la actual. Limitación: el
registro vive en la memoria de una única instancia de Tomcat.

```sql
-- Acciones realizadas por empleados
SELECT u.correo, b.accion, b.detalle, b.ip_cliente, b.fecha_hora
FROM bitacora b JOIN usuarios u ON b.usuario_id = u.id JOIN roles r ON u.rol_id = r.id
WHERE r.nombre = 'EMPLEADO' ORDER BY b.fecha_hora DESC;
```

## Fase 09: panel del administrador

Perfil ADMINISTRADOR (RF-02). Todo `/admin/**` exige `ROLE_ADMINISTRADOR` y cada
operación relee al administrador en PostgreSQL (`AdminService.adminActivo`): una
cuenta bloqueada no puede actuar aunque tenga una sesión abierta. No hubo cambios
de esquema (los campos de revisión ya existían): no hay migración 005.

### Rutas

| Ruta | Función |
| --- | --- |
| `/admin` | Resumen: 9 indicadores (COUNT), 5 solicitudes pendientes recientes, 5 usuarios recientes |
| `/admin/usuarios` (`/nuevo`, `/{id}`, `/{id}/editar`) | Listado con filtros (texto, rol, estado, fechas) y paginación; crear, ver, editar |
| `POST /admin/usuarios/{id}/bloquear` · `/desbloquear` | Bloqueo lógico y desbloqueo |
| `/admin/roles` | Los tres roles, cuántos usuarios tiene cada uno y qué pueden hacer |
| `/admin/compras` · `/admin/reservas` | Cola de pendientes (por defecto) o histórico completo (`?estado=`) con filtros |
| `/admin/compras/{codigo}` · `/admin/reservas/{codigo}` | Detalle con información de revisión |
| `POST …/{codigo}/aprobar` · `…/{codigo}/rechazar` | Decisión con observación (obligatoria al rechazar) |

### Usuarios y roles

- **CRUD con eliminación lógica:** crear, consultar, editar y *bloquear* (nunca
  se borra una cuenta, para conservar sus compras, reservas y bitácora).
- Creación con `CrearUsuarioDTO` (mismas reglas que el registro, BCrypt, correo
  único también protegido por `UNIQUE`) y edición con `EditarUsuarioDTO` (sin
  contraseña ni estado). El registro público sigue creando solo CLIENTES.
- **Verificación de identidad:** crear un ADMINISTRADOR o dar/quitar ese rol
  exige escribir la contraseña del administrador que actúa.
- **Protección:** un administrador no puede bloquearse ni cambiar su propio rol,
  y nunca se deshabilita al último administrador activo. Para que dos
  operaciones simultáneas no lo burlen, se bloquea la fila del rol ADMINISTRADOR
  (`SELECT … FOR UPDATE`) antes de contar.
- Si un cliente pasa a ser empleado conserva sus compras y reservas; las vuelve a
  ver si recupera el rol CLIENTE.

### Revocación de sesiones

Al bloquear una cuenta o cambiar su rol o su correo, después de confirmar la
transacción se marcan como expiradas todas sus sesiones (`SessionRegistry`,
`SesionesUsuario`): la siguiente petición va a `/login?expirada`. Además, los
paneles y las compras/reservas releen al usuario en cada operación. Limitación:
el registro de sesiones vive en la memoria de una única instancia de Tomcat.

### Aprobación de solicitudes

- **Máquina de estados:** solo `PENDIENTE → APROBADA` o `PENDIENTE → RECHAZADA`;
  la decisión es definitiva. Se guarda el administrador, la fecha de revisión y
  la observación (visible para el cliente). Total, detalles y horarios no cambian.
- **Disponibilidad:** PENDIENTE y APROBADA ocupan, RECHAZADA libera. Como se
  calcula a partir del estado, aprobar no vuelve a descontar cupos ni a ocupar la
  sala; rechazar los libera automáticamente.
- **Validaciones:** no se aprueba una compra cuya visita ya pasó, ni una reserva
  cuyo evento comenzó, con la sala desactivada, sin capacidad, fuera de horario o
  con cruces (la consulta excluye la propia reserva). Se pueden rechazar.
- **Concurrencia:** se bloquea primero el horario (o la sala) y después la
  solicitud, el mismo orden que al crearla; tras los bloqueos se comprueba de
  nuevo que siga PENDIENTE. Si otro administrador ya decidió, se informa
  «Esta solicitud ya fue revisada» y no se registra otro evento.

### Bitácora

`USUARIO_CREADO_ADMIN`, `USUARIO_ACTUALIZADO`, `ROL_USUARIO_MODIFICADO`,
`USUARIO_BLOQUEADO`, `USUARIO_DESBLOQUEADO`, `COMPRA_TICKET_APROBADA/RECHAZADA`
y `RESERVA_SALA_APROBADA/RECHAZADA`, en la misma transacción que el cambio. El
responsable es siempre el administrador; el usuario o la solicitud afectados van
en el detalle (por ejemplo, «Usuario ID 8: cambio de rol CLIENTE → EMPLEADO»).
Nunca se guardan contraseñas. La interfaz de consulta de la bitácora llega en la
Fase 10 (en el menú aparece como «próximamente», sin enlace).

## Fase 10: bitácora y auditoría

Interfaz de consulta de la bitácora existente (no se creó otra), solo para
`ROLE_ADMINISTRADOR`. Matriz de cobertura: [`docs/matriz-auditoria.md`](docs/matriz-auditoria.md).

| Ruta | Función |
| --- | --- |
| `GET /admin/bitacora` | Indicadores, filtros, tabla paginada (20/50/100 por página) |
| `GET /admin/bitacora/{id}` | Detalle de un evento |
| `POST /admin/bitacora/exportar` | CSV de los eventos filtrados (con CSRF; queda auditado) |

No hay rutas para crear, editar ni borrar eventos: la bitácora es de **solo
lectura** desde la aplicación. (Un administrador de PostgreSQL sí podría
modificarla; para impedirlo habría que dar al usuario de la aplicación solo
`SELECT` e `INSERT` sobre `bitacora`, algo que se decidirá en el despliegue.)

### Modelo y migración

`database/migraciones/005_auditoria_integral.sql` añade solo `rol_responsable`
(rol en el momento del evento) e índices para `rol_responsable` e `ip_cliente`.
Los eventos antiguos quedan con rol «No registrado»: no se inventa. El **módulo**
(Autenticación, Compras, Salas…) y el **resultado** (EXITOSO, FALLIDO, DENEGADO) se
deducen del nombre de la acción (`AccionBitacora`), así se aplican también a los
eventos antiguos sin columnas extra. El resultado es el de la acción: rechazar una
compra es una operación EXITOSA aunque la compra quede RECHAZADA. Un inicio de
sesión fallido se guarda con rol ANONIMO (la persona no estaba autenticada).

### Registro, fechas e IP

- **Registro automático:** cada servicio llama a `BitacoraService.registrar(...)`
  dentro de su transacción (propagación REQUIRED): el cambio y su evento se
  guardan juntos o ninguno. Los eventos de seguridad (login, logout, acceso
  denegado) se guardan solos desde los manejadores de Spring Security.
- **Fecha:** `Instant.now()` del servidor, guardado como `TIMESTAMPTZ`. Se muestra en
  `America/Guayaquil` (configurable con `AUDITORIA_ZONA_HORARIA`); los horarios de
  visita y reservas siguen en la hora del museo.
- **IP:** `request.getRemoteAddr()` (IPv4 o IPv6; en local aparece `127.0.0.1` o
  `0:0:0:0:0:0:0:1`). No se confía en `X-Forwarded-For`; detrás de un proxy en el
  despliegue habrá que configurarlo, o se registrará la IP del proxy.
- **Nunca** se guardan contraseñas, hashes, cookies, tokens ni identificadores de sesión.

### Filtros, indicadores y exportación

- Filtros GET combinables, resueltos en PostgreSQL con JPQL parametrizado: fechas
  (desde las 00:00 del día inicial hasta el comienzo del día siguiente al final),
  usuario (nombre o correo), rol histórico, módulo, acción, resultado e IP, más
  accesos rápidos «Hoy / 7 días / 30 días». Orden: más reciente primero (desempate por ID).
- Indicadores globales con `COUNT`: eventos totales, de hoy, usuarios con
  actividad, inicios de sesión fallidos y accesos denegados de hoy.
- Exportación CSV en UTF-8 (con BOM para Excel), comillas escapadas y apóstrofo
  delante de valores que empiezan por `= + - @` (evita fórmulas). Límite de 5000
  eventos (`AUDITORIA_LIMITE_EXPORTACION`): si se supera, se pide reducir el
  rango; nunca se recorta en silencio. El evento `BITACORA_EXPORTADA` se registra
  después de leer los datos, así no entra en el propio archivo.

## Fase 11: integración, pruebas y validación

En esta fase no se agregaron módulos. Se validó el sistema completo, se
corrigieron los defectos encontrados y se documentaron las evidencias.
Conclusión: **LISTO CON OBSERVACIONES**. Quedan pendientes HTTPS, Tomcat
institucional, el esquema en PostgreSQL vacío y algunas verificaciones
manuales.

### Documentación de pruebas (`docs/`)

| Archivo | Contenido |
| --- | --- |
| `informe-pruebas.md` | Informe técnico: entorno, metodología, resultados, limitaciones y conclusión |
| `matriz-cumplimiento-rf.md` | 14 requerimientos funcionales (primer avance y docente) con su estado |
| `matriz-cumplimiento-rnf.md` | 22 requerimientos no funcionales con mediciones reales |
| `matriz-casos-prueba.md` | 99 casos: 88 aprobados, 0 fallidos, 4 bloqueados y 7 no ejecutados |
| `registro-defectos.md` | Defectos encontrados, corrección y estado |
| `inventario-rutas.md` | Todas las rutas con método, rol, función y requerimiento |
| `matriz-auditoria.md` | Qué acciones se registran en la bitácora y cómo |
| `pruebas-companeros.md` | Formato para las pruebas con cinco compañeros (Fase 12) |
| `evidencias/` | Resultados reales: acceso, cabeceras, tiempos, integridad SQL, Lighthouse, responsive y compilación |

### Resultados principales (01/12/2026)

- **Compilación:** `mvn clean verify` pasa las 107 pruebas y genera el WAR (61 MB).
- **Context path:** el WAR, ejecutado bajo `/gran-museo-egipcio`, funciona con login, recursos, API y redirecciones.
- **Acceso por rol:** se probaron 13 rutas × 4 perfiles por HTTP directo, todos con el resultado esperado.
- **Lighthouse:** accesibilidad 100 en 17 páginas, incluidas 10 privadas evaluadas con sesión real.
- **Responsive:** 30 páginas × 3 resoluciones, sin desbordes horizontales.
- **Rendimiento:** los endpoints de disponibilidad tienen un p95 menor de 500 ms y el modelo 3D carga en menos de 3 s.
- **Integridad:** 13 consultas de solo lectura en PostgreSQL sin ningún problema.

### Correcciones de esta fase

- Rangos rápidos de la bitácora: ahora usan la fecha local en lugar de UTC.
- Galería: el `aria-label` de las tarjetas contiene el texto visible (WCAG 2.5.3).
- Dos pruebas nuevas: el CRUD de servicios queda auditado y se refleja en el
  Home, y dos administradores que revisan la misma compra a la vez solo
  aplican una decisión.

### Cómo repetir la validación

```powershell
mvn clean verify                         # pruebas y WAR (nunca con -DskipTests)
java -jar target/gran-museo-egipcio.war --spring.profiles.active=dev `
     --server.servlet.context-path=/gran-museo-egipcio
```

Después abre `http://localhost:8080/gran-museo-egipcio/`. Para la auditoría de
accesibilidad usa Lighthouse en Chrome (F12 → Lighthouse → Accessibility).
Los pasos de WAVE y del escenario integral manual están en
`docs/informe-pruebas.md`.

## Imágenes reales de la web

Las ilustraciones SVG se reemplazaron por fotografías reales de **Wikimedia
Commons** con licencia libre (dominio público, CC0, CC BY y CC BY-SA). Cada
una tiene su autor, su enlace y su licencia en la página pública `/creditos`
(enlazada desde el footer) y en `docs/creditos-imagenes.md`. En la galería,
esos datos también se guardan en la base y se muestran en el lightbox.

- Las fotos están en `static/img/**/*.jpg`, redimensionadas a un máximo de 1200 px.
- La migración `database/migraciones/006_imagenes_web.sql` actualiza las rutas,
  los textos alternativos y los créditos. Solo hace `UPDATE`, sin borrados, y
  ya está aplicada en Neon.
- El modelo 3D de Historia no es una fotografía: es una reconstrucción
  simplificada hecha para el proyecto.

## Recursos provisionales y pendientes

- La galería muestra doce ilustraciones académicas SVG locales: reutiliza siete
  recursos de `static/img/exposiciones/` y añade cinco bajo
  `static/img/galeria/`.
- Estas ilustraciones son recursos provisionales creados para el proyecto. Se
  reemplazarán únicamente por fotografías con autoría, fuente y licencia
  verificadas; mientras esos datos no existan, la aplicación no los inventa.
- El Home conserva su ilustración principal y sus recursos académicos locales.
- Modelo 3D: `static/models/historia/barca-solar-keops.glb` (167 KB, 2.292
  triángulos, validado sin errores con el glTF Validator de Khronos). Es un
  modelo **ilustrativo** generado por `tools/generar-barca-solar.mjs` para este
  proyecto; no es una réplica arqueológica. Autoría propia, sin licencia de
  terceros. La imagen previa `img/historia/barca-solar-previa.webp` es un
  render de ese mismo modelo.
- La sección de Keops reutiliza la ilustración `barca-solar.svg`; debe
  reemplazarse por una fotografía con licencia verificada.
- Los datos históricos e indicadores se contrastaron con Wikipedia
  («Grand Egyptian Museum» y «Khufu ship», consultados el 30/11/2026). Conviene
  confirmarlos con una fuente oficial del museo antes de la entrega final.
- La tarjeta «Recurso 3D pendiente» del Home no se modificó en esta fase.
- Horarios, fechas, ubicación y servicios son datos demostrativos, no
  información oficial.

## Alcance intencional

Las Fases 01–11 no incorporan pagos reales, cancelaciones ni reversión de decisiones,
subida de archivos, restablecimiento de contraseñas ni despliegue
institucional. Cada elemento se desarrollará en su módulo correspondiente.

## Verificación de esta entrega

Resultados observados el 01/12/2026 al cerrar la Fase 10:

- `mvn test`: 105 pruebas superadas (H2 en memoria), 7 nuevas de la bitácora:
  acceso solo del administrador y CSRF en la exportación; filtros por módulo, rol,
  resultado, usuario, IP, acción y fechas (y errores de validación); rol histórico
  que no cambia al cambiar el rol del usuario; login fallido como ANONIMO/FALLIDO
  sin la contraseña; exportación filtrada con comillas, tildes y fórmula escapada,
  auditada y sin incluirse a sí misma; exportación sin resultados; detalle y 404.
- Contra Neon: migración 005 ejecutada dos veces; `/admin/bitacora` responde 200;
  86 eventos, de ellos 84 antiguos como «No registrado»; filtros por módulo
  (Compras: 7), usuario, resultado y fecha; login fallido real guardado como
  ANONIMO; CSV de Compras con 7 eventos + encabezado; exportación auditada.

Resultados observados el 01/12/2026 al cerrar la Fase 09:

- `mvn test`: 98 pruebas superadas (H2 en memoria), 9 nuevas del administrador:
  acceso por rol y CSRF (todas las páginas responden); creación con correo
  duplicado, contraseña inválida, rol inexistente y administrador sin confirmar
  identidad; cambio de rol que cierra la sesión del afectado y queda auditado;
  autobloqueo y cambio del propio rol rechazados; bloqueo que cierra la sesión e
  impide entrar y desbloqueo que lo permite; dos administradores que se bloquean
  a la vez (solo uno lo logra); aprobación sin doble descuento y rechazo que
  libera cupos con motivo obligatorio y decisión definitiva; compra con visita
  pasada; reservas aprobada (intervalo ocupado) y rechazada (intervalo libre).
- Contra Neon: las 11 páginas del administrador responden 200; usuario de prueba
  creado, bloqueado (su sesión abierta pasó a `/login?expirada` y no pudo volver
  a entrar), desbloqueado (pudo entrar); autobloqueo rechazado. Compra de 2
  entradas: cupos 50 → 48, aprobada → siguen 48; compra de 3 → 45, rechazo sin
  motivo bloqueado, rechazo con motivo → 48; segunda revisión rechazada; el
  cliente ve estado, observación y aviso de comprobante no válido; QR intacto.
- Sin desbordamiento en 375, 788 y 1440 px en las 11 páginas.
- Reservas contra Neon: dos solicitudes de 10:00 y 15:00 ocupan sus bloques; la
  aprobada sigue ocupando y la rechazada vuelve a quedar DISPONIBLE; el cliente ve
  el estado y el motivo.
- Datos de prueba en Neon: cuentas `cliente.demo.fase09@museo.local` y
  `cliente.demo2.fase09@museo.local`, y las compras GME-56B98454-7397 (aprobada)
  y GME-5204295A-6191 (rechazada); reservas GME-RES-075642EF (aprobada) y
  GME-RES-88AA8281 (rechazada).

Resultados observados el 01/12/2026 al cerrar la Fase 08:

- `mvn test`: 89 pruebas superadas (H2 en memoria). Se eliminaron 48 pruebas
  unitarias de las antiguas listas Java (ya no existen) y se añadieron 11:
  acceso por rol y CSRF; exposición creada, editada y desactivada reflejada en el
  Home con sus tres eventos de bitácora; ruta de imagen no permitida; imagen
  desactivada fuera de la galería; sección de Historia que no queda vacía;
  precio nuevo sin alterar compras anteriores; capacidad de horario y
  desactivación con compras; generación sin duplicados y con límite de 30 días;
  reglas de salas con reservas futuras; histórico general con indicadores,
  búsqueda, rango de fechas y detalle; cierre de todas las sesiones al cambiar la
  contraseña.
- Contra Neon: migración 004 ejecutada dos veces sin duplicados; arranque con
  `ddl-auto=validate`; las 12 rutas del empleado responden 200; exposición
  creada → visible en el Home, editada → nombre actualizado, desactivada → oculta
  y conservada; bitácora con empleado, IP, fecha e ID afectado.
- Sin desbordamiento en 375, 788 y 1440 px en las 15 páginas del panel; páginas
  públicas, galería (12 tarjetas) y visor 3D sin cambios visibles.
- Pendiente: aprobación/rechazo y gestión de usuarios (Fase 09); subida de
  archivos (se usa el selector de recursos existentes); exportación CSV
  (opcional, no implementada); la tabla `exposiciones` de Neon conserva
  desactivada la exposición de prueba creada durante la verificación (ID 15).

Resultados observados el 01/12/2026 al cerrar la Fase 07:

- `mvn test`: 127 pruebas superadas (H2 en memoria), 9 del panel del cliente:
  estadísticas solo propias, histórico propio y filtro por estado, fechas
  invertidas, comprobante ajeno → 404, empleado → 403, cambio de contraseña
  correcto (hash nuevo, contraseña anterior inválida, evento sin contraseñas),
  contraseña actual incorrecta, validaciones (corta, no coincide, igual) y CSRF.
- Contra Neon con la cuenta de prueba: las cinco páginas responden 200; las
  estadísticas coinciden con los registros del cliente; el filtro con fechas
  invertidas muestra su mensaje.
- Sin desbordamiento horizontal en 375 px y 1440 px; menú lateral fijo en
  escritorio y desplegable en celular.
- El cambio de contraseña no se probó contra Neon para no alterar la cuenta de
  prueba del `.env`; está cubierto por las pruebas automatizadas.

Resultados observados el 01/12/2026 al cerrar la Fase 06:

- `mvn test`: 118 pruebas superadas (H2 en memoria), 12 del módulo de
  reservas: regla de superposición, cruces y contiguos, PENDIENTE/APROBADA
  ocupan y RECHAZADA libera, duración, capacidad, horario, fecha, minutos en
  punto, total en servidor y cambio de precio, precio histórico, datos
  manipulados ignorados, reenvío idempotente, token no emitido, roles, CSRF,
  comprobante privado, cuenta bloqueada, API sin datos personales, borrador
  tras login y solicitudes simultáneas.
- Migración 003 ejecutada dos veces en Neon sin duplicados; arranque con
  `ddl-auto=validate` correcto.
- Navegador real contra Neon: registro con verificación (respuesta incorrecta
  rechazada); invitado guarda su selección de tickets, inicia sesión y vuelve a
  `/tickets` con fecha, horario y entradas recuperados; reserva de la Sala de
  conferencias 10:00-12:00 para 20 personas (USD 80.00 validado por el
  servidor), validación de capacidad, motivo con HTML mostrado escapado y
  bloques 10-12 marcados como ocupados después.
- `curl` contra Neon: dos clientes distintos piden a la vez la misma sala y
  horario → uno aceptado y otro rechazado; contra 10:00-12:00 se rechazan
  09-11, 11-13 y 10-12 y se aceptan 09-10 y 12-13; otro cliente → 404 en el
  comprobante; empleado → 403; sin CSRF → 403.
- Consulta SQL de superposiciones activas: 0 filas.
- Bitácora: un `RESERVA_SALA_REGISTRADA` por reserva, con usuario e IP.
- `/api/reservas/disponibilidad`: ~0,32 s por consulta contra Neon (objetivo
  < 500 ms; la primera, en frío, 0,57 s).
- Sin desbordamiento en 375, 788 y 1920 px; salas en 1/2/3 columnas; resumen
  debajo en móvil y lateral en escritorio.
- Lighthouse (móvil) en `/reservas`: Accesibilidad 100, Buenas prácticas 100,
  SEO 100.
- Pendiente: aprobación/rechazo, históricos, CRUD de salas y cancelación por el
  cliente en sus fases; fotografías definitivas de las salas.

### Fase 05

Resultados observados el 30/11/2026 al cerrar la Fase 05:

- `mvn test`: 113 pruebas superadas (H2 en memoria), 11 del módulo de tickets:
  total calculado en el servidor con datos manipulados ignorados, estado
  PENDIENTE, bitácora, reenvío idempotente, token no emitido, cupos, máximo de
  entradas, tipo inactivo, cuenta bloqueada, roles y CSRF, propiedad del
  comprobante y del QR (QR decodificado con ZXing), compras simultáneas sin
  sobreventa y hora guardada sin desplazamiento de zona.
- Migración 002 ejecutada dos veces en Neon sin duplicados; arranque con
  `ddl-auto=validate` correcto; 180 horarios generados y sin duplicar al
  reiniciar.
- Navegador real contra Neon: invitado consulta fechas, horarios, precios y
  resumen (52.00 USD para 2 adultos + 1 estudiante) y se le pide iniciar
  sesión; límite de 10 entradas; cliente compra 4 entradas (60.00 USD),
  comprobante con QR, recarga sin nueva compra y cupos 50 → 46.
- `curl` contra Neon: dos compras simultáneas de 2 entradas con capacidad 3
  → una aceptada y otra rechazada; reenvío del token → misma compra; otro
  cliente → 404 en comprobante y QR; empleado → 403; sin CSRF → 403.
- Bitácora: un único `COMPRA_TICKET_REGISTRADA` por compra, con usuario, IP y
  fecha.
- `/api/tickets/horarios`: ~0,31 s por consulta contra Neon (objetivo < 500 ms).
- Sin desbordamiento en 375, 788 y 1920 px; resumen debajo en móvil y lateral
  en escritorio; impresión sin navbar, footer ni botones.
- Lighthouse (móvil) en `/tickets`: Accesibilidad 100, Buenas prácticas 100,
  SEO 100.
- Corregido durante las pruebas: `hibernate.jdbc.time_zone=UTC` desplazaba las
  columnas `TIME` según la zona del servidor; se eliminó y se repararon los
  horarios ya guardados en Neon.
- Pendiente: recuperar la selección tras iniciar sesión (el usuario debe
  elegirla de nuevo, y se le avisa); aprobación/rechazo, históricos y CRUD de
  tipos y horarios en sus fases.

### Fase 04

Resultados observados el 30/11/2026 al cerrar la Fase 04:

- `mvn test`: 96 pruebas superadas (H2 en memoria, nunca PostgreSQL real),
  incluidas 14 de seguridad de extremo a extremo.
- `esquema.sql` ejecutado dos veces en Neon (PostgreSQL 17): tres tablas y tres
  roles, sin duplicados. La aplicación arrancó con `ddl-auto=validate` sin
  errores (entidades y esquema coinciden).
- Navegador real y `curl` contra Neon:
  - Registro: errores de servidor junto a cada campo, contraseña no reenviada,
    datos válidos conservados, indicador JS de coincidencia, alta como
    CLIENTE con hash `$2a$10$`, duplicado detectado aunque cambien mayúsculas
    o espacios.
  - Login de los tres roles con redirección a `/cliente`, `/empleado` y
    `/admin`; identificador de sesión renovado; cookie `HttpOnly` y
    `SameSite=Lax`; mensaje genérico ante contraseña incorrecta o correo
    inexistente.
  - Matriz de acceso: invitado 302 al login en rutas privadas; cada rol 200
    solo en su panel y 403 con página «Acceso restringido» en los demás.
  - Cuenta bloqueada con SQL: login rechazado; desbloqueada: login correcto.
  - Logout por POST desde el navbar: sesión invalidada, navbar de invitado y
    acceso privado denegado después. `GET /logout` rechazado (403).
  - Bitácora: 18 eventos de los 6 tipos con usuario, detalle, IP (`::1`) y
    fecha; 0 detalles con contraseñas, hashes, cookies o tokens.
  - Registro, login: sin desbordamiento en 375, 788 y 1920 px.
  - Regresión: Home, filtros y Lightbox de Galería y visor 3D sin errores.
- Lighthouse (móvil) en `/registro`: Accesibilidad 100, Buenas prácticas 100.
- Pendiente: HTTPS y cookie `Secure` se verificarán en el despliegue
  institucional; la caducidad real de 30 min no se esperó en las pruebas.

### Fase 03

Resultados observados el 30/11/2026 al cerrar la Fase 03:

- `mvn clean package`: 84 pruebas superadas, 0 fallos, 0 errores; WAR generado
  con el modelo, Model Viewer y los recursos de Historia.
- WAR ejecutado con `--server.servlet.context-path=/museo`: todas las rutas
  internas incluyen `/museo`, el GLB y Model Viewer responden 200 y el modelo
  carga en el navegador.
- Navegador real (Chromium vía Playwright):
  - El GLB no se solicita antes de pulsar «Explorar modelo 3D».
  - Rotación con arrastre de ratón, zoom con la rueda y con los botones
    (los clics consecutivos se acumulan), giro con las flechas del teclado y
    «Restablecer vista» recupera la órbita inicial.
  - GLB bloqueado (404 simulado): imagen alternativa, mensaje, controles
    deshabilitados y contenido histórico intacto; «Reintentar» carga el modelo.
  - 375×667 y 788×1024: título antes que el visor, sin desbordamiento;
    1920×1080: visor a la izquierda en dos columnas. Controles ≥ 44 px.
  - Un solo H1, «Historia» activa con `aria-current="page"`, botones a
    `/tickets` y `/reservas`.
  - Home y Galería sin errores de consola ni recursos 4xx/5xx.
- Lighthouse (móvil) en `/historia`: Accesibilidad 100, Buenas prácticas 100,
  SEO 100. No se midió el rendimiento ni el objetivo de carga < 3 s.
- Los gestos táctiles reales no se probaron en un dispositivo físico.
- Model Viewer muestra en navegadores headless la advertencia interna
  «rAF timed out»; no procede del código del proyecto.

### Fase 02

Resultados observados el 30/11/2026 al cerrar la Fase 02:

- `mvn test`: 64 pruebas superadas, 0 fallos, 0 errores.
- `mvn package`: WAR generado en `target/gran-museo-egipcio.war`.
- Navegador real (Chromium vía Playwright) sobre `mvn spring-boot:run`:
  - `/galeria`: un solo H1, "Galería" activa con `aria-current="page"`.
  - Filtros: 12 → 3 por categoría → 12, `aria-pressed` y contador
    ("Mostrando 3 imágenes de Esculturas") actualizados sin recargar.
  - Lightbox: posición "1 de 3", anterior/siguiente con límites
    deshabilitados, flechas del teclado, navegación limitada al filtro activo,
    ambos controles deshabilitados con una sola imagen visible, cierre con
    botón y con Escape, foco devuelto a la tarjeta seleccionada.
  - Estado vacío forzado desde DevTools: mensaje visible y "Ver todas las
    imágenes" restaura las 12.
  - 375×667: 1 columna y menú móvil; 788×1024: 2 columnas; 1920×1080:
    3 columnas; sin desbordamiento horizontal en ninguna.
  - 0 errores/advertencias de consola y 0 recursos 4xx/5xx; el Home carga sin
    imágenes rotas y conserva "Inicio" como sección activa.
- No se ejecutó Lighthouse ni una revisión con lector de pantalla real.
