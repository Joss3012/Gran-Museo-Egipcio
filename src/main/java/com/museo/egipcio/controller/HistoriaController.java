package com.museo.egipcio.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.museo.egipcio.service.HistoriaService;

@Controller
public class HistoriaController {

    private final HistoriaService historiaService;

    public HistoriaController(HistoriaService historiaService) {
        this.historiaService = historiaService;
    }

    @GetMapping({ "/historia", "/historia/" })
    public String mostrarHistoria(Model model) {
        model.addAttribute("seccionesHistoricas", historiaService.obtenerSeccionesHistoricas());
        model.addAttribute("indicadores", historiaService.obtenerIndicadores());
        model.addAttribute("contenidosBarca", historiaService.obtenerContenidosBarca());
        model.addAttribute("imagenBarca", historiaService.obtenerImagenBarca());
        model.addAttribute("legado", historiaService.obtenerLegado());
        model.addAttribute("modelo", historiaService.obtenerModeloPrincipal());
        model.addAttribute("fuenteMuseo", historiaService.obtenerFuenteMuseo());
        model.addAttribute("fuenteBarca", historiaService.obtenerFuenteBarca());
        model.addAttribute("paginaActiva", "historia");
        return "historia";
    }
}
