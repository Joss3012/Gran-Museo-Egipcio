(function () {
    "use strict";

    // Solo ayuda visual; la validación definitiva del cambio de contraseña la hace Java.
    // El botón "Mostrar / Ocultar" lo gestiona auth.js (data-toggle-password).
    const formulario = document.querySelector("[data-form-password]");
    if (!formulario) {
        return;
    }

    const nueva = document.getElementById("nuevaPassword");
    const confirmar = document.getElementById("confirmarPassword");
    const requisito = formulario.querySelector("[data-requisito]");
    const coincidencia = formulario.querySelector("[data-coincidencia]");

    function revisar() {
        const largoOk = nueva.value.length >= 8;
        requisito.textContent = (largoOk ? "✓ " : "○ ") + "Al menos 8 caracteres y diferente de la actual.";
        requisito.classList.toggle("is-ok", largoOk);

        if (confirmar.value === "") {
            coincidencia.textContent = "";
            coincidencia.classList.remove("is-ok", "is-error");
            return;
        }
        const iguales = nueva.value === confirmar.value;
        coincidencia.textContent = iguales ? "✓ Las contraseñas coinciden." : "✗ Las contraseñas no coinciden.";
        coincidencia.classList.toggle("is-ok", iguales);
        coincidencia.classList.toggle("is-error", !iguales);
    }

    nueva.addEventListener("input", revisar);
    confirmar.addEventListener("input", revisar);

    // Evita enviar el formulario dos veces con doble clic.
    formulario.addEventListener("submit", () => {
        formulario.querySelector("button[type=submit]").disabled = true;
    });
})();
