# Matriz de casos de prueba

Fase 11, 01/12/2026.

## Tipos de evidencia

- **Auto:** prueba JUnit 5 + MockMvc + Spring Security Test, ejecutada con `mvn clean verify` contra H2 en memoria (perfil de pruebas, `create-drop`). Se indica el nombre del método.
- **Neon:** prueba con script HTTP, navegador (Lighthouse o Playwright) o SQL de solo lectura. Se ejecutó sobre la aplicación local (WAR en `/gran-museo-egipcio`) conectada a PostgreSQL de desarrollo en Neon. Los resultados están en [evidencias/](evidencias/).

## Precondiciones y datos de prueba

Cada clase de prueba crea sus propios datos y los borra al terminar. Están identificados con dominio `@ejemplo.com` y nombres genéricos: dos clientes (`ana@`, `beto@`), un empleado, dos administradores (`admin@`, `admin2@`), cuentas bloqueadas, tipos de entrada activos e inactivos, horarios futuros y agotados, salas activas e inactivas, y compras y reservas en estado PENDIENTE, APROBADA y RECHAZADA.

Las pruebas con Neon usaron las tres cuentas de prueba del perfil `dev`. Sus credenciales están en `.env`, que no se versiona, y ningún dato de prueba se carga en el perfil `prod`.

Estados: APROBADO, FALLIDO, BLOQUEADO y NO EJECUTADO.

## Autenticación

| ID | Req. | Procedimiento y datos | Resultado esperado | Obtenido | Evidencia | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| CP-AUTH-001 | D-RF-01 | Registro válido | Rol CLIENTE, hash BCrypt, fecha de registro, evento REGISTRO_USUARIO | Igual | Auto `registroValidoCreaClienteConHashBcryptYLoRegistraEnBitacora` | APROBADO |
| CP-AUTH-002 | D-RF-01 | Registro enviando `rol=ADMINISTRADOR` / `rolId` extra | Se ignora; queda CLIENTE | Igual | Auto `parametrosExtraNoPermitenEscalarPrivilegios` | APROBADO |
| CP-AUTH-003 | D-RF-01 | Correo duplicado con mayúsculas o espacios | Rechazo; correo normalizado | Igual | Auto `rechazaCorreoDuplicadoAunqueCambienMayusculasYEspacios` | APROBADO |
| CP-AUTH-004 | D-RF-01 | Correo inválido, clave < 8 caracteres, confirmación distinta, nombres vacíos | Errores de validación; no se crea usuario | Igual | Auto `rechazaCorreoInvalidoPasswordCortaYConfirmacionDistinta` | APROBADO |
| CP-AUTH-005 | D-RF-01 | Contraseña > 72 bytes | Rechazo (límite de BCrypt) | Igual | Auto `rechazaPasswordQueSuperaElLimiteDeBcrypt` | APROBADO |
| CP-AUTH-006 | D-RF-01 | Registro sin token CSRF | 403 | 403 | Auto `registroSinTokenCsrfEsRechazado` | APROBADO |
| CP-AUTH-007 | D-RF-01 | Login de cliente, empleado y administrador | Redirige a `/cliente`, `/empleado` y `/admin` | Igual (con context path) | Neon `acceso-y-cabeceras.txt`; Auto `loginRedirigeSegunElRolYRenuevaLaSesion` | APROBADO |
| CP-AUTH-008 | D-RF-01 | Clave incorrecta y correo inexistente | El mismo `/login?error` en ambos casos (no revela qué cuentas existen); evento LOGIN_FALLIDO | Igual | Neon + Auto `loginFallidoMuestraErrorGenericoYQuedaEnBitacora` | APROBADO |
| CP-AUTH-009 | D-RF-02 | Login con cuenta bloqueada | Denegado; evento ACCESO_CUENTA_BLOQUEADA | Igual | Auto `usuarioBloqueadoNoPuedeAutenticarse` | APROBADO |
| CP-AUTH-010 | D-RF-01 | Logout por POST y acceso posterior | Sesión invalidada, se pide login; evento LOGOUT | Igual | Auto `logoutInvalidaLaSesionYQuedaEnBitacora` | APROBADO |
| CP-AUTH-011 | D-RF-01 | ID de sesión antes y después del login | ID distinto (protección contra fijación) | Igual | Auto `loginRedirigeSegunElRolYRenuevaLaSesion` | APROBADO |

## Seguridad

