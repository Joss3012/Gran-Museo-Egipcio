# Matriz de cumplimiento de requerimientos no funcionales

Fase 11, 01/12/2026.

**Entorno de medición**

- Windows 11, Java 17.
- La aplicación corre como WAR (`java -jar`) en `localhost:8080/gran-museo-egipcio`.
- La base es PostgreSQL en Neon, un servidor remoto en la nube.

Los resultados son **locales**: no se extrapolan al servidor institucional.

| ID | Categoría | Requerimiento | Medición o verificación | Resultado | Estado |
| --- | --- | --- | --- | --- | --- |
| RNF-01 | Seguridad | Contraseñas con BCrypt y validadas en el servidor | Pruebas + consulta en Neon: 0 hashes que no sean BCrypt | Verificado | CUMPLE |
| RNF-02 | Seguridad | Autorización por roles en el servidor | Matriz HTTP de 13 rutas × 4 perfiles + pruebas | Invitado → login, otro rol → 403, dueño → 200 | CUMPLE |
| RNF-03 | Seguridad | CSRF en todos los formularios que modifican datos | POST sin token → 403 (HTTP y pruebas) | Verificado | CUMPLE |
| RNF-04 | Seguridad | Sesiones: fijación, expiración (30 min), revocación, HttpOnly, SameSite | Pruebas + cabecera `Set-Cookie` observada | Verificado | CUMPLE |
| RNF-05 | Seguridad | Transporte cifrado (HTTPS, cookie `Secure`) | Configurado en `application-prod.properties`; no hay entorno HTTPS | No medible en local | NO VERIFICADO |
| RNF-06 | Seguridad | Sin XSS ni inyección SQL | Inspección: ningún `th:utext` ni `innerHTML` propio; JPQL parametrizado; filtros con lista blanca; CSV con escape | Verificado | CUMPLE |
| RNF-07 | Seguridad | Sin credenciales en el repositorio ni en el WAR | Inspección de archivos, historial Git (32 commits) y contenido del WAR | Ninguna encontrada | CUMPLE |
| RNF-08 | Accesibilidad | Lighthouse ≥ 90/100 | 17 páginas (7 públicas, 10 privadas con sesión real), móvil | 100 en las 17 | CUMPLE |
| RNF-09 | Accesibilidad | Buenas prácticas WCAG 2.2 AA | Lighthouse + revisión de la estructura en las pruebas de plantilla. WAVE y la revisión manual con teclado y lector de pantalla no se hicieron en esta fase | Parcial | CUMPLE PARCIALMENTE |
| RNF-10 | Diseño responsivo | 1920×1080, 788×1024 y 375×667 | 30 páginas × 3 tamaños con Playwright (desborde horizontal, un solo H1, imágenes) | 0 desbordes en 90 combinaciones | CUMPLE |
| RNF-11 | Rendimiento | Endpoints de disponibilidad < 500 ms | 20 solicitudes cada uno: horarios p95 = 0,481 s (máx. 0,789); salas p95 = 0,431 s (máx. 0,496) | El p95 cumple; un máximo aislado supera el objetivo | CUMPLE |
| RNF-12 | Rendimiento | Modelo 3D ≤ 5 MB | `barca-solar-keops.glb` = 167 080 bytes (163 KB) | Verificado | CUMPLE |
| RNF-13 | Rendimiento | Carga del modelo 3D < 3 s | 5 mediciones desde el clic: 2,96 / 2,41 / 2,45 / 1,87 / 0,23 s | Promedio 1,99 s, máximo 2,96 s (al límite) | CUMPLE |
| RNF-14 | Rendimiento | Carga diferida de imágenes | `loading="lazy"` fuera del hero (verificado en las pruebas del Home); el modelo 3D se pide bajo demanda | Verificado | CUMPLE |
| RNF-15 | Portabilidad | Java 17, PostgreSQL y empaquetado WAR | `mvn clean verify` → `target/gran-museo-egipcio.war` (64 259 617 bytes). Tomcat embebido con scope `provided`; `SpringBootServletInitializer` presente | Verificado | CUMPLE |
| RNF-16 | Portabilidad | Funcionar fuera de `/` (context path) | El WAR se ejecutó con `/gran-museo-egipcio`: páginas, CSS, JS, modelo, login, redirecciones y API respondieron bien | Verificado | CUMPLE |
| RNF-17 | Portabilidad | Despliegue en Tomcat externo | No hay Tomcat local; la versión institucional está por confirmar | Pendiente para la Fase 12 | NO VERIFICADO |
| RNF-18 | Integridad | Sin sobreventas, reservas cruzadas, totales inconsistentes ni duplicados | 13 consultas de solo lectura en Neon, todas con 0 problemas | Verificado | CUMPLE |
| RNF-19 | Integridad / concurrencia | Bloqueos `SELECT ... FOR UPDATE` en horarios, salas, compras, reservas y el rol administrador | Pruebas con hilos en H2: sin sobreventa, una sola reserva, una sola revisión, al menos un admin. **No se repitieron en PostgreSQL** porque no hay una base de pruebas aislada | Parcial | CUMPLE PARCIALMENTE |
| RNF-20 | Mantenibilidad | Arquitectura en capas | Controladores → servicios → repositorios JPA; la lógica de negocio está en los servicios y en `ReglasReserva`; los formularios sensibles usan DTO | Verificado por inspección | CUMPLE |
| RNF-21 | Usabilidad | Regla de los tres clics | Home → Tickets/Reservas/Galería/Historia: 1 clic. Login → panel: automático. Panel → módulos: 1 clic. Histórico → comprobante: 1 clic. Admin → bitácora: 1 clic | Verificado | CUMPLE |
| RNF-22 | Multimedia | Recursos existentes y servidos | Recursos clave con código 200. En las 90 combinaciones responsive no hubo imágenes rotas; los dos avisos eran falsos positivos (`<img>` del lightbox o de la vista previa, sin `src` hasta abrirse) | Verificado | CUMPLE |

## Tiempos de página (referencia, sin objetivo definido)

Todos medidos sobre 20 solicitudes, salvo los marcados con n=10.

| Página | Promedio | p95 | Comentario |
| --- | --- | --- | --- |
| Home `/` | 1,000 s | 1,098 s | Varias consultas a Neon, que es remoto |
| Galería | 0,242 s | 0,310 s | |
| Historia | 1,235 s | 1,321 s | |
| `/cliente/compras` (n=10) | 0,875 s | — | |
| `/empleado/historial/compras` (n=10) | 1,018 s | — | |
| `/admin/bitacora` (n=10) | 1,563 s | — | 5 indicadores + página + conteo |

Cada consulta a Neon tarda unos 0,3 s por la red, así que el tiempo está dominado por la latencia. Se espera mejora con PostgreSQL en la red institucional, **pero no está medido**.

## Decisiones sustituidas por instrucciones más recientes

- El registro público crea siempre un CLIENTE. Los empleados y administradores los crea solo el administrador (Fase 09), aunque el avance inicial no lo distinguía.
- Las imágenes se eligen de un catálogo existente; no se suben archivos (Fase 08). Esto evita un módulo de carga de archivos.
