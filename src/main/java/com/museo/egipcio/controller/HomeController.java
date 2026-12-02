package com.museo.egipcio.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.museo.egipcio.service.HomeService;

@Controller
public class HomeController {

    private final HomeService homeService;

    public HomeController(HomeService homeService) {
        this.homeService = homeService;
    }

    @GetMapping("/")
    public String mostrarHome(Model model) {
        model.addAttribute("exposicionesTemporales", homeService.obtenerExposicionesTemporales());
        model.addAttribute("exposicionesPermanentes", homeService.obtenerExposicionesPermanentes());
        model.addAttribute("servicios", homeService.obtenerServicios());
        model.addAttribute("informacion", homeService.obtenerInformacion());
        model.addAttribute("paginaActiva", "inicio");
        return "index";
    }

    /** Autor, fuente y licencia de las fotografías tomadas de Wikimedia Commons. */
    @GetMapping("/creditos")
    public String mostrarCreditos() {
        return "creditos";
    }
}
