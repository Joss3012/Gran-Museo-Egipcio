# Lighthouse: resultados reales

- **Fecha:** 01/12/2026.
- **Herramienta:** Lighthouse de Chrome DevTools (MCP chrome-devtools), modo *navigation*, dispositivo **móvil**.
- **Aplicación:** WAR local en `http://localhost:8080/gran-museo-egipcio`, conectado a Neon.
- **Páginas privadas:** se evaluaron con una sesión autenticada real de cada rol, en un contexto de navegador aislado por rol. Se comprobó el título de cada página para asegurar que no era una redirección al login.

| Página | Sesión | Accesibilidad | Buenas prácticas | SEO | Auditorías fallidas |
| --- | --- | --- | --- | --- | --- |
| `/` | invitado | 100 | 100 | 100 | 0 |
| `/galeria` | invitado | 100 | 100 | 100 | 1 (`label-content-name-mismatch`, 12 tarjetas) → defecto D-02, corregido |
| `/historia` | invitado | 100 | 100 | 100 | 0 |
| `/tickets` | invitado | 100 | 100 | 100 | 0 |
| `/reservas` | invitado | 100 | 100 | 100 | 0 |
| `/registro` | invitado | 100 | 100 | 100 | 0 |
| `/login` | invitado | 100 | 100 | 100 | 0 |
| `/cliente` | cliente | 100 | 100 | 100 | 0 |
| `/cliente/compras` | cliente | 100 | 100 | 100 | 0 |
| `/cliente/seguridad` | cliente | 100 | 100 | 100 | 0 |
| `/empleado` | empleado | 100 | 100 | 100 | 0 |
| `/empleado/exposiciones` | empleado | 100 | 100 | 100 | 0 |
| `/empleado/historial/compras` | empleado | 100 | 100 | 100 | 0 |
| `/admin` | administrador | 100 | 100 | 100 | 0 |
| `/admin/usuarios` | administrador | 100 | 100 | 100 | 0 |
| `/admin/bitacora` | administrador | 100 | 100 | 100 | 0 |

Galería tuvo 100 aun con el aviso, porque esa auditoría no pesa en la puntuación. El problema era real (WCAG 2.5.3, *Label in Name*): el `aria-label` «Ampliar …» no contenía el texto visible de la tarjeta. Tras la corrección se volvió a auditar; el resultado está en `registro-defectos.md`.

Una puntuación de 100 en Lighthouse **no** garantiza el cumplimiento completo de WCAG 2.2 AA. Faltan la revisión con WAVE y la revisión manual (teclado, zoom y lector de pantalla); ver `informe-pruebas.md`.

## Nueva auditoría tras corregir D-02

Fecha: 01/12/2026. Se usó el WAR recompilado.

| Página | Dispositivo | Accesibilidad | Auditorías aprobadas / fallidas |
| --- | --- | --- | --- |
| `/galeria` | móvil | 100 | 51 / 0 |
| `/galeria` | escritorio | 100 | 51 / 0 |
