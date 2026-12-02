(function () {
    "use strict";

    // Solo mejora la experiencia: la validación definitiva siempre la hace el servidor.
    const LONGITUD_MINIMA = 8;

    function inicializarMostrarPassword() {
        document.querySelectorAll("[data-toggle-password]").forEach((boton) => {
            const campo = document.getElementById(boton.dataset.togglePassword);
            if (!campo) {
                return;
            }
            boton.addEventListener("click", () => {
                const mostrar = campo.type === "password";
                campo.type = mostrar ? "text" : "password";
                boton.textContent = mostrar ? "Ocultar" : "Mostrar";
                boton.setAttribute("aria-pressed", String(mostrar));
            });
        });
    }

    function actualizarRequisitoLongitud(campo, indicador) {
        const cumple = campo.value.length >= LONGITUD_MINIMA;
        indicador.classList.toggle("is-ok", cumple);
        // Texto e icono, no solo color, para comunicar el estado.
        indicador.querySelector(".hint-icon").textContent = cumple ? "✓" : "○";
        indicador.querySelector(".hint-text").textContent = cumple
            ? "Longitud mínima cumplida."
            : "Al menos 8 caracteres.";
    }

    function actualizarCoincidencia(password, confirmacion, estado) {
        if (confirmacion.value === "") {
            estado.textContent = "";
            estado.classList.remove("is-ok", "is-error");
            return;
        }
        const coinciden = password.value === confirmacion.value;
        estado.textContent = coinciden ? "✓ Las contraseñas coinciden." : "✗ Las contraseñas no coinciden.";
        estado.classList.toggle("is-ok", coinciden);
        estado.classList.toggle("is-error", !coinciden);
    }

    function inicializarRegistro() {
        const formulario = document.querySelector("[data-form-registro]");
        if (!formulario) {
            return;
        }
        const password = document.getElementById("password");
        const confirmacion = document.getElementById("confirmarPassword");
        const indicador = formulario.querySelector("[data-requisito-longitud]");
        const estado = formulario.querySelector("[data-estado-coincidencia]");

        password.addEventListener("input", () => {
            actualizarRequisitoLongitud(password, indicador);
            actualizarCoincidencia(password, confirmacion, estado);
        });
        confirmacion.addEventListener("input", () => actualizarCoincidencia(password, confirmacion, estado));
    }

    inicializarMostrarPassword();
    inicializarRegistro();
})();
