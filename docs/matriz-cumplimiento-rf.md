# Matriz de cumplimiento de requerimientos funcionales

Fase 11, 01/12/2026. Los estados se basan en pruebas reales: las automatizadas (`mvn verify`, 107 pruebas contra H2) y las manuales o con scripts sobre la aplicación local conectada a Neon. Los identificadores de los casos de prueba (`CP-...`) remiten a [matriz-casos-prueba.md](matriz-casos-prueba.md).

> **Fuente de los requerimientos.** Los documentos académicos originales (el documento de avance y el enunciado final del docente) **no están dentro del repositorio**. La matriz usa los requerimientos establecidos en las fases 01–10. Antes de la entrega hay que contrastarla con esos documentos.

Para no confundir identificadores repetidos se usan dos prefijos:

- **A-RF**: primer avance.
- **D-RF**: requerimientos finales del docente.

Estados: CUMPLE, CUMPLE PARCIALMENTE, NO CUMPLE y NO VERIFICADO.

## Requerimientos del primer avance

### A-RF-01. Exposiciones temporales

- **Origen:** Avance 1
- **Módulo:** Home
- **Rol:** Invitado
- **Implementación:** `HomeController`, `ExposicionRepository`, `index.html`
- **Casos:** CP-EMP-002, CP-RNF-001
- **Evidencia:** pruebas `HomeViewIntegrationTest` y `unaExposicionCreadaEditadaYDesactivadaSeReflejaEnElHome`; Lighthouse 100
- **Resultado:** **CUMPLE**
- **Observaciones:** el contenido sale de PostgreSQL y los cambios se ven en la siguiente consulta sin reiniciar. El recurso 3D del proyecto está en Historia.

### A-RF-02. Exposiciones permanentes

- **Origen:** Avance 1
- **Módulo:** Home
- **Rol:** Invitado
- **Implementación:** igual que A-RF-01 (`tipo = PERMANENTE`)
- **Casos:** CP-EMP-002
- **Evidencia:** `renderizaLasTresColeccionesDesdeThymeleaf`
- **Resultado:** **CUMPLE**

### A-RF-03. Servicios del museo

- **Origen:** Avance 1
- **Módulo:** Home
- **Rol:** Invitado; los administra el empleado
- **Implementación:** `ServicioMuseo`, `GestionContenidosService`
- **Casos:** CP-EMP-003
- **Evidencia:** `unServicioCreadoEditadoYDesactivadoSeReflejaEnElHomeYQuedaAuditado`, prueba nueva de la Fase 11
- **Resultado:** **CUMPLE**
- **Observaciones:** incluye servicios de accesibilidad, como lengua de señas y recorridos accesibles.

### A-RF-04. Fecha y horario de visita

- **Origen:** Avance 1
- **Módulo:** Tickets
- **Rol:** Invitado (consulta) y cliente
- **Implementación:** `TicketController`, `HorarioVisitaService`
- **Casos:** CP-TKT-004, CP-TKT-010
- **Evidencia:** `laApiPublicaMuestraCuposYFechasDisponibles`; tiempos en `evidencias/rendimiento`
- **Resultado:** **CUMPLE**
- **Observaciones:** solo se ofrecen fechas futuras y el backend rechaza las pasadas.

### A-RF-05. Tipos de entrada

- **Origen:** Avance 1
- **Módulo:** Tickets
- **Rol:** Cliente
- **Implementación:** `CompraService` (calcula el total en el servidor)
- **Casos:** CP-TKT-001, CP-TKT-004
- **Evidencia:** `compraValidaCalculaElTotalEnElServidor...`
- **Resultado:** **CUMPLE**
- **Observaciones:** el backend ignora precios o totales manipulados.

### A-RF-06. Confirmación de compra

- **Origen:** Avance 1
- **Módulo:** Tickets
- **Rol:** Cliente
- **Implementación:** `CompraController`, `Compra` (código único y token de operación)
- **Casos:** CP-TKT-001, CP-TKT-002, CP-TKT-007
- **Evidencia:** pruebas de compra y del comprobante y QR; en Neon hay 0 códigos duplicados
- **Resultado:** **CUMPLE PARCIALMENTE**
- **Observaciones:** registro, código único, comprobante y estado PENDIENTE están verificados. **Falta evidenciar la lectura del QR con un celular.**

### A-RF-07. Disponibilidad de salas

- **Origen:** Avance 1
- **Módulo:** Reservas
- **Rol:** Invitado (consulta)
- **Implementación:** `ReservaController` (`/api/reservas/disponibilidad`)
- **Casos:** CP-RES-002, CP-RES-011
- **Evidencia:** `pendienteYAprobadaOcupanPeroRechazadaLibera`; p95 de 0,431 s
- **Resultado:** **CUMPLE**

