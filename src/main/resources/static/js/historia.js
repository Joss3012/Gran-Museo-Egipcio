(function () {
    "use strict";

    const visor = document.getElementById("visorModelo");
    if (!visor) {
        return;
    }

    const botonExplorar = document.getElementById("botonExplorar");
    const inicioVisor = document.getElementById("inicioVisor");
    const errorVisor = document.getElementById("errorVisor");
    const detalleError = document.getElementById("detalleErrorVisor");
    const botonReintentar = document.getElementById("botonReintentar");
    const estado = document.getElementById("estadoVisor");
    const progreso = visor.querySelector(".viewer-progress");
    const barraProgreso = visor.querySelector(".viewer-progress-bar");
    const controles = [
        document.getElementById("botonAcercar"),
        document.getElementById("botonAlejar"),
        document.getElementById("botonRestablecer")
    ];
    const [botonAcercar, botonAlejar, botonRestablecer] = controles;

    // Valores iniciales tomados del propio HTML para no duplicarlos.
    const ORBITA_INICIAL = visor.getAttribute("camera-orbit");
    const FACTOR_ZOOM = 0.8;
    let intentos = 0;

    function navegadorAdmite3D() {
        const lienzo = document.createElement("canvas");
        return Boolean(lienzo.getContext("webgl2") || lienzo.getContext("webgl"));
    }

    function actualizarEstado(mensaje) {
        estado.textContent = mensaje;
    }

    function habilitarControles(habilitados) {
        controles.forEach((boton) => {
            boton.disabled = !habilitados;
        });
    }

    function mostrarError(mensaje) {
        progreso.hidden = true;
        inicioVisor.hidden = true;
        errorVisor.hidden = false;
        detalleError.textContent = mensaje;
        habilitarControles(false);
        actualizarEstado("El modelo 3D no está disponible. El contenido histórico sigue disponible.");
    }

    // Carga diferida: el archivo GLB solo se solicita cuando el usuario lo pide.
    function cargarModelo() {
        if (!navegadorAdmite3D()) {
            mostrarError("Tu navegador o dispositivo no admite gráficos 3D (WebGL).");
            botonReintentar.hidden = true;
            return;
        }

        errorVisor.hidden = true;
        inicioVisor.hidden = true;
        progreso.hidden = false;
        barraProgreso.style.width = "0%";
        actualizarEstado("Cargando modelo 3D…");

        // Model Viewer ignora un src idéntico al anterior; en los reintentos se añade
        // un parámetro distinto para forzar una nueva solicitud del archivo.
        intentos += 1;
        visor.src = intentos === 1 ? visor.dataset.src : `${visor.dataset.src}?reintento=${intentos}`;
    }

    function gestionarProgreso(evento) {
        const porcentaje = Math.round(evento.detail.totalProgress * 100);
        barraProgreso.style.width = porcentaje + "%";
        barraProgreso.setAttribute("aria-valuenow", String(porcentaje));
    }

    function gestionarCargaModelo() {
        progreso.hidden = true;
        visor.dismissPoster();
        habilitarControles(true);
        actualizarEstado("Modelo 3D cargado. Arrastra para girarlo o usa los controles de zoom.");
    }

    // getCameraOrbit() devuelve la posición actual (aún animándose); se guarda el
    // radio de destino para que varios clics seguidos acumulen el zoom.
    let radioObjetivo = null;

    function cambiarZoom(factor) {
        const orbita = visor.getCameraOrbit();
        const radioBase = radioObjetivo ?? orbita.radius;
        radioObjetivo = radioBase * factor;
        // Model Viewer limita el radio con min-camera-orbit y max-camera-orbit.
        visor.cameraOrbit = `${orbita.theta}rad ${orbita.phi}rad ${radioObjetivo}m`;
    }

    function restablecerVista() {
        radioObjetivo = null;
        visor.cameraOrbit = ORBITA_INICIAL;
        visor.cameraTarget = "auto auto auto";
        visor.fieldOfView = "auto";
        actualizarEstado("Vista restablecida.");
    }

    botonExplorar.addEventListener("click", cargarModelo);
    botonReintentar.addEventListener("click", cargarModelo);
    botonAcercar.addEventListener("click", () => cambiarZoom(FACTOR_ZOOM));
    botonAlejar.addEventListener("click", () => cambiarZoom(1 / FACTOR_ZOOM));
    botonRestablecer.addEventListener("click", restablecerVista);

    visor.addEventListener("camera-change", (evento) => {
        if (evento.detail.source === "user-interaction") {
            radioObjetivo = null;
        }
    });
    visor.addEventListener("progress", gestionarProgreso);
    visor.addEventListener("load", gestionarCargaModelo);
    visor.addEventListener("error", () => mostrarError("No se pudo descargar o interpretar el archivo del modelo."));

    // Si la biblioteca no llega a cargarse (por ejemplo, sin conexión al recurso), se informa en lugar de fallar en silencio.
    window.addEventListener("load", () => {
        if (!customElements.get("model-viewer")) {
            mostrarError("No se pudo cargar el componente de visualización 3D.");
        }
    });
})();
