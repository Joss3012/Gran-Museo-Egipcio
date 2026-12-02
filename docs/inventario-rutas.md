# Inventario de rutas

Obtenido del código el 01/12/2026, a partir de las anotaciones `@GetMapping`, `@PostMapping` y `@RequestMapping` de los controladores y de `SecurityConfig`. Todas las rutas son relativas al context path (por ejemplo `/gran-museo-egipcio`).

**Reglas comprobadas**

- No hay rutas duplicadas.
- Ninguna ruta GET modifica datos. Todas las modificaciones son POST con token CSRF.
- Cualquier ruta que no esté clasificada exige sesión (`anyRequest().authenticated()`). Un invitado que pide `/no-existe` es enviado al login y no recibe ningún contenido.
- La matriz de acceso real está en [evidencias/seguridad/acceso-y-cabeceras.txt](evidencias/seguridad/acceso-y-cabeceras.txt): el invitado es redirigido al login (302), los demás roles reciben 403 y el rol dueño recibe 200.

**Leyenda de los requerimientos asociados**

- **A-RF**: primer avance.
- **D-RF**: requerimientos finales del docente.

## Públicas (invitado y cualquier rol)

| Método | Ruta | Controlador | Función | Respuesta | Req. |
| --- | --- | --- | --- | --- | --- |
| GET | `/` | HomeController | Home con exposiciones, servicios e información desde PostgreSQL | HTML | A-RF-01, A-RF-02, A-RF-03 |
| GET | `/galeria` | GaleriaController | Galería con filtros y lightbox | HTML | A-RF-09 |
| GET | `/historia` | HistoriaController | Historia y visor 3D | HTML | A-RF-10 |
| GET | `/tickets` | TicketController | Selección de fecha, horario y entradas | HTML | A-RF-04, A-RF-05 |
| POST | `/tickets/borrador` | TicketController | Guarda la selección del invitado antes del login | Redirección | A-RF-05 |
| GET | `/api/tickets/fechas` | TicketController | Fechas con horarios disponibles | JSON | A-RF-04 |
| GET | `/api/tickets/horarios` | TicketController | Horarios y cupos de una fecha | JSON | A-RF-04 |
| GET | `/reservas` | ReservaController | Catálogo y calendario de salas | HTML | A-RF-07 |
| POST | `/reservas/borrador` | ReservaController | Guarda la selección del invitado | Redirección | A-RF-08 |
| GET | `/api/reservas/disponibilidad` | ReservaController | Bloques libres y ocupados de una sala | JSON | A-RF-07 |
| GET | `/api/reservas/cotizacion` | ReservaController | Total calculado en el servidor | JSON | A-RF-08 |
| GET | `/login` | AuthController | Formulario de inicio de sesión | HTML | D-RF-01 |
| POST | `/login` | Spring Security | Autenticación (procesada por el filtro) | Redirección según el rol | D-RF-01 |
| GET | `/registro` | AuthController | Formulario de registro | HTML | D-RF-01 |
| POST | `/registro` | AuthController | Registro público (siempre con rol CLIENTE) | Redirección | D-RF-01 |
| POST | `/logout` | Spring Security | Cierre de sesión | Redirección a `/login?logout` | D-RF-01 |
| GET/POST | `/acceso-denegado` | PanelController | Página de acceso denegado (no cambia datos) | HTML | D-RF-02 |

Los recursos `/css/**`, `/js/**`, `/img/**`, `/models/**`, `/vendor/**` y `/webjars/**` también son públicos.

## Cliente (`ROLE_CLIENTE`)

| Método | Ruta | Controlador | Función | Respuesta | Req. |
| --- | --- | --- | --- | --- | --- |
| GET | `/cliente` | ClienteController | Dashboard, estadísticas y próximas visitas | HTML | D-RF-04 |
| GET | `/cliente/compras` | ClienteController | Histórico propio de compras con filtros | HTML | D-RF-04 |
| GET | `/cliente/reservas` | ClienteController | Histórico propio de reservas | HTML | D-RF-04 |
| GET | `/cliente/perfil` | ClienteController | Datos del perfil | HTML | D-RF-04 |
| GET | `/cliente/seguridad` | ClienteController | Formulario de cambio de contraseña | HTML | D-RF-04 |
| POST | `/cliente/seguridad/password` | ClienteController | Cambio de contraseña (cierra las sesiones) | Redirección | D-RF-04 |
| POST | `/cliente/compras` | CompraController | Confirma una compra (token de operación) | Redirección | A-RF-06 |
| GET | `/cliente/compras/{codigo}` | CompraController | Comprobante (solo el propietario) | HTML | A-RF-06 |
| GET | `/cliente/compras/{codigo}/qr` | CompraController | Imagen del QR (no-store) | PNG | A-RF-06 |
| POST | `/cliente/reservas` | ReservaController | Confirma una reserva | Redirección | A-RF-08 |
| GET | `/cliente/reservas/{codigo}` | ReservaController | Comprobante de la reserva (solo el propietario) | HTML | A-RF-08 |