### A-RF-08. Solicitud de reserva

- **Origen:** Avance 1
- **Módulo:** Reservas
- **Rol:** Cliente
- **Implementación:** `ReservaService`, `ReglasReserva`
- **Casos:** CP-RES-001 a CP-RES-008
- **Evidencia:** `ReservaIntegrationTest` (12 pruebas)
- **Resultado:** **CUMPLE**

### A-RF-09. Galería

- **Origen:** Avance 1
- **Módulo:** Galería
- **Rol:** Invitado
- **Implementación:** `GaleriaController`, `galeria.js`
- **Casos:** CP-EMP-004, CP-RNF-014
- **Evidencia:** pruebas de galería y Lighthouse
- **Resultado:** **CUMPLE**
- **Observaciones:** se corrigió el nombre accesible de las tarjetas (defecto D-02).

### A-RF-10. Historia y modelo 3D

- **Origen:** Avance 1
- **Módulo:** Historia
- **Rol:** Invitado
- **Implementación:** `historia.html`, `historia.js`, `model-viewer` 4.2.0, archivo `barca-solar-keops.glb`
- **Casos:** CP-RNF-003, CP-RNF-004
- **Evidencia:** `elModeloGlbExisteEsBinarioValido...`; carga medida en 1,99 s de promedio
- **Resultado:** **CUMPLE**
- **Observaciones:** rotación con mouse y tacto, zoom y botones accesibles (acercar, alejar y restablecer). El modelo se carga al pulsar «Explorar», lo que ahorra datos.

## Requerimientos finales del docente

### D-RF-01. Sesiones e identidad

- **Origen:** Requerimientos finales
- **Módulo:** Autenticación
- **Rol:** Invitado y todos
- **Implementación:** `SecurityConfig`, `RegistroUsuarioDTO` (`type="email"`, expresión regular, mínimo 8 caracteres), BCrypt
- **Casos:** CP-AUTH-001 a CP-AUTH-011, CP-SEG-005, CP-SEG-011
- **Evidencia:** `AutenticacionIntegrationTest` (16 pruebas); cookie `HttpOnly` y `SameSite=Lax` observada
- **Resultado:** **CUMPLE PARCIALMENTE**
- **Observaciones:** todo está verificado salvo **HTTPS**. En prod la cookie `Secure` está configurada, pero falta un entorno HTTPS real.

### D-RF-02. Perfil administrador

- **Origen:** Requerimientos finales
- **Módulo:** Administración
- **Rol:** Administrador
- **Implementación:** `AdminService`, `RevisionService`, `SesionesUsuario`, `BitacoraService`
- **Casos:** CP-ADM-001 a CP-ADM-008, CP-AUD-001 a CP-AUD-008
- **Evidencia:** `AdminIntegrationTest` (10 pruebas) y `BitacoraIntegrationTest` (7)
- **Resultado:** **CUMPLE PARCIALMENTE**
- **Observaciones:** CRUD de usuarios, roles, bloqueo y desbloqueo con revocación de sesiones, y bitácora con fecha y hora, acción e IP: todo verificado. **«Aprobación de registros de clientes»** se implementó como aprobación de las *solicitudes* de compra y reserva; la cuenta del cliente queda activa al registrarse. **Hay que confirmar con el docente** si la cuenta misma debe esperar aprobación.

### D-RF-03. Perfil empleado

- **Origen:** Requerimientos finales
- **Módulo:** Empleado
- **Rol:** Empleado
- **Implementación:** `GestionContenidosService`, `GestionOperacionesService`, `HistorialGeneralService`
- **Casos:** CP-EMP-001 a CP-EMP-011
- **Evidencia:** `EmpleadoIntegrationTest` (11 pruebas)
- **Resultado:** **CUMPLE**
- **Observaciones:** el CRUD de modelos 3D y de información general está implementado y auditado, pero no tiene prueba propia (CP-EMP-011).

### D-RF-04. Perfil cliente

- **Origen:** Requerimientos finales
- **Módulo:** Cliente
- **Rol:** Cliente
- **Implementación:** `ClienteController`, `CompraService`, `ReservaService`
- **Casos:** CP-CLI-001 a CP-CLI-009, CP-TKT-001, CP-RES-006
- **Evidencia:** `ClienteIntegrationTest` (10 pruebas)
- **Resultado:** **CUMPLE**

## Resumen

| Estado | Cantidad |
| --- | --- |
| CUMPLE | 11 |
| CUMPLE PARCIALMENTE | 3 (A-RF-06, D-RF-01, D-RF-02) |
| NO CUMPLE | 0 |
| NO VERIFICADO | 0 |
| **Total** | **14** |
