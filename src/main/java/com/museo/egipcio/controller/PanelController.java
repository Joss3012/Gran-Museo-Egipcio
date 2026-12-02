package com.museo.egipcio.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Página de acceso denegado (los paneles de cliente, empleado y administrador
 * tienen sus propios controladores).
 */
@Controller
public class PanelController {

    /** Destino interno del AccesoDenegadoHandler; acepta el método original de la petición. */
    @RequestMapping("/acceso-denegado")
    public String accesoDenegado(Model model) {
        model.addAttribute("paginaActiva", "");
        return "error/403";
    }
}
