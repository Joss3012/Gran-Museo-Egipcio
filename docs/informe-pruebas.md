# Informe técnico de pruebas: Fase 11

**Proyecto:** Gran Museo Egipcio
**Fecha:** 01/12/2026
**Rama:** `feat/home`

## 1. Objetivo y alcance

Validar el sistema completo antes del despliegue institucional:

- requerimientos funcionales y no funcionales;
- integración de los tres perfiles;
- seguridad;
- concurrencia;
- auditoría;
- accesibilidad;
- diseño responsivo;
- rendimiento;
- empaquetado WAR.

No se construyeron módulos nuevos. Solo se corrigieron defectos y se completaron pruebas.

## 2. Entorno

| Elemento | Valor |
| --- | --- |
| Sistema | Windows 11 Pro |
| Java / Maven | JDK 17 / Maven 3.10.2 (copias locales en `.local-tools`) |
| Framework | Spring Boot 3.5.16 (MVC, Security, Data JPA, Validation, Thymeleaf), Bootstrap 5.3.8 |
| Base para pruebas automáticas | H2 en memoria (`create-drop`), perfil de pruebas en `src/test/resources` |
| Base para pruebas en vivo | PostgreSQL de **desarrollo** en Neon (no la institucional). Solo se hicieron operaciones de lectura y pruebas no destructivas |
| Aplicación en vivo | `target/gran-museo-egipcio.war` con `java -jar`, perfil `dev`, context path `/gran-museo-egipcio` |
| Herramientas | JUnit 5, MockMvc, Spring Security Test, curl, Lighthouse (Chrome DevTools), Playwright |

## 3. Metodología

1. Inspección del código: rutas, seguridad, consultas, plantillas, JavaScript, configuración, historial Git y contenido del WAR.
2. `mvn clean verify`, con pruebas unitarias y de integración.
3. Script HTTP contra el WAR: rutas públicas y recursos, login por rol, matriz de acceso, CSRF, cabeceras, cookie y tiempos de respuesta.
4. Consultas SQL de integridad en Neon, en una transacción de solo lectura.
5. Lighthouse en 17 páginas, con sesión real para las privadas.
6. Playwright: 30 páginas en tres resoluciones.
7. Corrección de los defectos encontrados y regresión con `mvn clean verify` completo.

## 4. Resultados

### Compilación y pruebas automáticas

| Ejecución | Pruebas | Fallidas | Omitidas | WAR |
| --- | --- | --- | --- | --- |
| Diagnóstico inicial | 105 | 0 | 0 | Generado |
| Final (tras las correcciones) | **107** | **0** | **0** | `target/gran-museo-egipcio.war`, 64 259 628 bytes (61 MB) |

No se usó `-DskipTests` en ninguna ejecución de validación.

### Casos de prueba ([matriz-casos-prueba.md](matriz-casos-prueba.md))

| Total | Aprobados | Fallidos | Bloqueados | No ejecutados | % de aprobación* |
| --- | --- | --- | --- | --- | --- |
| 99 | 88 | 0 | 4 | 7 | 100 % |

\* Calculado como aprobados / (aprobados + fallidos). Los bloqueados (HTTPS, Tomcat externo, esquema en una base vacía) y los no ejecutados (concurrencia en PostgreSQL, CRUD de modelo 3D e información, WAVE, WCAG manual, escenario integral manual, compañeros) se reportan aparte.

### Requerimientos

- **Funcionales ([matriz-cumplimiento-rf.md](matriz-cumplimiento-rf.md)):** 14 evaluados. 11 CUMPLE y 3 CUMPLE PARCIALMENTE: QR sin evidencia de lectura con un celular, HTTPS pendiente e interpretación de «aprobación de registros» por confirmar con el docente. 0 NO CUMPLE.
- **No funcionales ([matriz-cumplimiento-rnf.md](matriz-cumplimiento-rnf.md)):** 22 evaluados. 18 CUMPLE, 2 CUMPLE PARCIALMENTE (WCAG manual, concurrencia en PostgreSQL) y 2 NO VERIFICADO (HTTPS, Tomcat externo).

