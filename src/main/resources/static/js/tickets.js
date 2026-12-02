(function () {
    "use strict";

    // Comprobante: solo necesita el botón de imprimir.
    document.querySelectorAll("[data-imprimir]").forEach((boton) => {
        boton.addEventListener("click", () => window.print());
    });

    const app = document.getElementById("tickets-app");
    if (!app) {
        return;
    }

    // ---------- Estado de la interfaz (solo informativo; el servidor decide) ----------
    const MAX_ENTRADAS = Number(app.dataset.maxEntradas);
    const HOY = app.dataset.hoy;             // AAAA-MM-DD en la zona horaria del museo
    const ULTIMO_DIA = app.dataset.ultimoDia;
    const estado = {
        fechasDisponibles: new Set(),
        fecha: null,
        horario: null,                       // { id, hora, cuposDisponibles }
        cantidades: new Map(),               // tipoId -> cantidad
        paso: 1,
        consultaHorarios: 0                  // descarta respuestas antiguas
    };

    const el = (id) => document.getElementById(id);
    const entradas = Array.from(document.querySelectorAll(".entrada"));
    const mensajePaso = el("mensajePaso");

    // ---------- Utilidades ----------
    const centavosATexto = (centavos) => "USD " + (centavos / 100).toFixed(2);
    const fechaLegible = window.CalendarioMuseo.fechaLegible;
    let calendario = null;
    const totalEntradas = () => Array.from(estado.cantidades.values()).reduce((a, b) => a + b, 0);

    function mostrarMensaje(texto) {
        mensajePaso.textContent = texto;
        mensajePaso.hidden = !texto;
    }

    // ---------- Paso 1: calendario ----------
    async function cargarFechas() {
        try {
            const respuesta = await fetch(app.dataset.urlFechas, { headers: { Accept: "application/json" } });
            if (!respuesta.ok) {
                throw new Error();
            }
            estado.fechasDisponibles = new Set(await respuesta.json());
        } catch (e) {
            mostrarMensaje("No se pudo cargar la disponibilidad. Recarga la página para intentarlo de nuevo.");
        }
        calendario.dibujar();
    }

    function seleccionarFecha(iso) {
        estado.fecha = iso;
        estado.horario = null; // un horario de otra fecha nunca se conserva
        mostrarMensaje("");
        consultarHorarios(iso);
        actualizarResumen();
    }

    // ---------- Paso 1: horarios ----------
    async function consultarHorarios(iso) {
        const consulta = ++estado.consultaHorarios;
        const lista = el("listaHorarios");
        const estadoHorarios = el("estadoHorarios");
        lista.replaceChildren();
        estadoHorarios.textContent = "Cargando horarios…";
        try {
            const url = `${app.dataset.urlHorarios}?fecha=${encodeURIComponent(iso)}`;
            const respuesta = await fetch(url, { headers: { Accept: "application/json" } });
            if (!respuesta.ok) {
                throw new Error();
            }
            const horarios = await respuesta.json();
            if (consulta !== estado.consultaHorarios) {
                return; // llegó tarde: el usuario ya eligió otra fecha
            }
            dibujarHorarios(horarios);
        } catch (e) {
            if (consulta === estado.consultaHorarios) {
                estadoHorarios.textContent = "No se pudieron cargar los horarios. Elige la fecha de nuevo.";
            }
        }
    }

    function dibujarHorarios(horarios) {
        const lista = el("listaHorarios");
        const disponibles = horarios.filter((h) => h.disponible).length;
        el("estadoHorarios").textContent = horarios.length === 0
            ? "No hay horarios para esta fecha."
            : `${fechaLegible(estado.fecha)}: ${disponibles} horario(s) disponible(s).`;
        horarios.forEach((horario) => {
            const boton = document.createElement("button");
            boton.type = "button";
            boton.className = "horario";
            boton.dataset.id = String(horario.id);
            boton.disabled = !horario.disponible;
            boton.setAttribute("aria-pressed", "false");
            const hora = document.createElement("span");
            hora.className = "horario-hora";
            hora.textContent = horario.hora;
            const cupos = document.createElement("span");
            cupos.className = "horario-cupos";
            cupos.textContent = horario.disponible ? `${horario.cuposDisponibles} cupos` : "Agotado";
            boton.append(hora, cupos);
            boton.addEventListener("click", () => seleccionarHorario(horario, boton));
            lista.appendChild(boton);
        });
        restaurarBorradorTrasHorarios(horarios);
    }

    function seleccionarHorario(horario, boton) {
        estado.horario = horario;
        el("listaHorarios").querySelectorAll(".horario").forEach((b) => b.setAttribute("aria-pressed", String(b === boton)));
        mostrarMensaje("");
        actualizarResumen();
    }

    // ---------- Paso 2: cantidades ----------
    function actualizarCantidad(item, delta) {
        const id = item.dataset.tipoId;
        const actual = estado.cantidades.get(id) || 0;
        const nueva = actual + delta;
        if (nueva < 0) {
            return;
        }
        if (delta > 0) {
            if (totalEntradas() + 1 > MAX_ENTRADAS) {
                mostrarMensaje(`Puedes comprar como máximo ${MAX_ENTRADAS} entradas por compra.`);
                return;
            }
            if (estado.horario && totalEntradas() + 1 > estado.horario.cuposDisponibles) {
                mostrarMensaje(`El horario elegido solo tiene ${estado.horario.cuposDisponibles} cupos disponibles.`);
                return;
            }
        }
        mostrarMensaje("");
        if (nueva === 0) {
            estado.cantidades.delete(id);
        } else {
            estado.cantidades.set(id, nueva);
        }
        item.querySelector(".cantidad-valor").textContent = String(nueva);
        item.querySelector(".subtotal-valor").textContent = centavosATexto(nueva * Number(item.dataset.precioCentavos));
        actualizarResumen();
    }

    // ---------- Resumen ----------
    function calcularTotalCentavos() {
        return entradas.reduce((suma, item) =>
            suma + (estado.cantidades.get(item.dataset.tipoId) || 0) * Number(item.dataset.precioCentavos), 0);
    }

    function actualizarResumen() {
        el("resumenFecha").textContent = estado.fecha ? fechaLegible(estado.fecha) : "Sin seleccionar";
        el("resumenHora").textContent = estado.horario ? estado.horario.hora : "Sin seleccionar";
        const lineas = el("resumenLineas");
        lineas.replaceChildren();
        entradas.forEach((item) => {
            const cantidad = estado.cantidades.get(item.dataset.tipoId) || 0;
            if (cantidad > 0) {
                const precio = Number(item.dataset.precioCentavos);
                const li = document.createElement("li");
                li.textContent = `${item.dataset.nombre}: ${cantidad} × ${centavosATexto(precio)} = ${centavosATexto(cantidad * precio)}`;
                lineas.appendChild(li);
            }
        });
        el("resumenCantidad").textContent = String(totalEntradas());
        el("resumenTotal").textContent = centavosATexto(calcularTotalCentavos());
        document.querySelectorAll("[data-resumen-visita]").forEach((dd) => {
            dd.textContent = estado.fecha && estado.horario ? `${fechaLegible(estado.fecha)} · ${estado.horario.hora}` : "—";
        });
    }

    // ---------- Pasos ----------
    function validarPaso(destino) {
        if (destino >= 2 && (!estado.fecha || !estado.horario)) {
            return "Selecciona una fecha y un horario.";
        }
        if (destino >= 3) {
            const total = totalEntradas();
            if (total === 0) {
                return "Debes seleccionar al menos una entrada.";
            }
            if (total > MAX_ENTRADAS || total > estado.horario.cuposDisponibles) {
                return "La cantidad de entradas supera el máximo o los cupos disponibles.";
            }
        }
        return "";
    }

    function mostrarPaso(destino, enfocar = true) {
        if (destino > estado.paso) {
            const error = validarPaso(destino);
            if (error) {
                mostrarMensaje(error);
                return;
            }
        }
        mostrarMensaje("");
        estado.paso = destino;
        document.querySelectorAll("[data-paso]").forEach((seccion) => {
            seccion.hidden = Number(seccion.dataset.paso) !== destino;
        });
        document.querySelectorAll("[data-indicador-paso]").forEach((indicador) => {
            const numero = Number(indicador.dataset.indicadorPaso);
            const completo = numero < destino;
            const actual = numero === destino;
            indicador.classList.toggle("is-completo", completo);
            indicador.classList.toggle("is-actual", actual);
            indicador.querySelector(".step-number").textContent = completo ? "✓" : String(numero);
            indicador.querySelector(".step-estado").textContent = completo ? "(completado)" : actual ? "(paso actual)" : "(pendiente)";
            if (actual) {
                indicador.setAttribute("aria-current", "step");
            } else {
                indicador.removeAttribute("aria-current");
            }
        });
        const titulo = document.querySelector(`[data-paso="${destino}"] h2`);
        if (titulo && enfocar) {
            titulo.setAttribute("tabindex", "-1");
            titulo.focus();
        }
    }

    // ---------- Paso 3: confirmación ----------
    function confirmarCompra(evento) {
        const formulario = evento.target;
        const error = validarPaso(3);
        if (error || formulario.dataset.enviando === "true") {
            evento.preventDefault();
            if (error) {
                mostrarMensaje(error);
            }
            return;
        }
        el("campoHorario").value = String(estado.horario.id);
        el("campoTotalEsperado").value = (calcularTotalCentavos() / 100).toFixed(2);
        llenarCamposEntradas(el("camposEntradas"));
        // Evita el doble clic; el servidor además rechaza duplicados con el token de operación.
        formulario.dataset.enviando = "true";
        const boton = el("botonConfirmar");
        boton.disabled = true;
        boton.textContent = "Procesando…";
    }

    function llenarCamposEntradas(contenedor) {
        contenedor.replaceChildren();
        let indice = 0;
        estado.cantidades.forEach((cantidad, tipoId) => {
            [["tipoEntradaId", tipoId], ["cantidad", cantidad]].forEach(([nombre, valor]) => {
                const input = document.createElement("input");
                input.type = "hidden";
                input.name = `entradas[${indice}].${nombre}`;
                input.value = String(valor);
                contenedor.appendChild(input);
            });
            indice++;
        });
    }

    // ---------- Selección guardada antes de iniciar sesión ----------
    function guardarBorrador(evento) {
        const error = validarPaso(3);
        if (error) {
            evento.preventDefault();
            mostrarMensaje(error);
            return;
        }
        const formulario = evento.target;
        formulario.elements.fecha.value = estado.fecha;
        formulario.elements.horarioId.value = String(estado.horario.id);
        llenarCamposEntradas(formulario.querySelector("[data-campos-borrador]"));
    }

    let borradorPendiente = null;

    function iniciarRestauracion() {
        const { borradorFecha, borradorHorario, borradorCantidades } = app.dataset;
        if (!borradorFecha || !borradorHorario) {
            return;
        }
        borradorPendiente = { horarioId: Number(borradorHorario), cantidades: borradorCantidades || "" };
        calendario.seleccionar(borradorFecha);
    }

    /** Tras cargar los horarios, vuelve a marcar el horario y las cantidades guardadas. */
    function restaurarBorradorTrasHorarios(horarios) {
        if (!borradorPendiente) {
            return;
        }
        const pendiente = borradorPendiente;
        borradorPendiente = null;
        const horario = horarios.find((h) => h.id === pendiente.horarioId && h.disponible);
        if (!horario) {
            mostrarMensaje("El horario que habías elegido ya no está disponible. Selecciona otro.");
            return;
        }
        seleccionarHorario(horario, el("listaHorarios").querySelector(`[data-id="${horario.id}"]`));
        pendiente.cantidades.split(",").filter(Boolean).forEach((par) => {
            const [tipoId, cantidad] = par.split(":");
            const item = entradas.find((e) => e.dataset.tipoId === tipoId);
            for (let i = 0; item && i < Number(cantidad); i++) {
                actualizarCantidad(item, 1);
            }
        });
        mostrarPaso(validarPaso(3) ? 2 : 3);
    }

    // ---------- Inicialización ----------
    function inicializarTickets() {
        calendario = window.CalendarioMuseo.crear({
            titulo: el("tituloMes"), dias: el("diasCalendario"),
            anterior: el("mesAnterior"), siguiente: el("mesSiguiente"),
            hoy: HOY, ultimoDia: ULTIMO_DIA,
            esDisponible: (iso) => estado.fechasDisponibles.has(iso),
            alSeleccionar: seleccionarFecha
        });
        entradas.forEach((item) => {
            item.querySelector('[data-accion="sumar"]').addEventListener("click", () => actualizarCantidad(item, 1));
            item.querySelector('[data-accion="restar"]').addEventListener("click", () => actualizarCantidad(item, -1));
        });
        document.querySelectorAll("[data-ir-paso]").forEach((boton) => {
            boton.addEventListener("click", () => mostrarPaso(Number(boton.dataset.irPaso)));
        });
        const formulario = el("formCompra");
        if (formulario) {
            formulario.addEventListener("submit", confirmarCompra);
        }
        const formularioBorrador = el("formBorrador");
        if (formularioBorrador) {
            formularioBorrador.addEventListener("submit", guardarBorrador);
        }
        mostrarPaso(1, false);
        actualizarResumen();
        cargarFechas().then(iniciarRestauracion);
    }

    inicializarTickets();
})();
