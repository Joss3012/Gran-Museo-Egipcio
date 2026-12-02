package com.museo.egipcio.controller;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.museo.egipcio.dto.EntradaSeleccionadaDTO;
import com.museo.egipcio.dto.HorarioDisponibleDTO;
import com.museo.egipcio.dto.SolicitudCompraDTO;
import com.museo.egipcio.security.DestinoTrasLogin;
import com.museo.egipcio.security.UsuarioAutenticado;
import com.museo.egipcio.service.CompraService;
import com.museo.egipcio.service.HorarioVisitaService;

import jakarta.servlet.http.HttpSession;

/** Página pública de tickets y consultas públicas de disponibilidad. */
@Controller
public class TicketController {

    static final String BORRADOR_SESION = "borradorTickets";

    private final CompraService compraService;
    private final HorarioVisitaService horarioVisitaService;

    public TicketController(CompraService compraService, HorarioVisitaService horarioVisitaService) {
        this.compraService = compraService;
        this.horarioVisitaService = horarioVisitaService;
    }

    @GetMapping({ "/tickets", "/tickets/" })
    public String mostrarTickets(Authentication autenticacion, HttpSession sesion, Model model) {
        model.addAttribute("tiposEntrada", compraService.tiposDeEntradaActivos());
        model.addAttribute("maximoEntradas", compraService.getMaximoEntradas());
        model.addAttribute("hoy", horarioVisitaService.hoy());
        model.addAttribute("ultimoDia", horarioVisitaService.ultimoDiaDisponible());
        model.addAttribute("paginaActiva", "tickets");

        if (autenticacion != null && autenticacion.getPrincipal() instanceof UsuarioAutenticado usuario
                && autenticacion.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CLIENTE"))) {
            model.addAttribute("tokenOperacion", TokensOperacion.emitir(sesion, TokensOperacion.COMPRAS));
            model.addAttribute("nombreCliente", usuario.getNombreCompleto());
            model.addAttribute("correoCliente", usuario.getUsername());
            // Selección guardada antes de iniciar sesión: se entrega una sola vez.
            Object borrador = sesion.getAttribute(BORRADOR_SESION);
            sesion.removeAttribute(BORRADOR_SESION);
            if (borrador instanceof BorradorTickets b) {
                model.addAttribute("borrador", b);
            }
        }
        return "tickets/index";
    }

    /**
     * Guarda en la sesión la selección de un invitado y lo envía al login.
     * Solo se guardan números ya validados; la compra se revalida al confirmar.
     */
    @PostMapping("/tickets/borrador")
    public String guardarBorrador(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam Long horarioId,
            @ModelAttribute("borrador") SolicitudCompraDTO seleccion,
            HttpSession sesion) {
        Map<Long, Integer> cantidades = new LinkedHashMap<>();
        for (EntradaSeleccionadaDTO entrada : seleccion.getEntradas()) {
            if (entrada.getTipoEntradaId() != null && entrada.getCantidad() != null
                    && entrada.getCantidad() > 0 && entrada.getCantidad() <= compraService.getMaximoEntradas()
                    && cantidades.size() < 20) {
                cantidades.put(entrada.getTipoEntradaId(), entrada.getCantidad());
            }
        }
        sesion.setAttribute(BORRADOR_SESION, new BorradorTickets(fecha.toString(), horarioId,
                cantidades.entrySet().stream().map(e -> e.getKey() + ":" + e.getValue())
                        .collect(Collectors.joining(","))));
        DestinoTrasLogin.guardar(sesion, "/tickets");
        return "redirect:/login?continuar";
    }

    /** Selección preliminar de un invitado (serializable para la sesión). */
    public record BorradorTickets(String fecha, Long horarioId, String cantidades) implements Serializable {
    }

    @GetMapping("/api/tickets/horarios")
    @ResponseBody
    public List<HorarioDisponibleDTO> horarios(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return horarioVisitaService.horariosDe(fecha);
    }

    @GetMapping("/api/tickets/fechas")
    @ResponseBody
    public ResponseEntity<List<LocalDate>> fechas() {
        return ResponseEntity.ok(horarioVisitaService.fechasDisponibles());
    }
}
