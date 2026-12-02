(() => {
    "use strict";

    const enlaceExposiciones = document.querySelector(".js-scroll-exposiciones");
    const seccionExposiciones = document.querySelector("#exposiciones-temporales");

    if (!enlaceExposiciones || !seccionExposiciones) {
        return;
    }

    enlaceExposiciones.addEventListener("click", (evento) => {
        evento.preventDefault();
        const reducirMovimiento = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

        seccionExposiciones.scrollIntoView({
            behavior: reducirMovimiento ? "auto" : "smooth",
            block: "start"
        });
        seccionExposiciones.setAttribute("tabindex", "-1");
        seccionExposiciones.focus({ preventScroll: true });
    });
})();
