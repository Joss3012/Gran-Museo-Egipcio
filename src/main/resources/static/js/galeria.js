(() => {
    "use strict";

    const grid = document.getElementById("galeriaGrid");
    const filtros = Array.from(document.querySelectorAll(".gallery-filter"));
    const modalElement = document.getElementById("modalGaleria");

    if (!grid || filtros.length === 0 || !modalElement || typeof bootstrap === "undefined") {
        return;
    }

    const tarjetas = Array.from(grid.querySelectorAll(".gallery-card"));
    const contador = document.getElementById("contadorGaleria");
    const estadoVacio = document.getElementById("estadoVacioGaleria");
    const verTodas = document.getElementById("verTodasGaleria");
    const imagenModal = document.getElementById("imagenModalGaleria");
    const categoriaModal = document.getElementById("categoriaModalGaleria");
    const tituloModal = document.getElementById("tituloModalGaleria");
    const descripcionModal = document.getElementById("descripcionModalGaleria");
    const posicion = document.getElementById("posicionGaleria");
    const anterior = document.getElementById("anteriorGaleria");
    const siguiente = document.getElementById("siguienteGaleria");
    const creditos = document.getElementById("creditosModalGaleria");
    const modal = bootstrap.Modal.getOrCreateInstance(modalElement);

    let categoriaActiva = "todas";
    let tarjetasVisibles = tarjetas.slice();
    let indiceActual = -1;
    let disparadorActual = null;

    function actualizarFiltros() {
        filtros.forEach((filtro) => {
            const activo = filtro.dataset.categoria === categoriaActiva;
            const marcador = filtro.querySelector(".filter-marker");

            filtro.classList.toggle("is-active", activo);
            filtro.setAttribute("aria-pressed", String(activo));
            if (marcador) {
                marcador.hidden = !activo;
            }
        });
    }

    function obtenerVisibles() {
        return tarjetas.filter((tarjeta) => !tarjeta.hidden);
    }

    function actualizarResumen() {
        const cantidad = tarjetasVisibles.length;
        const base = cantidad === 1
            ? "Mostrando 1 imagen"
            : `Mostrando ${cantidad} imágenes`;
        // El nombre legible de la categoría se toma del botón renderizado por Thymeleaf.
        const filtroActivo = filtros.find((filtro) => filtro.dataset.categoria === categoriaActiva);
        const nombreCategoria = filtroActivo
            ? filtroActivo.textContent.replace("✓", "").trim()
            : "";

        contador.textContent = categoriaActiva === "todas" || !nombreCategoria
            ? base
            : `${base} de ${nombreCategoria}`;
        estadoVacio.hidden = cantidad !== 0;
        grid.hidden = cantidad === 0;
    }

    function aplicarFiltro(categoria) {
        categoriaActiva = categoria;
        tarjetas.forEach((tarjeta) => {
            tarjeta.hidden = categoria !== "todas" && tarjeta.dataset.categoria !== categoria;
        });
        tarjetasVisibles = obtenerVisibles();
        indiceActual = -1;
        actualizarFiltros();
        actualizarResumen();
    }

    function actualizarCredito(filaId, valorId, valor) {
        const fila = document.getElementById(filaId);
        const destino = document.getElementById(valorId);
        const existe = Boolean(valor && valor.trim());

        fila.hidden = !existe;
        destino.textContent = existe ? valor : "";
        return existe;
    }

    function mostrarImagen(indice) {
        if (indice < 0 || indice >= tarjetasVisibles.length) {
            return;
        }

        const tarjeta = tarjetasVisibles[indice];
        indiceActual = indice;
        imagenModal.src = tarjeta.dataset.imagen;
        imagenModal.alt = tarjeta.dataset.alt;
        categoriaModal.textContent = tarjeta.querySelector(".gallery-card-category").textContent;
        tituloModal.textContent = tarjeta.dataset.titulo;
        descripcionModal.textContent = tarjeta.dataset.descripcion;
        posicion.textContent = `${indice + 1} de ${tarjetasVisibles.length}`;

        const tieneAutor = actualizarCredito("filaAutorGaleria", "autorModalGaleria", tarjeta.dataset.autor);
        const tieneFuente = actualizarCredito("filaFuenteGaleria", "fuenteModalGaleria", tarjeta.dataset.fuente);
        const tieneLicencia = actualizarCredito("filaLicenciaGaleria", "licenciaModalGaleria", tarjeta.dataset.licencia);
        creditos.hidden = !(tieneAutor || tieneFuente || tieneLicencia);

        anterior.disabled = indice === 0;
        siguiente.disabled = indice === tarjetasVisibles.length - 1;
    }

    function abrirTarjeta(tarjeta) {
        tarjetasVisibles = obtenerVisibles();
        const indice = tarjetasVisibles.indexOf(tarjeta);

        if (indice === -1) {
            return;
        }

        disparadorActual = tarjeta;
        mostrarImagen(indice);
        modal.show();
    }

    function navegar(desplazamiento) {
        mostrarImagen(indiceActual + desplazamiento);
    }

    filtros.forEach((filtro) => {
        filtro.addEventListener("click", () => aplicarFiltro(filtro.dataset.categoria));
    });

    tarjetas.forEach((tarjeta) => {
        tarjeta.addEventListener("click", () => abrirTarjeta(tarjeta));
    });

    anterior.addEventListener("click", () => navegar(-1));
    siguiente.addEventListener("click", () => navegar(1));

    verTodas.addEventListener("click", () => {
        aplicarFiltro("todas");
        filtros.find((filtro) => filtro.dataset.categoria === "todas")?.focus();
    });

    document.addEventListener("keydown", (evento) => {
        if (!modalElement.classList.contains("show")) {
            return;
        }

        if (evento.key === "ArrowLeft" && !anterior.disabled) {
            evento.preventDefault();
            navegar(-1);
        }

        if (evento.key === "ArrowRight" && !siguiente.disabled) {
            evento.preventDefault();
            navegar(1);
        }
    });

    modalElement.addEventListener("hidden.bs.modal", () => {
        indiceActual = -1;
        disparadorActual?.focus();
    });

    aplicarFiltro("todas");
})();
