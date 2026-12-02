(function () {
    "use strict";

    // Comprobante: solo necesita el botón de imprimir.
    document.querySelectorAll("[data-imprimir]").forEach((boton) => {
        boton.addEventListener("click", () => window.print());
    });

    const app = document.getElementById("reservas-app");
    if (!app) {
        return;
    }

    // ---------- Estado (informativo: el servidor valida y calcula todo) ----------
    const DURACION_MIN = Number(app.dataset.duracionMin);
    const DURACION_MAX = Number(app.dataset.duracionMax);
    const estado = {
        sala: null,          // { id, nombre, capacidad, precioCentavos, elemento }
        fecha: null,         // AAAA-MM-DD
        bloques: [],         // respuesta del servidor
        inicio: null,        // índice del primer bloque
        fin: null,           // índice del último bloque (incluido)
        totalServidor: null, // total validado por el servidor (texto "80.00")
        paso: 1,
        consulta: 0          // descarta respuestas antiguas
    };
    const el = (id) => document.getElementById(id);
    const tarjetas = Array.from(document.querySelectorAll(".sala"));
    const fechaLegible = window.CalendarioMuseo.fechaLegible;
    const centavosATexto = (c) => "USD " + (c / 100).toFixed(2);
    let calendario = null;

    function mostrarMensaje(texto) {
        el("mensajePaso").textContent = texto;
        el("mensajePaso").hidden = !texto;
    }

    // ---------- Salas ----------
    function seleccionarSala(tarjeta) {
        estado.sala = {
            id: Number(tarjeta.dataset.salaId),
            nombre: tarjeta.querySelector(".sala-nombre").textContent,
            capacidad: Number(tarjeta.dataset.capacidad),
            precioCentavos: Number(tarjeta.dataset.precioCentavos),
            horario: tarjeta.querySelector(".sala-horario").textContent
        };
        tarjetas.forEach((t) => {
            const elegida = t === tarjeta;
            t.classList.toggle("is-seleccionada", elegida);
            t.querySelector(".sala-boton").setAttribute("aria-pressed", String(elegida));
        });
        el("salaElegida").hidden = false;
        el("nombreSalaElegida").textContent = estado.sala.nombre;
        el("detalleSalaElegida").textContent =
            `Capacidad ${estado.sala.capacidad} personas · ${centavosATexto(estado.sala.precioCentavos)} por hora · Horario ${estado.sala.horario}`;
        el("capacidadMaxima").textContent = String(estado.sala.capacidad);
        el("campoAsistentes").max = String(estado.sala.capacidad);
        reiniciarIntervalo(); // un horario de otra sala nunca se conserva
        mostrarMensaje("");
        consultarDisponibilidad();
        actualizarResumen();
    }

    function seleccionarFecha(iso) {
        estado.fecha = iso;
        reiniciarIntervalo();
        mostrarMensaje("");
        consultarDisponibilidad();
        actualizarResumen();
    }

    // ---------- Disponibilidad ----------
    async function consultarDisponibilidad() {
        const lista = el("listaBloques");
        const estadoBloques = el("estadoBloques");
        if (!estado.sala || !estado.fecha) {
            estadoBloques.textContent = "Selecciona una sala y una fecha.";
            lista.replaceChildren();
            return;
        }
        const consulta = ++estado.consulta;
        lista.replaceChildren();
        estado.bloques = [];
        estadoBloques.textContent = "Consultando disponibilidad…";
        try {
            const url = `${app.dataset.urlDisponibilidad}?salaId=${estado.sala.id}&fecha=${encodeURIComponent(estado.fecha)}`;
            const respuesta = await fetch(url, { headers: { Accept: "application/json" } });
            if (!respuesta.ok) {
                throw new Error();
            }
            const datos = await respuesta.json();
            if (consulta !== estado.consulta) {
                return; // llegó tarde: cambiaron la sala o la fecha
            }
            estado.bloques = datos.bloques;
            mostrarBloquesHorarios();
            restaurarBorradorTrasBloques();
        } catch (e) {
            if (consulta === estado.consulta) {
                estadoBloques.textContent = "No se pudo consultar la disponibilidad. Inténtalo de nuevo.";
            }
        }
    }

    const ETIQUETAS = { DISPONIBLE: "Disponible", OCUPADO: "Ocupado", PASADO: "Transcurrido" };

    function mostrarBloquesHorarios() {
        const lista = el("listaBloques");
        lista.replaceChildren();
        const libres = estado.bloques.filter((b) => b.disponible).length;
        el("estadoBloques").textContent = estado.bloques.length === 0
            ? "La sala no tiene horarios para esta fecha."
            : `${fechaLegible(estado.fecha)}: ${libres} bloque(s) disponible(s).`;
        estado.bloques.forEach((bloque, indice) => {
            const seleccionado = estado.inicio !== null && indice >= estado.inicio && indice <= estado.fin;
            const boton = document.createElement("button");
            boton.type = "button";
            boton.className = "bloque" + (bloque.estado === "OCUPADO" ? " bloque--ocupado" : "")
                + (bloque.estado === "PASADO" ? " bloque--pasado" : "");
            boton.disabled = !bloque.disponible;
            boton.setAttribute("aria-pressed", String(seleccionado));
            const textoEstado = seleccionado ? "Seleccionado" : ETIQUETAS[bloque.estado];
            boton.setAttribute("aria-label", `${bloque.inicio} a ${bloque.fin}, ${textoEstado}`);
            const hora = document.createElement("span");
            hora.className = "bloque-hora";
            hora.textContent = `${bloque.inicio}–${bloque.fin}`;
            const marca = document.createElement("span");
            marca.className = "bloque-estado";
            marca.textContent = (seleccionado ? "✓ " : bloque.estado === "OCUPADO" ? "✕ " : "") + textoEstado;
            boton.append(hora, marca);
            boton.addEventListener("click", () => seleccionarHorario(indice));
            lista.appendChild(boton);
        });
    }

    /**
     * Primer clic: bloque de inicio. Segundo clic en un bloque posterior: último bloque.
     * El intervalo debe ser continuo, libre y de DURACION_MIN a DURACION_MAX horas.
     */
    function seleccionarHorario(indice) {
        if (estado.inicio === null || indice < estado.inicio || estado.fin !== estado.inicio) {
            estado.inicio = indice;
            estado.fin = indice;
        } else {
            const horas = indice - estado.inicio + 1;
            const libres = estado.bloques.slice(estado.inicio, indice + 1).every((b) => b.disponible);
            if (!libres) {
                mostrarMensaje("El intervalo contiene horarios ocupados. Elige bloques seguidos y disponibles.");
                return;
            }
            if (horas > DURACION_MAX) {
                mostrarMensaje(`La duración máxima de una reserva es de ${DURACION_MAX} horas.`);
                return;
            }
            estado.fin = indice;
        }
        estado.totalServidor = null;
        mostrarMensaje("");
        mostrarBloquesHorarios();
        actualizarResumen();
    }

    function reiniciarIntervalo() {
        estado.inicio = null;
        estado.fin = null;
        estado.totalServidor = null;
    }

    // ---------- Cálculos informativos ----------
    function calcularDuracion() {
        return estado.inicio === null ? 0 : estado.fin - estado.inicio + 1;
    }

    function calcularTotal() {
        return estado.sala ? estado.sala.precioCentavos * calcularDuracion() : 0;
    }

    function horaInicio() {
        return estado.inicio === null ? null : estado.bloques[estado.inicio].inicio;
    }

    function horaFin() {
        return estado.fin === null ? null : estado.bloques[estado.fin].fin;
    }

    function tipoSeleccionado() {
        const select = el("campoTipo");
        return select.value ? select.options[select.selectedIndex].text : "—";
    }

    function actualizarResumen() {
        const duracion = calcularDuracion();
        const asistentes = el("campoAsistentes").value;
        el("resumenSala").textContent = estado.sala ? estado.sala.nombre : "Sin seleccionar";
        el("resumenFecha").textContent = estado.fecha ? fechaLegible(estado.fecha) : "Sin seleccionar";
        el("resumenHorario").textContent = duracion ? `${horaInicio()} – ${horaFin()}` : "Sin seleccionar";
        el("resumenDuracion").textContent = duracion ? `${duracion} ${duracion === 1 ? "hora" : "horas"}` : "—";
        el("resumenAsistentes").textContent = estado.sala && asistentes ? `${asistentes} de ${estado.sala.capacidad}` : "—";
        el("resumenTipo").textContent = tipoSeleccionado();
        el("resumenPrecio").textContent = estado.sala ? centavosATexto(estado.sala.precioCentavos) : "—";
        el("resumenTotal").textContent = centavosATexto(calcularTotal());
    }

    // ---------- Validación de pasos ----------
    function validarAsistentes() {
        const campo = el("campoAsistentes");
        const valor = Number(campo.value);
        let error = "";
        if (!campo.value || !Number.isInteger(valor) || valor < 1) {
            error = "Indica un número de asistentes mayor que cero.";
        } else if (estado.sala && valor > estado.sala.capacidad) {
            error = "El número de asistentes supera la capacidad de la sala.";
        }
        campo.classList.toggle("is-invalid", Boolean(error));
        campo.setAttribute("aria-invalid", String(Boolean(error)));
        return error;
    }

    function validarPaso(destino) {
        if (destino >= 2) {
            if (!estado.sala) {
                return "Selecciona una sala.";
            }
            if (!estado.fecha) {
                return "Selecciona una fecha válida.";
            }
            if (calcularDuracion() < DURACION_MIN) {
                return "Selecciona el horario de tu evento.";
            }
        }
        if (destino >= 3) {
            const errorAsistentes = validarAsistentes();
            if (errorAsistentes) {
                return errorAsistentes;
            }
            if (!el("campoTipo").value) {
                el("campoTipo").setAttribute("aria-invalid", "true");
                return "Selecciona un tipo de evento.";
            }
            el("campoTipo").setAttribute("aria-invalid", "false");
            if (!el("campoMotivo").value.trim()) {
                el("campoMotivo").setAttribute("aria-invalid", "true");
                return "Describe el motivo del evento.";
            }
            el("campoMotivo").setAttribute("aria-invalid", "false");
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
        document.querySelectorAll("[data-paso]").forEach((s) => { s.hidden = Number(s.dataset.paso) !== destino; });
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
        if (destino === 3) {
            prepararConfirmacion();
        }
        const titulo = document.querySelector(`[data-paso="${destino}"] h2`);
        if (titulo && enfocar) {
            titulo.setAttribute("tabindex", "-1");
            titulo.focus();
        }
    }

    // ---------- Confirmación ----------
    async function prepararConfirmacion() {
        const duracion = calcularDuracion();
        const datos = {
            sala: estado.sala.nombre,
            fecha: fechaLegible(estado.fecha),
            horario: `${horaInicio()} – ${horaFin()}`,
            duracion: `${duracion} ${duracion === 1 ? "hora" : "horas"}`,
            asistentes: `${el("campoAsistentes").value} personas`,
            tipo: tipoSeleccionado(),
            motivo: el("campoMotivo").value.trim(),
            total: "Calculando…"
        };
        Object.entries(datos).forEach(([clave, valor]) => {
            const dd = document.querySelector(`[data-confirmar="${clave}"]`);
            if (dd) {
                dd.textContent = valor;
            }
        });
        // Total calculado por el servidor con el precio vigente.
        try {
            const url = `${app.dataset.urlCotizacion}?salaId=${estado.sala.id}&horaInicio=${horaInicio()}&horaFin=${horaFin()}`;
            const respuesta = await fetch(url, { headers: { Accept: "application/json" } });
            if (!respuesta.ok) {
                throw new Error();
            }
            const cotizacion = await respuesta.json();
            estado.totalServidor = Number(cotizacion.total).toFixed(2);
            document.querySelector('[data-confirmar="total"]').textContent = "USD " + estado.totalServidor;
        } catch (e) {
            estado.totalServidor = null;
            document.querySelector('[data-confirmar="total"]').textContent = "No disponible; vuelve a intentarlo.";
        }
    }

    function copiarCampos(formulario, conTextos) {
        const valores = {
            salaId: estado.sala.id,
            fechaEvento: estado.fecha,
            horaInicio: horaInicio(),
            horaFin: horaFin(),
            numeroAsistentes: el("campoAsistentes").value,
            tipoEvento: el("campoTipo").value
        };
        if (conTextos) {
            valores.motivoEvento = el("campoMotivo").value;
            valores.observaciones = el("campoObservaciones").value;
            valores.totalEsperado = estado.totalServidor || "";
        }
        Object.entries(valores).forEach(([nombre, valor]) => {
            if (formulario.elements[nombre]) {
                formulario.elements[nombre].value = String(valor ?? "");
            }
        });
    }

    function confirmarReserva(evento) {
        const formulario = evento.target;
        const error = validarPaso(3) || (estado.totalServidor ? "" : "Espera a que se calcule el total.");
        if (error || formulario.dataset.enviando === "true") {
            evento.preventDefault();
            if (error) {
                mostrarMensaje(error);
            }
            return;
        }
        copiarCampos(formulario, true);
        // Evita el doble clic; el servidor además rechaza duplicados con el token de operación.
        formulario.dataset.enviando = "true";
        el("botonConfirmar").disabled = true;
        el("botonConfirmar").textContent = "Procesando…";
    }

    function guardarBorrador(evento) {
        if (!estado.sala || !estado.fecha) {
            evento.preventDefault();
            mostrarMensaje("Selecciona una sala y una fecha antes de continuar.");
            return;
        }
        copiarCampos(evento.target, false);
    }

    // ---------- Selección guardada antes de iniciar sesión ----------
    let borrador = null;

    function iniciarRestauracion() {
        const d = app.dataset;
        if (!d.borradorSala || !d.borradorFecha) {
            return;
        }
        borrador = { inicio: d.borradorInicio, fin: d.borradorFin };
        if (d.borradorAsistentes) {
            el("campoAsistentes").value = d.borradorAsistentes;
        }
        if (d.borradorTipo) {
            el("campoTipo").value = d.borradorTipo;
        }
        const tarjeta = tarjetas.find((t) => t.dataset.salaId === d.borradorSala);
        if (!tarjeta) {
            borrador = null;
            return;
        }
        seleccionarSala(tarjeta);
        calendario.seleccionar(d.borradorFecha);
    }

    function restaurarBorradorTrasBloques() {
        if (!borrador) {
            return;
        }
        const guardado = borrador;
        borrador = null;
        const inicio = estado.bloques.findIndex((b) => b.inicio === guardado.inicio);
        const fin = estado.bloques.findIndex((b) => b.fin === guardado.fin);
        if (inicio < 0 || fin < inicio || !estado.bloques.slice(inicio, fin + 1).every((b) => b.disponible)) {
            mostrarMensaje("El horario que habías elegido ya no está disponible. Selecciona otro.");
            return;
        }
        estado.inicio = inicio;
        estado.fin = fin;
        mostrarBloquesHorarios();
        actualizarResumen();
        mostrarPaso(2);
        el("ayudaMotivo").textContent = "Tu selección se recuperó. Escribe de nuevo el motivo del evento (máximo 500 caracteres).";
    }

    // ---------- Inicialización ----------
    function inicializarReservas() {
        calendario = window.CalendarioMuseo.crear({
            titulo: el("tituloMes"), dias: el("diasCalendario"),
            anterior: el("mesAnterior"), siguiente: el("mesSiguiente"),
            hoy: app.dataset.hoy, ultimoDia: app.dataset.ultimoDia,
            esDisponible: () => true, // la ocupación se ve por bloques tras elegir la fecha
            alSeleccionar: seleccionarFecha
        });
        tarjetas.forEach((tarjeta) => {
            tarjeta.querySelector(".sala-boton").addEventListener("click", () => seleccionarSala(tarjeta));
        });
        ["campoAsistentes", "campoTipo"].forEach((id) => el(id).addEventListener("input", () => {
            if (id === "campoAsistentes") {
                validarAsistentes();
            }
            actualizarResumen();
        }));
        document.querySelectorAll("[data-ir-paso]").forEach((boton) => {
            boton.addEventListener("click", () => mostrarPaso(Number(boton.dataset.irPaso)));
        });
        const formulario = el("formReserva");
        if (formulario) {
            formulario.addEventListener("submit", confirmarReserva);
        }
        const formularioBorrador = el("formBorrador");
        if (formularioBorrador) {
            formularioBorrador.addEventListener("submit", guardarBorrador);
        }
        mostrarPaso(1, false);
        actualizarResumen();
        iniciarRestauracion();
    }

    inicializarReservas();
})();
