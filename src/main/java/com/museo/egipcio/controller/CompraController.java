package com.museo.egipcio.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.museo.egipcio.dto.SolicitudCompraDTO;
import com.museo.egipcio.service.CodigoQrService;
import com.museo.egipcio.service.CompraService;
import com.museo.egipcio.service.CompraService.CompraException;
import com.museo.egipcio.service.CompraService.CompraNoEncontradaException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

/**
 * Compras del cliente. SecurityConfig ya exige ROLE_CLIENTE en /cliente/**;
 * aquí se recibe la solicitud y se delega toda la lógica en CompraService.
 */
@Controller
public class CompraController {

    private final CompraService compraService;
    private final CodigoQrService codigoQrService;

    public CompraController(CompraService compraService, CodigoQrService codigoQrService) {
        this.compraService = compraService;
        this.codigoQrService = codigoQrService;
    }

    /** Solo se aceptan horario, token y entradas; usuario, estado, precios o total se ignoran. */
    @InitBinder("solicitud")
    void limitarCampos(WebDataBinder binder) {
        binder.setAllowedFields("horarioId", "tokenOperacion", "totalEsperado", "entradas*");
    }

    @PostMapping("/cliente/compras")
    public String confirmarCompra(
            @Valid @ModelAttribute("solicitud") SolicitudCompraDTO solicitud,
            BindingResult errores,
            Authentication autenticacion,
            HttpServletRequest request,
            HttpSession sesion,
            RedirectAttributes redireccion) {
        if (errores.hasErrors()) {
            return volverConError(redireccion, errores.getAllErrors().get(0).getDefaultMessage());
        }
        try {
            String codigo = compraService.crearCompra(solicitud, autenticacion.getName(),
                    TokensOperacion.fueEmitido(sesion, TokensOperacion.COMPRAS, solicitud.getTokenOperacion()), request);
            TokensOperacion.consumir(sesion, TokensOperacion.COMPRAS, solicitud.getTokenOperacion());
            // Post/Redirect/Get: recargar el comprobante nunca vuelve a crear la compra.
            return "redirect:/cliente/compras/" + codigo;
        } catch (CompraException excepcion) {
            return volverConError(redireccion, excepcion.getMessage());
        } catch (DataIntegrityViolationException excepcion) {
            return volverConError(redireccion, "No se pudo registrar la compra. Revisa tu selección y vuelve a intentarlo.");
        }
    }

    @GetMapping("/cliente/compras/{codigo}")
    public String verComprobante(@PathVariable String codigo, Authentication autenticacion, Model model) {
        try {
            model.addAttribute("comprobante", compraService.obtenerComprobante(codigo, autenticacion.getName()));
        } catch (CompraNoEncontradaException excepcion) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("paginaActiva", "tickets");
        return "tickets/comprobante";
    }

    @GetMapping("/cliente/compras/{codigo}/qr")
    public ResponseEntity<byte[]> qr(@PathVariable String codigo, Authentication autenticacion) {
        String propio;
        try {
            propio = compraService.codigoPropio(codigo, autenticacion.getName());
        } catch (CompraNoEncontradaException excepcion) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(codigoQrService.generarPng(propio));
    }

    private static String volverConError(RedirectAttributes redireccion, String mensaje) {
        redireccion.addFlashAttribute("errorCompra", mensaje);
        return "redirect:/tickets";
    }
}
