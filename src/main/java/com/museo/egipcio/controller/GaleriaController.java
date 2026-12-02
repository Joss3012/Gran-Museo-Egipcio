package com.museo.egipcio.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.museo.egipcio.model.ImagenGaleria;
import com.museo.egipcio.service.GaleriaService;

@Controller
public class GaleriaController {

    private final GaleriaService galeriaService;

    public GaleriaController(GaleriaService galeriaService) {
        this.galeriaService = galeriaService;
    }

    @GetMapping({ "/galeria", "/galeria/" })
    public String mostrarGaleria(Model model) {
        List<ImagenGaleria> imagenes = galeriaService.obtenerImagenesActivas();

        model.addAttribute("imagenes", imagenes);
        model.addAttribute("categorias", galeriaService.obtenerCategorias());
        model.addAttribute("totalImagenes", imagenes.size());
        model.addAttribute("paginaActiva", "galeria");
        return "galeria";
    }
}