| ID | Req. | Procedimiento y datos | Resultado esperado | Obtenido | Evidencia | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| CP-SEG-001 | D-RF-02 | 13 rutas privadas × 4 perfiles por HTTP directo | Invitado 302 al login; otro rol 403; dueño 200 | Igual en los 52 casos | Neon `acceso-y-cabeceras.txt`; Auto `cadaRolAccedeSoloASuPanel` | APROBADO |
| CP-SEG-002 | RNF-02 | Ruta no clasificada `/no-existe` (invitado) | Pide sesión, no expone contenido | 302 al login | Neon; Auto `rutasNoClasificadasNoQuedanExpuestas` | APROBADO |
| CP-SEG-003 | RNF-03 | POST `/cliente/compras` sin CSRF (cliente autenticado) | 403 | 403 | Neon | APROBADO |
| CP-SEG-004 | RNF-04 | Cabeceras de una página privada | `no-store`, `X-Frame-Options: DENY`, `nosniff` | Igual | Neon | APROBADO |
| CP-SEG-005 | RNF-04 | Cookie de sesión | HttpOnly, SameSite=Lax, path con contexto | Igual | Neon | APROBADO |
| CP-SEG-006 | RNF-06 | Inspección XSS: `th:utext`, `innerHTML` y escape del CSV | Sin usos inseguros; fórmulas del CSV neutralizadas | Sin usos en el código propio (solo dentro de la librería model-viewer) | Inspección; Auto `laExportacionRespetaLosFiltrosEscapaElCsvYQuedaAuditada` | APROBADO |
| CP-SEG-007 | RNF-06 | Inyección SQL: repositorios y filtro IP con `<script>` | Consultas parametrizadas; entrada inválida rechazada | Igual | Inspección; Auto `losFiltrosSeCombinanYSeAplicanEnLaBase` | APROBADO |
| CP-SEG-008 | RNF-07 | Secretos en el repositorio, el historial Git y el WAR | Ninguno | Ninguno | Inspección | APROBADO |
| CP-SEG-009 | RNF-01 | Hashes almacenados en Neon | 100 % BCrypt | 0 que no sean BCrypt | Neon `integridad-postgresql.txt` | APROBADO |
| CP-SEG-010 | D-RF-01 | Límite de intentos de registro por IP | Bloquea al superar el máximo y libera tras la ventana | Igual | Auto `LimiteIntentosRegistroTest` (6 pruebas) | APROBADO |
| CP-SEG-011 | RNF-05 | HTTPS y cookie `Secure` | Transporte cifrado | No hay entorno HTTPS | — | BLOQUEADO |

## Tickets

| ID | Req. | Procedimiento y datos | Resultado esperado | Obtenido | Evidencia | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| CP-TKT-001 | A-RF-05/06 | Compra válida con varias categorías | Total calculado en el servidor, estado PENDIENTE, propietario = el usuario autenticado, evento en bitácora | Igual | Auto `compraValidaCalculaElTotalEnElServidorYQuedaPendienteConBitacora` | APROBADO |
| CP-TKT-002 | A-RF-06 | Doble envío con el mismo token | La misma compra, sin duplicado | Igual | Auto `reenviarElMismoTokenDevuelveLaMismaCompraSinDuplicar` | APROBADO |
| CP-TKT-003 | A-RF-06 | Token no emitido por el servidor | Rechazo | Igual | Auto `rechazaTokensQueElServidorNoEmitio` | APROBADO |
| CP-TKT-004 | A-RF-04/05 | Cupos insuficientes, máximo de entradas, tipo inactivo, cantidad 0 o negativa | Rechazo sin crear la compra | Igual | Auto `rechazaCuposInsuficientesMaximoDeEntradasYTiposInactivos` | APROBADO |
| CP-TKT-005 | D-RF-02 | Compra de una cuenta bloqueada que conserva la sesión | Denegada | Igual | Auto `cuentaBloqueadaNoPuedeComprarAunqueConserveLaSesion` | APROBADO |
| CP-TKT-006 | A-RF-06 | Compra de empleado o admin, o sin CSRF | 403 | Igual | Auto `soloLosClientesPuedenCrearComprasYSeExigeCsrf` | APROBADO |
| CP-TKT-007 | A-RF-06 | Cliente A pide el comprobante y el QR del cliente B | 404, sin revelar nada | Igual | Auto `elComprobanteYElQrSoloLosVeSuPropietario` | APROBADO |
| CP-TKT-008 | RNF-19 | Dos compras simultáneas por los últimos cupos (hilos, H2) | Sin sobreventa | Igual | Auto `dosComprasSimultaneasNoSobrevendenLosUltimosCupos` | APROBADO |
| CP-TKT-009 | RNF-19 | Lo mismo, contra PostgreSQL | Sin sobreventa | — | Requiere una base PostgreSQL de pruebas aislada | NO EJECUTADO |
| CP-TKT-010 | RNF-11 | `/api/tickets/horarios`, 20 solicitudes | p95 < 500 ms | p95 0,481 s | Neon `tiempos-respuesta.txt` | APROBADO |
| CP-TKT-011 | — | Cambiar el precio de un tipo de entrada con compras previas | Las compras conservan su precio | Igual | Auto `cambiarUnPrecioNoAlteraLasComprasAnteriores` | APROBADO |
| CP-TKT-012 | D-RF-02 | Aprobar y rechazar compras | Aprobar no descuenta otra vez; rechazar libera cupos; decisión definitiva | Igual | Auto `aprobarNoVuelveAOcuparCuposYRechazarLosLibera` | APROBADO |
| CP-TKT-013 | D-RF-02 | Aprobar una compra cuya visita ya pasó | Rechazo | Igual | Auto `noSeApruebaUnaCompraCuyaVisitaYaPaso` | APROBADO |