## Empleado (`ROLE_EMPLEADO`)

| Método | Ruta | Controlador | Función | Respuesta | Req. |
| --- | --- | --- | --- | --- | --- |
| GET | `/empleado` | EmpleadoController | Dashboard | HTML | D-RF-03 |
| GET | `/empleado/historial/compras` y `/{codigo}` | EmpleadoController | Histórico general de compras por fechas, con su detalle | HTML | D-RF-03 |
| GET | `/empleado/historial/reservas` y `/{codigo}` | EmpleadoController | Histórico general de reservas, con su detalle | HTML | D-RF-03 |
| GET | `/empleado/{exposiciones,galeria,historia,servicios,informacion}` | EmpleadoContenidoController | Listados de contenidos | HTML | D-RF-03 |
| GET | `.../nueva`, `.../nuevo`, `.../{id}/editar` | EmpleadoContenidoController | Formularios | HTML | D-RF-03 |
| POST | `/empleado/{exposiciones,galeria,historia,servicios}` | EmpleadoContenidoController | Crear | Redirección | D-RF-03 |
| POST | `.../{id}/actualizar` | EmpleadoContenidoController | Editar (también información y modelos 3D) | Redirección | D-RF-03 |
| POST | `.../{id}/activar` y `.../{id}/desactivar` | EmpleadoContenidoController | Activación lógica (no hay borrado) | Redirección | D-RF-03 |
| GET/POST | `/empleado/{salas,entradas}` y `.../{id}/...` | EmpleadoOperacionController | CRUD de salas y tipos de entrada | HTML / Redirección | D-RF-03 |
| GET | `/empleado/horarios` | EmpleadoOperacionController | Horarios por fecha | HTML | D-RF-03 |
| POST | `/empleado/horarios`, `/horarios/generar`, `/horarios/{id}/capacidad`, `/horarios/{id}/{activar,desactivar}` | EmpleadoOperacionController | Crear, generar por rango, cambiar capacidad y estado | Redirección | D-RF-03 |

Por diseño, el empleado no aprueba, rechaza ni elimina compras o reservas, y no hay borrado físico de contenidos, para conservar los históricos.

## Administrador (`ROLE_ADMINISTRADOR`)

| Método | Ruta | Controlador | Función | Respuesta | Req. |
| --- | --- | --- | --- | --- | --- |
| GET | `/admin` | AdminController | Dashboard | HTML | D-RF-02 |
| GET | `/admin/roles` | AdminController | Descripción de roles | HTML | D-RF-02 |
| GET | `/admin/usuarios`, `/nuevo`, `/{id}`, `/{id}/editar` | AdminUsuarioController | Listado, alta, detalle y edición | HTML | D-RF-02 |
| POST | `/admin/usuarios` | AdminUsuarioController | Crear un cliente o empleado | Redirección | D-RF-02 |
| POST | `/admin/usuarios/{id}/actualizar` | AdminUsuarioController | Editar y cambiar el rol (revoca sesiones) | Redirección | D-RF-02 |
| POST | `/admin/usuarios/{id}/bloquear` y `/desbloquear` | AdminUsuarioController | Bloqueo lógico (revoca sesiones) | Redirección | D-RF-02 |
| GET | `/admin/compras` y `/{codigo}` | AdminController | Solicitudes de compra | HTML | D-RF-02 |
| POST | `/admin/compras/{codigo}/aprobar` y `/rechazar` | AdminController | Revisión, definitiva y con bloqueo | Redirección | D-RF-02 |
| GET | `/admin/reservas` y `/{codigo}` | AdminController | Solicitudes de reserva | HTML | D-RF-02 |
| POST | `/admin/reservas/{codigo}/aprobar` y `/rechazar` | AdminController | Revisión | Redirección | D-RF-02 |
| GET | `/admin/bitacora` y `/{id}` | AdminBitacoraController | Bitácora con filtros y detalle de cada evento | HTML | D-RF-02 |
| POST | `/admin/bitacora/exportar` | AdminBitacoraController | Exportación CSV (máximo 5000 eventos) | CSV | D-RF-02 |

## Rutas obsoletas o provisionales

No se encontraron. La ruta provisional `/cliente` de `PanelController` se eliminó en la Fase 07, y el menú del administrador ya no tiene entradas «próximamente».
