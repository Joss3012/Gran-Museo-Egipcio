# Registro de defectos

Fase 11, 01/12/2026. Solo incluye problemas encontrados en la inspección o en las pruebas. Ninguno es crítico ni alto.

## D-01. Bitácora: los rangos rápidos ponían la fecha de mañana

- **Módulo:** Bitácora (Fase 10)
- **Severidad:** Medio
- **Pasos para reproducirlo:** entrar a `/admin/bitacora` después de las 19:00 (hora de Ecuador) y pulsar «Hoy».
- **Resultado esperado:** fecha inicial y final = hoy.
- **Resultado obtenido:** ponía la fecha de mañana, porque `toISOString()` devuelve la fecha en UTC.
- **Archivo afectado:** `static/js/bitacora.js`
- **Corrección:** la fecha se arma con los componentes locales (`getFullYear`, `getMonth`, `getDate`).
- **Verificación:** inspección del código. Las pruebas automáticas no ejecutan JavaScript.
- **Estado:** CORREGIDO (commit `82655ae`). Falta verificarlo en el navegador después de las 19:00.

## D-02. Galería: el nombre accesible de las tarjetas no contenía el texto visible (WCAG 2.5.3)

- **Módulo:** Galería
- **Severidad:** Bajo
- **Pasos para reproducirlo:** Lighthouse sobre `/galeria`.
- **Resultado esperado:** el `aria-label` contiene la categoría y el título visibles.
- **Resultado obtenido:** el `aria-label` era «Ampliar <título>» y no incluía la categoría visible. Lighthouse marcó `label-content-name-mismatch` en 12 tarjetas, aunque la puntuación siguió en 100.
- **Archivo afectado:** `templates/galeria.html`
- **Corrección:** `aria-label` = «<categoría> <título>, ampliar imagen».
- **Verificación:** pruebas de galería (8) y nueva auditoría con Lighthouse.
- **Estado:** VERIFICADO

## D-03. Falta de cobertura: auditoría del CRUD de servicios

- **Módulo:** Empleado / Bitácora
- **Severidad:** Bajo
- **Pasos para reproducirlo:** revisar la matriz de auditoría de la Fase 10.
- **Resultado esperado:** cada CRUD obligatorio tiene una prueba.
- **Resultado obtenido:** servicios, modelos 3D e información estaban implementados, pero no tenían prueba propia.
- **Archivo afectado:** `EmpleadoIntegrationTest.java`
- **Corrección:** se añadió una prueba de servicios que cubre crear, editar, desactivar, el reflejo en el Home y los eventos `SERVICIO_*`.
- **Verificación:** `mvn verify`.
- **Estado:** VERIFICADO para servicios. Modelos 3D e información quedan **ABIERTOS** como pendiente de cobertura (CP-EMP-011).

## D-04. Falta de cobertura: dos revisiones simultáneas de la misma compra

- **Módulo:** Administrador
- **Severidad:** Bajo
- **Pasos para reproducirlo:** revisar los casos de concurrencia que exige la Fase 11.
- **Resultado esperado:** existe una prueba con hilos.
- **Resultado obtenido:** el bloqueo pesimista existía, pero nada lo probaba.
- **Archivo afectado:** `AdminIntegrationTest.java`
- **Corrección:** se añadió una prueba: un admin aprueba y otro rechaza en paralelo. Se aplica una sola decisión y se registra un solo evento.
- **Verificación:** `mvn verify`.
- **Estado:** VERIFICADO

## D-05. Concurrencia no validada sobre PostgreSQL

- **Módulo:** Tickets / Reservas
- **Severidad:** Medio
- **Pasos para reproducirlo:** —
- **Resultado esperado:** pruebas de concurrencia contra PostgreSQL real.
- **Resultado obtenido:** solo se ejecutaron en H2. No hay una base PostgreSQL de pruebas aislada y no se hacen pruebas destructivas en Neon.
- **Archivo afectado:** —
- **Corrección:** ninguna. El mecanismo (`SELECT ... FOR UPDATE`) es estándar y PostgreSQL lo soporta.
- **Verificación:** —
- **Estado:** PENDIENTE POR ENTORNO

## D-06. HTTPS, Tomcat externo e instalación del esquema desde cero

- **Módulo:** Despliegue
- **Severidad:** Medio
- **Pasos para reproducirlo:** —
- **Resultado esperado:** verificar HTTPS y la cookie `Secure`, el WAR en Tomcat y `esquema.sql` en una base vacía.
- **Resultado obtenido:** no hay entorno HTTPS, Tomcat local ni base vacía disponibles.
- **Archivo afectado:** —
- **Corrección:** ninguna.
- **Verificación:** —
- **Estado:** PENDIENTE POR ENTORNO (Fase 12)

## Observaciones que no son defectos

- **`/no-existe` como invitado** devuelve un 302 al login en lugar de un 404. Es la política de «denegar por defecto» (`anyRequest().authenticated()`) y no expone información, así que se acepta.
- **La bitácora tarda en promedio 1,56 s** en local. Se debe a la latencia de unos 0,3 s por consulta hacia Neon, que es remoto; no hay consultas N+1 (`LEFT JOIN FETCH`). No se optimiza sin medirla antes en la red institucional.
- **84 eventos anteriores a la Fase 10** no tienen rol guardado. Se muestran como «No registrado» y no se inventa el dato.