## Reservas

| ID | Req. | Procedimiento y datos | Resultado esperado | Obtenido | Evidencia | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| CP-RES-001 | A-RF-08 | Existe 10:00–12:00; se intentan 09–11, 11–13, 10–12, 09–10 y 12–13 | Rechaza las tres primeras; acepta las contiguas | Igual | Auto `reglaDeSuperposicionConIntervalosSemiabiertos`, `elBackendRechazaLosCrucesYAceptaLosIntervalosContiguos` | APROBADO |
| CP-RES-002 | A-RF-07 | Estados de reserva, otra sala y otra fecha | Pendiente y aprobada ocupan; rechazada libera; otra sala u otra fecha no se bloquean | Igual | Auto `pendienteYAprobadaOcupanPeroRechazadaLibera` | APROBADO |
| CP-RES-003 | A-RF-08 | Duración, capacidad, horario de la sala, fecha pasada, minutos | Rechazo | Igual | Auto `validaDuracionCapacidadHorarioFechaYMinutos` | APROBADO |
| CP-RES-004 | A-RF-08 | Total y cambio de precio de la sala | Total del servidor; aviso si cambió el precio | Igual | Auto `elTotalSeCalculaEnElServidorYDetectaCambiosDePrecio` | APROBADO |
| CP-RES-005 | A-RF-08 | Envío de precio, estado o propietario manipulados | Se ignoran; PENDIENTE con bitácora | Igual | Auto `reservaPorLaWebQuedaPendienteConBitacoraEIgnoraDatosManipulados` | APROBADO |
| CP-RES-006 | A-RF-08 | Reenvío del mismo token / token no emitido | Sin duplicado / rechazo | Igual | Auto `reenviarElMismoTokenNoDuplicaYUnTokenNoEmitidoSeRechaza` | APROBADO |
| CP-RES-007 | A-RF-08 | Rol no cliente, sin CSRF, comprobante ajeno | 403 / 403 / 404 | Igual | Auto `soloLosClientesReservanSeExigeCsrfYElComprobanteEsPrivado` | APROBADO |
| CP-RES-008 | D-RF-02 | Reserva de una cuenta bloqueada | Denegada | Igual | Auto `cuentaBloqueadaNoPuedeReservar` | APROBADO |
| CP-RES-009 | RNF-19 | Dos reservas simultáneas del mismo horario (hilos, H2) | Solo se guarda una | Igual | Auto `dosSolicitudesSimultaneasDelMismoHorarioSoloGuardanUna` | APROBADO |
| CP-RES-010 | RNF-19 | Lo mismo, contra PostgreSQL | Solo una | — | Requiere una base PostgreSQL de pruebas aislada | NO EJECUTADO |
| CP-RES-011 | RNF-11 | `/api/reservas/disponibilidad`, 20 solicitudes | p95 < 500 ms | p95 0,431 s | Neon `tiempos-respuesta.txt` | APROBADO |
| CP-RES-012 | A-RF-08 | Persistencia tras reiniciar la aplicación | Las reservas siguen en PostgreSQL | Las 6 reservas de días anteriores siguen en Neon tras varios reinicios | Neon `integridad-postgresql.txt` | APROBADO |

## Cliente

