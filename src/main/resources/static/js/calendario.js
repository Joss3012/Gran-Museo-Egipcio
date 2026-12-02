/*
 * Calendario mensual accesible compartido por Tickets y Reservas (JavaScript puro).
 * Trabaja con fechas ISO (AAAA-MM-DD) en UTC para no depender de la zona del navegador:
 * "hoy" y el último día llegan del servidor (zona horaria del museo).
 */
window.CalendarioMuseo = (function () {
    "use strict";

    const formatoFecha = new Intl.DateTimeFormat("es", { day: "numeric", month: "long", year: "numeric", timeZone: "UTC" });
    const formatoMes = new Intl.DateTimeFormat("es", { month: "long", year: "numeric", timeZone: "UTC" });
    const isoDe = (anio, mes, dia) => `${anio}-${String(mes + 1).padStart(2, "0")}-${String(dia).padStart(2, "0")}`;
    const indiceMes = (iso) => Number(iso.slice(0, 4)) * 12 + Number(iso.slice(5, 7)) - 1;

    function fechaLegible(iso) {
        return formatoFecha.format(new Date(iso + "T00:00:00Z"));
    }

    /**
     * opciones: { titulo, dias, anterior, siguiente (elementos), hoy, ultimoDia (ISO),
     *             esDisponible(iso) -> boolean, alSeleccionar(iso) }
     */
    function crear(opciones) {
        let mesVisible = indiceMes(opciones.hoy);
        let seleccionada = null;

        function dibujar() {
            const anio = Math.floor(mesVisible / 12);
            const mes = mesVisible % 12;
            const texto = formatoMes.format(new Date(Date.UTC(anio, mes, 1)));
            opciones.titulo.textContent = texto.charAt(0).toUpperCase() + texto.slice(1);
            opciones.dias.replaceChildren();

            const primerDia = (new Date(Date.UTC(anio, mes, 1)).getUTCDay() + 6) % 7; // lunes = 0
            const diasMes = new Date(Date.UTC(anio, mes + 1, 0)).getUTCDate();
            for (let i = 0; i < primerDia; i++) {
                opciones.dias.appendChild(document.createElement("span"));
            }
            for (let dia = 1; dia <= diasMes; dia++) {
                const iso = isoDe(anio, mes, dia);
                const disponible = iso >= opciones.hoy && iso <= opciones.ultimoDia && opciones.esDisponible(iso);
                const boton = document.createElement("button");
                boton.type = "button";
                boton.className = "calendar-day";
                boton.textContent = String(dia);
                boton.disabled = !disponible;
                boton.setAttribute("aria-pressed", String(iso === seleccionada));
                boton.setAttribute("aria-label", `${fechaLegible(iso)}${disponible ? "" : ", sin disponibilidad"}`);
                boton.addEventListener("click", () => seleccionar(iso));
                opciones.dias.appendChild(boton);
            }
            opciones.anterior.disabled = mesVisible <= indiceMes(opciones.hoy);
            opciones.siguiente.disabled = mesVisible >= indiceMes(opciones.ultimoDia);
        }

        function seleccionar(iso) {
            seleccionada = iso;
            mesVisible = indiceMes(iso);
            dibujar();
            opciones.alSeleccionar(iso);
        }

        opciones.anterior.addEventListener("click", () => { mesVisible--; dibujar(); });
        opciones.siguiente.addEventListener("click", () => { mesVisible++; dibujar(); });
        dibujar();

        return { dibujar, seleccionar, fecha: () => seleccionada };
    }

    return { crear, fechaLegible };
})();
