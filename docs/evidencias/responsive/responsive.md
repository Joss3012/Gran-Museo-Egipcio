# Diseño responsivo: resultado real

- **Fecha:** 01/12/2026.
- **Herramienta:** Playwright (Chromium), cambiando el viewport real.
- **Por qué no iframes:** con iframes no funciona, porque la aplicación envía `X-Frame-Options: DENY`.
- **Tamaños:** 1920×1080, 788×1024 y 375×667.

**Páginas revisadas: 30**

- **Públicas (7):** `/`, `/galeria`, `/historia`, `/tickets`, `/reservas`, `/login`, `/registro`.
- **Cliente (5):** `/cliente`, `/cliente/compras`, `/cliente/reservas`, `/cliente/perfil`, `/cliente/seguridad`.
- **Empleado (12):** `/empleado`, `/exposiciones`, `/exposiciones/nueva`, `/galeria`, `/historia`, `/servicios`, `/informacion`, `/salas`, `/entradas`, `/horarios`, `/historial/compras`, `/historial/reservas`.
- **Administrador (6):** `/admin`, `/admin/usuarios`, `/admin/usuarios/nuevo`, `/admin/compras`, `/admin/reservas`, `/admin/bitacora`.

**Criterios:** código HTTP 200, sin redirección al login, desborde horizontal = 0 px (`scrollWidth - clientWidth`), exactamente un `<h1>` e imágenes cargadas.

**Resultado:** 90 combinaciones, **0 desbordes**, un H1 en todas y todas con código 200.

Hubo dos avisos de «imagen rota» (Galería y nueva exposición, en los 3 tamaños). Al revisarlos resultaron **falsos positivos**: son el `<img>` del lightbox y el de la vista previa, que no tienen `src` hasta que el usuario los abre (decisión de la Fase 02 para no pedir una imagen vacía).

Las capturas de pantalla para el documento académico se tomarán en la Fase 12.