| ID | Req. | Procedimiento y datos | Resultado esperado | Obtenido | Evidencia | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| CP-CLI-001 | D-RF-04 | Dashboard con datos de dos clientes | Solo cuenta los registros propios | Igual | Auto `elDashboardSoloCuentaLosRegistrosDelCliente` | APROBADO |
| CP-CLI-002 | D-RF-04 | Histórico con filtros de estado y fecha, y paginación | Solo compras propias | Igual | Auto `elHistorialMuestraSoloComprasPropiasYFiltraPorEstado` | APROBADO |
| CP-CLI-003 | D-RF-04 | Fechas invertidas | Mensaje de error, sin consultar | Igual | Auto `lasFechasInvertidasMuestranUnErrorSinConsultar` | APROBADO |
| CP-CLI-004 | D-RF-04 | Cliente A abre el comprobante de B | 404 | Igual | Auto `unClienteNoPuedeVerElComprobanteDeOtro` | APROBADO |
| CP-CLI-005 | D-RF-04 | Cambio de contraseña válido | Nuevo hash; la clave anterior deja de servir; evento CAMBIO_PASSWORD | Igual | Auto `cambioDeContrasenaCorrecto` | APROBADO |
| CP-CLI-006 | D-RF-04 | Contraseña actual incorrecta | No cambia nada; evento CAMBIO_PASSWORD_FALLIDO | Igual | Auto `contrasenaActualIncorrectaNoCambiaNada` | APROBADO |
| CP-CLI-007 | D-RF-04 | Nueva clave corta, igual a la anterior, confirmación distinta o vacía | Errores | Igual | Auto `validacionesDeLaNuevaContrasena` | APROBADO |
| CP-CLI-008 | D-RF-04 | Otra sesión abierta al cambiar la clave | Todas las sesiones se cierran | Igual | Auto `cambiarLaContrasenaCierraTambienLasOtrasSesiones` | APROBADO |
| CP-CLI-009 | D-RF-04 | Cambio de clave sin CSRF | 403 | Igual | Auto `sinTokenCsrfSeRechaza` | APROBADO |

## Empleado

| ID | Req. | Procedimiento y datos | Resultado esperado | Obtenido | Evidencia | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| CP-EMP-001 | D-RF-03 | Acceso al panel de un cliente o invitado, y POST sin CSRF | 403 / login / 403 | Igual | Auto `soloElEmpleadoEntraAlPanel` | APROBADO |
| CP-EMP-002 | D-RF-03 | Crear, editar y desactivar una exposición, y ver el Home | El cambio aparece y desaparece sin reiniciar; no se borra; 3 eventos con IP | Igual | Auto `unaExposicionCreadaEditadaYDesactivadaSeReflejaEnElHome` | APROBADO |
| CP-EMP-003 | D-RF-03 | Lo mismo con un servicio *(prueba nueva)* | Igual, con eventos SERVICIO_* | Igual | Auto `unServicioCreadoEditadoYDesactivadoSeReflejaEnElHomeYQuedaAuditado` | APROBADO |
| CP-EMP-004 | D-RF-03 | Desactivar una imagen de la galería | Desaparece de `/galeria` | Igual | Auto `unaImagenDesactivadaDesapareceDeLaGaleria` | APROBADO |
| CP-EMP-005 | D-RF-03 | Desactivar la única entrada de una sección de Historia | Rechazo | Igual | Auto `unaSeccionObligatoriaDeHistoriaNoQuedaVacia` | APROBADO |
| CP-EMP-006 | D-RF-03 | Ruta de imagen fuera del catálogo (`../`, URL externa) | Rechazo | Igual | Auto `unaRutaDeImagenNoPermitidaSeRechaza` | APROBADO |
| CP-EMP-007 | D-RF-03 | Bajar la capacidad de un horario por debajo de lo ocupado, o desactivarlo con compras | Rechazo | Igual | Auto `laCapacidadDeUnHorarioNoBajaDeLoOcupadoYNoSeDesactivaConCompras` | APROBADO |
| CP-EMP-008 | D-RF-03 | Generar horarios por rango | Sin duplicados, con límite | Igual | Auto `generarHorariosNoDuplicaNiPasaDelLimite` | APROBADO |
| CP-EMP-009 | D-RF-03 | Modificar una sala que tiene reservas futuras | Rechazo | Igual | Auto `unaSalaNoSePuedeModificarSiAfectaAReservasFuturas` | APROBADO |
| CP-EMP-010 | D-RF-03 | Histórico general de varios clientes con fechas, estado y búsqueda | Todos los clientes, día final incluido, indicadores sin duplicar importes | Igual | Auto `elHistoricoGeneralMuestraTodosLosClientesYCalculaLosIndicadores` | APROBADO |
| CP-EMP-011 | D-RF-03 | CRUD de modelo 3D e información general con auditoría | Eventos MODELO_3D_* e INFORMACION_MUSEO_* | — | Implementado; sin prueba propia | NO EJECUTADO |

