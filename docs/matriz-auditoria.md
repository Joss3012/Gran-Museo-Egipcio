# Matriz de cobertura de auditoría

Revisión del código al cerrar la Fase 10 (01/12/2026). Todas las acciones se
registran con `BitacoraService.registrar(...)` en el backend: responsable, rol en
el momento del evento, acción, fecha y hora del servidor, IP de la conexión y un
detalle con el registro afectado. El módulo y el resultado se deducen de la acción
(`AccionBitacora`).

**Transacción:** "misma" = el evento se guarda en la misma transacción que el
cambio (si uno falla, no queda ninguno). "propia" = el evento se guarda solo,
porque no hay cambio de datos que acompañe (seguridad).

**Prueba:** `Auto` = cubierto por una prueba automatizada; `Neon` = verificado
también en la aplicación real contra PostgreSQL (Neon).

| Módulo | Operación | Rol | Servicio / clase | Acción | Registro afectado (en el detalle) | Resultado | Transacción | Prueba |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Autenticación | Registro público | Invitado | `UsuarioService.registrarCliente` | REGISTRO_USUARIO | el nuevo usuario | EXITOSO | misma | Auto, Neon |
| Autenticación | Inicio de sesión correcto | Todos | `LoginSuccessHandler` | LOGIN_EXITOSO | usuario | EXITOSO | propia | Auto, Neon |
| Autenticación | Inicio de sesión incorrecto | Invitado | `LoginFailureHandler` | LOGIN_FALLIDO (rol ANONIMO) | cuenta intentada, si existe | FALLIDO | propia | Auto, Neon |
| Autenticación | Cuenta bloqueada | Invitado | `LoginFailureHandler` | ACCESO_CUENTA_BLOQUEADA (rol ANONIMO) | cuenta | DENEGADO | propia | Auto, Neon |
| Autenticación | Cerrar sesión | Todos | `LogoutExitosoHandler` | LOGOUT | usuario | EXITOSO | propia | Auto |
| Seguridad | Acceso sin permiso | Todos | `AccesoDenegadoHandler` | ACCESO_DENEGADO | método y ruta | DENEGADO | propia | Auto |
| Seguridad | Cambio de contraseña | Cliente | `UsuarioService.cambiarPassword` | CAMBIO_PASSWORD | usuario (sin contraseñas) | EXITOSO | misma | Auto |
| Seguridad | Contraseña actual incorrecta | Cliente | `UsuarioService.cambiarPassword` | CAMBIO_PASSWORD_FALLIDO | usuario (sin contraseñas) | FALLIDO | misma (sin cambio) | Auto |
| Compras | Comprar tickets | Cliente | `CompraService.crearCompra` | COMPRA_TICKET_REGISTRADA | código, entradas, total | EXITOSO | misma | Auto, Neon |
| Reservas | Reservar sala | Cliente | `ReservaService.crearReserva` | RESERVA_SALA_REGISTRADA | código, sala, horario | EXITOSO | misma | Auto, Neon |
| Exposiciones | Crear / editar / desactivar / activar | Empleado | `GestionContenidosService` | EXPOSICION_CREADA / _ACTUALIZADA / _DESACTIVADA / _ACTIVADA | ID y campos cambiados | EXITOSO | misma | Auto, Neon |
| Galería | Crear / editar / desactivar / activar | Empleado | `GestionContenidosService` | IMAGEN_GALERIA_* | ID y campos cambiados | EXITOSO | misma | Auto |
| Historia | Crear / editar / desactivar / activar | Empleado | `GestionContenidosService` | CONTENIDO_HISTORICO_* | ID y campos cambiados | EXITOSO | misma | Auto |
| Historia | Editar / activar / desactivar modelo 3D | Empleado | `GestionContenidosService` | MODELO_3D_* | ID | EXITOSO | misma | Implementado, sin prueba propia |
| Servicios | Crear / editar / desactivar / activar | Empleado | `GestionContenidosService` | SERVICIO_* | ID y campos cambiados | EXITOSO | misma | Auto (desde la Fase 11) |
| Información | Editar / activar / desactivar | Empleado | `GestionContenidosService` | INFORMACION_MUSEO_* | clave e ID | EXITOSO | misma | Implementado, sin prueba propia |
| Salas | Crear / editar / desactivar / activar | Empleado | `GestionOperacionesService` | SALA_* | ID, capacidad/precio anterior → nuevo | EXITOSO | misma | Auto |
| Tipos de entrada | Crear / editar / desactivar / activar | Empleado | `GestionOperacionesService` | TIPO_ENTRADA_* | ID, precio anterior → nuevo | EXITOSO | misma | Auto |
| Horarios | Crear / capacidad / activar / desactivar | Empleado | `GestionOperacionesService` | HORARIO_* | ID, capacidad anterior → nueva | EXITOSO | misma | Auto |
| Horarios | Generar por rango | Empleado | `GestionOperacionesService.generarHorarios` | HORARIOS_GENERADOS | rango, horas y cantidad creada | EXITOSO | misma | Auto |
| Usuarios | Crear usuario | Administrador | `AdminService.crearUsuario` | USUARIO_CREADO_ADMIN | ID y correo del nuevo usuario | EXITOSO | misma | Auto, Neon |
| Usuarios | Editar usuario | Administrador | `AdminService.actualizarUsuario` | USUARIO_ACTUALIZADO | ID y campos cambiados | EXITOSO | misma | Auto |
| Usuarios | Cambiar rol | Administrador | `AdminService.actualizarUsuario` | ROL_USUARIO_MODIFICADO | ID, rol anterior → nuevo | EXITOSO | misma | Auto |
| Usuarios | Bloquear / desbloquear | Administrador | `AdminService.bloquear` / `desbloquear` | USUARIO_BLOQUEADO / USUARIO_DESBLOQUEADO | ID y correo del afectado | EXITOSO | misma | Auto, Neon |
| Compras | Aprobar / rechazar compra | Administrador | `RevisionService` | COMPRA_TICKET_APROBADA / _RECHAZADA | código, estado anterior → nuevo, cliente | EXITOSO | misma | Auto, Neon; dos revisiones simultáneas = un solo evento (Fase 11) |
| Reservas | Aprobar / rechazar reserva | Administrador | `RevisionService` | RESERVA_SALA_APROBADA / _RECHAZADA | código, estado anterior → nuevo, cliente | EXITOSO | misma | Auto, Neon |
| Auditoría | Exportar bitácora | Administrador | `BitacoraService.exportar` | BITACORA_EXPORTADA | filtros y cantidad exportada | EXITOSO | misma | Auto, Neon |

## Qué no se audita (a propósito)

- Consultar la bitácora, filtrar o cambiar de página (solo se audita la exportación).
- Ver comprobantes, históricos o páginas públicas, y la descarga de archivos estáticos
  (imágenes, CSS, JS, modelos 3D): no modifican datos.
- Operaciones rechazadas por una regla de negocio o una validación: no generan un
  evento de éxito (la transacción se revierte), salvo `CAMBIO_PASSWORD_FALLIDO`,
  `LOGIN_FALLIDO`, `ACCESO_CUENTA_BLOQUEADA` y `ACCESO_DENEGADO`, que existen para
  dejar constancia de los intentos.

## Duplicados

- Compras y reservas usan un token de operación único y Post/Redirect/Get: un doble
  clic o una recarga no crean otra compra ni otro evento.
- Una solicitud ya revisada no puede revisarse otra vez (no hay un segundo evento).
- Cada inicio de sesión real genera su propio LOGIN_EXITOSO (dos inicios = dos eventos).

## Eventos anteriores a la Fase 10

No tienen rol guardado (`rol_responsable` es NULL) y se muestran como «No
registrado»; no se rellenan con el rol actual. Su módulo y resultado sí se
muestran porque se deducen con certeza del nombre de la acción.
