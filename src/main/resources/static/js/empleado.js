(function () {
    "use strict";

    // Solo mejora la experiencia: todas las validaciones y reglas están en el servidor.

    // 1. Confirmación antes de desactivar un registro.
    document.querySelectorAll("form[data-confirmar]").forEach((formulario) => {
        formulario.addEventListener("submit", (evento) => {
            if (!window.confirm(formulario.dataset.confirmar)) {
                evento.preventDefault();
            }
        });
    });

    // 2. Vista previa de la imagen elegida en los selectores de recursos.
    // Ruta base de la aplicación (context path del WAR) sin la barra final.
    const raiz = (document.querySelector("meta[name='contexto']")?.content || "/").replace(/\/$/, "");
    document.querySelectorAll("select[data-vista-previa]").forEach((selector) => {
        const imagen = selector.parentElement.querySelector(".panel-vista-previa");
        if (!imagen) {
            return;
        }
        selector.addEventListener("change", () => {
            if (selector.value) {
                imagen.src = raiz + selector.value;
                imagen.classList.remove("d-none");
            } else {
                imagen.removeAttribute("src");
                imagen.classList.add("d-none");
            }
        });
    });

    // 3. Evita enviar dos veces el mismo formulario con doble clic.
    document.querySelectorAll("form[data-formulario]").forEach((formulario) => {
        formulario.addEventListener("submit", () => {
            const boton = formulario.querySelector("button[type=submit]");
            if (boton) {
                boton.disabled = true;
            }
        });
    });
})();