## Administrador

| ID | Req. | Procedimiento y datos | Resultado esperado | Obtenido | Evidencia | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| CP-ADM-001 | D-RF-02 | Empleado o cliente intenta aprobar o rechazar | 403 | Igual | Auto `soloElAdministradorEntraYLosDemasNoPuedenDecidir` | APROBADO |
| CP-ADM-002 | D-RF-02 | Crear un cliente o empleado (con validaciones) | Creado con BCrypt; evento USUARIO_CREADO_ADMIN | Igual | Auto `crearUsuariosConValidacionesYAuditoria` | APROBADO |
| CP-ADM-003 | D-RF-02 | Cambiar CLIENTE a EMPLEADO con la sesión abierta | Sesiones revocadas; el permiso anterior no se conserva; evento ROL_USUARIO_MODIFICADO | Igual | Auto `cambiarElRolCierraLasSesionesYQuedaAuditado` | APROBADO |
| CP-ADM-004 | D-RF-02 | El admin intenta bloquearse o cambiar su propio rol | Rechazo | Igual | Auto `elAdministradorNoPuedeBloquearseNiCambiarSuPropioRol` | APROBADO |
| CP-ADM-005 | D-RF-02 | Bloquear con sesión abierta y luego desbloquear | Panel denegado y login denegado; tras desbloquear entra con sus datos intactos | Igual | Auto `bloquearCierraLaSesionImpideEntrarYDesbloquearLoPermite` | APROBADO |
| CP-ADM-006 | D-RF-02 | Dos administradores se bloquean mutuamente a la vez (hilos) | Solo uno lo logra; queda ≥ 1 admin | Igual | Auto `dosAdministradoresQueSeBloqueanALaVezNoDejanElSistemaSinAdministradores` | APROBADO |
| CP-ADM-007 | D-RF-02 | Dos admins aprueban y rechazan la misma compra a la vez *(prueba nueva)* | Una sola decisión y un solo evento | Igual | Auto `dosRevisionesSimultaneasDeLaMismaCompraSoloAplicanUnaDecision` | APROBADO |
| CP-ADM-008 | D-RF-02 | Aprobar y rechazar reservas | El rechazo libera el intervalo | Igual | Auto `aprobarYRechazarReservasLiberandoElIntervalo` | APROBADO |

## Bitácora

| ID | Req. | Procedimiento y datos | Resultado esperado | Obtenido | Evidencia | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| CP-AUD-001 | D-RF-02 | Acceso a la bitácora por rol y exportación sin CSRF | Solo el admin; exportar sin CSRF da 403 | Igual | Auto `soloElAdministradorConsultaYExportaLaBitacora` | APROBADO |
| CP-AUD-002 | D-RF-02 | Filtros combinados y valores inválidos | Se aplican en la base; error si la entrada es inválida | Igual | Auto `losFiltrosSeCombinanYSeAplicanEnLaBase` | APROBADO |
| CP-AUD-003 | D-RF-02 | Cambiar el rol de un usuario con eventos anteriores | El rol histórico no cambia | Igual | Auto `elRolHistoricoNoCambiaAunqueCambieElRolDelUsuario` | APROBADO |
| CP-AUD-004 | D-RF-02 | Login fallido | ANONIMO, FALLIDO, con IP y sin la contraseña | Igual | Auto `unLoginFallidoQuedaComoAnonimoYFallido` | APROBADO |
| CP-AUD-005 | D-RF-02 | Exportación CSV | Respeta filtros, escapa, no-store; evento BITACORA_EXPORTADA | Igual | Auto `laExportacionRespetaLosFiltrosEscapaElCsvYQuedaAuditada` | APROBADO |
| CP-AUD-006 | D-RF-02 | Exportar sin resultados | Mensaje, sin evento | Igual | Auto `exportarSinResultadosMuestraUnMensaje` | APROBADO |
| CP-AUD-007 | D-RF-02 | Detalle de un evento e ID inexistente | 200 / 404 | Igual | Auto `elDetalleDeUnEventoSeMuestraYUnIdInexistenteDa404` | APROBADO |
| CP-AUD-008 | D-RF-02 | Eventos incompletos en Neon | 0 eventos sin acción, fecha o IP | 0 (84 eventos antiguos sin rol, documentados) | Neon `integridad-postgresql.txt` | APROBADO |