### Seguridad

| Aspecto | Resultado |
| --- | --- |
| Matriz de acceso (13 rutas × 4 perfiles) | 52 de 52 correctas: invitado 302 al login, otro rol 403, dueño 200 |
| CSRF | Los POST sin token devuelven 403 |
| Sesiones | Cambio de ID al iniciar sesión; expiración de 30 min; revocación al bloquear, al cambiar el rol y al cambiar la contraseña |
| Cookie | `HttpOnly`, `SameSite=Lax`, ruta con contexto |
| Cabeceras | `Cache-Control: no-store`, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff` |
| Contraseñas | 100 % BCrypt en Neon; límite de 72 bytes validado |
| XSS / SQL | Sin `th:utext` ni `innerHTML` en el código propio; JPQL parametrizado; escape de fórmulas en el CSV |
| Secretos | Ninguno en archivos versionados, historial (32 commits) ni WAR; las credenciales salen de variables de entorno |
| Mensajes de login | El mismo error para una clave incorrecta y para un correo inexistente |

### Accesibilidad

- **Lighthouse:** 100/100 en las 17 páginas auditadas. Se encontró y corrigió un problema real en Galería (D-02).
- **Pendiente:** WAVE y la revisión manual de WCAG 2.2.
- **Detalle:** [evidencias/accesibilidad/lighthouse.md](evidencias/accesibilidad/lighthouse.md).

### Diseño responsivo

- 90 combinaciones (30 páginas × 1920, 788 y 375 px).
- Resultado: 0 desbordes horizontales, un H1 por página y todas con código 200.
- Detalle: [evidencias/responsive/responsive.md](evidencias/responsive/responsive.md).

### Rendimiento (local hacia Neon)

| Medición | Resultado |
| --- | --- |
| `/api/tickets/horarios` (n=20) | p95 0,481 s, máx. 0,789 s |
| `/api/reservas/disponibilidad` (n=20) | p95 0,431 s, máx. 0,496 s |
| Carga del modelo 3D (n=5) | Promedio 1,99 s, máx. 2,96 s |
| Tamaño del modelo 3D | 163 KB (el límite es 5 MB) |
| Home / Historia / Bitácora (promedio) | 1,00 s / 1,24 s / 1,56 s |

Los tiempos están dominados por la latencia hacia Neon, unos 0,3 s por consulta. **No se extrapolan al servidor institucional.** Ver [evidencias/rendimiento/tiempos-respuesta.txt](evidencias/rendimiento/tiempos-respuesta.txt).

### PostgreSQL

Se ejecutaron 13 consultas de integridad en una transacción de solo lectura. Todas devolvieron **0 problemas**: compras sin detalles, totales, subtotales, sobreventas, reservas cruzadas, revisiones sin responsable, duplicados de correo y de código, eventos incompletos y hashes que no son BCrypt.

Datos informativos:

- 8 usuarios, 5 compras, 6 reservas y 120 eventos.
- 1 administrador habilitado.
- 84 eventos antiguos sin rol (documentados).

Ver [evidencias/funcionales/integridad-postgresql.txt](evidencias/funcionales/integridad-postgresql.txt).

### WAR y context path

El WAR se ejecutó bajo `/gran-museo-egipcio` y respondieron correctamente:

- páginas, CSS, JS, imágenes, modelo 3D y model-viewer;
- login y redirecciones por rol;
- logout y API.

No hay rutas codificadas a `/` ni a `localhost`.

## 5. Defectos y correcciones ([registro-defectos.md](registro-defectos.md))

| ID | Severidad | Estado |
| --- | --- | --- |
| D-01, rangos rápidos de la bitácora en UTC | Medio | Corregido |
| D-02, nombre accesible de la galería | Bajo | Verificado |
| D-03, falta de prueba del CRUD de servicios | Bajo | Verificado (modelo 3D e información siguen abiertos) |
| D-04, falta de prueba de revisión concurrente | Bajo | Verificado |
| D-05, concurrencia en PostgreSQL | Medio | Pendiente por entorno |
| D-06, HTTPS, Tomcat y esquema desde cero | Medio | Pendiente por entorno |

Defectos críticos abiertos: **0**. Altos abiertos: **0**.

## 6. Verificaciones manuales pendientes (instrucciones)

**WAVE**

1. Instalar la extensión WAVE en Chrome; la extensión funciona con sesiones locales y no hace falta publicar el sitio.
2. Con la aplicación corriendo, abrir cada página e iniciar sesión cuando corresponda.
3. Pulsar el icono de WAVE.
4. Anotar errores, alertas y contraste en `evidencias/accesibilidad/`.

**WCAG manual**

1. Recorrer cada página solo con Tab, Shift+Tab, Enter y Escape (lightbox, menú móvil, modales) y comprobar que el foco siempre se ve.
2. Hacer zoom al 200 %.
3. Probar con NVDA las páginas de Home, Galería y Tickets.

**Escenario integral (CP-INT-001)** con tres navegadores o ventanas privadas:

1. Un cliente nuevo se registra, compra y reserva.
2. El empleado filtra el histórico por la fecha de hoy y edita una exposición, y se comprueba el cambio en el Home.
3. El administrador aprueba la compra, rechaza la reserva con un motivo, bloquea al cliente (su panel deja de abrir) y lo desbloquea.
4. El cliente vuelve a entrar, ve los estados actualizados y cambia la contraseña.
5. El administrador filtra la bitácora por el correo del cliente.

Hay que guardar capturas de cada paso.

**QR:** escanear el QR de un comprobante con un celular y anotar el resultado.

## 7. Limitaciones

- Las pruebas de concurrencia corrieron sobre H2, no sobre PostgreSQL. El mecanismo `FOR UPDATE` está implementado en los repositorios.
- No hay HTTPS, Tomcat externo ni una base PostgreSQL vacía para instalar el esquema desde cero.
- Los tiempos se midieron desde Ecuador hacia Neon, no en la red institucional.
- Los documentos académicos originales no están en el repositorio; las matrices deben contrastarse con ellos.

## 8. Información para la Fase 12

**Disponible:** requerimientos (matrices), mapa de rutas ([inventario-rutas.md](inventario-rutas.md)), `database/esquema.sql`, evidencias de Lighthouse, responsive, rendimiento y bitácora, y la matriz de auditoría.

**Falta:**

- capturas responsivas en imagen;
- prototipos de alta fidelidad;
- diagramas C4;
- modelos lógico y físico de la base de datos;
- WAVE;
- escenario integral con capturas;
- pruebas con compañeros;
- versión de Tomcat, base y esquema institucionales;
- disponibilidad de HTTPS.

## 9. Indicadores finales

| Indicador | Valor |
| --- | --- |
| Requerimientos evaluados | 36 (14 RF + 22 RNF) |
| Cumplen / parcialmente / no cumplen / no verificados | 29 / 5 / 0 / 2 |
| Casos aprobados / fallidos / bloqueados / no ejecutados | 88 / 0 / 4 / 7 (total 99) |
| Defectos críticos / altos abiertos | 0 / 0 |
| Defectos corregidos | 4 |
| Compilación | BUILD SUCCESS, 107/107 pruebas |
| PostgreSQL | Conexión y 13 consultas de integridad sin problemas |
| WAR | Generado y ejecutado con context path |

## 10. Conclusión: **LISTO CON OBSERVACIONES**

**Por qué está listo:**

- compila y pasan todas las pruebas;
- no hay defectos críticos ni altos;
- los tres perfiles, la autorización, el bloqueo, la propiedad de los registros, la integridad y la bitácora están verificados;
- el WAR funciona fuera de la raíz.

**Por qué tiene observaciones:** quedan validaciones que dependen de la infraestructura institucional (HTTPS, Tomcat, esquema en PostgreSQL, concurrencia sobre PostgreSQL) y verificaciones manuales (WAVE, WCAG manual, escenario integral con capturas, QR con un celular). Por eso no se declara «listo para producción».
