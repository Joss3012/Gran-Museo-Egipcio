(function () {
    "use strict";

    // Rangos rápidos: rellenan las fechas y envían el formulario (la búsqueda la hace el servidor).
    const formulario = document.querySelector("[data-filtros-bitacora]");
    if (formulario) {
        // Fecha local (no UTC): con toISOString, después de las 19:00 en Ecuador saldría el día siguiente.
        const dos = (n) => String(n).padStart(2, "0");
        const aTexto = (fecha) => fecha.getFullYear() + "-" + dos(fecha.getMonth() + 1) + "-" + dos(fecha.getDate());
        formulario.querySelectorAll("[data-rango]").forEach((boton) => {
            boton.addEventListener("click", () => {
                const hoy = new Date();
                const desde = new Date(hoy);
                desde.setDate(hoy.getDate() - Number(boton.dataset.rango));
                formulario.querySelector("#desde").value = aTexto(desde);
                formulario.querySelector("#hasta").value = aTexto(hoy);
                formulario.submit();
            });
        });
    }

    // "Volver al listado" conserva los filtros anteriores si se llegó desde la bitácora.
    const volver = document.querySelector("[data-volver]");
    if (volver && document.referrer.includes("/admin/bitacora")) {
        volver.addEventListener("click", (evento) => {
            evento.preventDefault();
            history.back();
        });
    }
})();