## No funcionales

| ID | Req. | Procedimiento y datos | Resultado esperado | Obtenido | Evidencia | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| CP-RNF-001 | RNF-08 | Lighthouse (móvil) en 17 páginas: 7 públicas y 10 privadas con sesión real | ≥ 90 | 100 en todas | `evidencias/accesibilidad/lighthouse.md` | APROBADO |
| CP-RNF-002 | RNF-10 | 30 páginas × 1920, 788 y 375 px | Sin desborde horizontal, un H1 | 0 problemas en 90 combinaciones | `evidencias/responsive/responsive.md` | APROBADO |
| CP-RNF-003 | RNF-12 | Tamaño del GLB | ≤ 5 MB | 163 KB | Auto `elModeloGlbExisteEsBinarioValidoYNoSuperaCincoMegabytes` | APROBADO |
| CP-RNF-004 | RNF-13 | Carga del modelo, 5 mediciones | < 3 s | Promedio 1,99 s, máximo 2,96 s | `tiempos-respuesta.txt` | APROBADO |
| CP-RNF-005 | RNF-15 | `mvn clean verify` | BUILD SUCCESS, WAR generado | 107 pruebas OK, WAR de 61 MB | `evidencias/compilacion/` | APROBADO |
| CP-RNF-006 | RNF-16 | WAR ejecutado con context path `/gran-museo-egipcio` | Recursos, login, redirecciones y API correctos | Igual | Neon `acceso-y-cabeceras.txt` | APROBADO |
| CP-RNF-007 | RNF-18 | 13 consultas de integridad (solo lectura) | 0 problemas | 0 | Neon `integridad-postgresql.txt` | APROBADO |
| CP-RNF-008 | RNF-17 | Despliegue del WAR en un Tomcat externo | Funciona | — | No hay Tomcat local | BLOQUEADO |
| CP-RNF-009 | RNF-05 | Verificación HTTPS | Cifrado | — | Sin HTTPS | BLOQUEADO |
| CP-RNF-010 | — | Instalar `esquema.sql` desde cero en un PostgreSQL vacío y arrancar | Arranca con `ddl-auto=validate` | — | No hay base de pruebas independiente; no se reinstala Neon | BLOQUEADO |
| CP-RNF-011 | RNF-09 | Revisión con WAVE | Sin errores | — | Manual (instrucciones en el informe) | NO EJECUTADO |
| CP-RNF-012 | RNF-09 | Revisión manual WCAG: teclado, zoom al 200 %, lector de pantalla | Operable | — | Manual (instrucciones en el informe) | NO EJECUTADO |
| CP-RNF-013 | RNF-20 | Inspección de la arquitectura en capas | Sin SQL en vistas ni lógica en controladores | Correcta | Inspección | APROBADO |
| CP-RNF-014 | RNF-09 | Galería: el nombre accesible de las tarjetas contiene el texto visible | Coinciden | Al inicio **no** coincidía (D-02); tras corregir, sí | Lighthouse antes y después | APROBADO |

## Integración

| ID | Req. | Procedimiento y datos | Resultado esperado | Obtenido | Evidencia | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| CP-INT-001 | Todos | Escenario integral manual con tres sesiones: cliente compra y reserva, empleado consulta y edita, admin aprueba, bloquea y desbloquea, cliente vuelve y cambia la clave | Todo coherente y auditado | — | Cada paso está cubierto por pruebas automáticas; falta la ejecución manual con capturas (guía en el informe) | NO EJECUTADO |
| CP-INT-002 | — | Pruebas con cinco proyectos de compañeros | Registro e interacciones reales | — | Fase 12 (`pruebas-companeros.md`) | NO EJECUTADO |

## Resumen

| Estado | Cantidad |
| --- | --- |
| APROBADO | 88 |
| FALLIDO | 0 |
| BLOQUEADO | 4 (CP-SEG-011, CP-RNF-008, CP-RNF-009, CP-RNF-010) |
| NO EJECUTADO | 7 (CP-TKT-009, CP-RES-010, CP-EMP-011, CP-RNF-011, CP-RNF-012, CP-INT-001, CP-INT-002) |
| **Total** | **99** |

Porcentaje de aprobación (aprobados / (aprobados + fallidos)) = 88 / 88 = **100 %**. Los bloqueados y no ejecutados se reportan aparte; representan el 11 % de los casos.
