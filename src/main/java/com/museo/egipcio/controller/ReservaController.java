package com.museo.egipcio.controller;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.museo.egipcio.dto.DisponibilidadSalaDTO;
import com.museo.egipcio.dto.SolicitudReservaDTO;
import com.museo.egipcio.model.TipoEvento;
import com.museo.egipcio.security.DestinoTrasLogin;
import com.museo.egipcio.security.UsuarioAutenticado;
import com.museo.egipcio.service.ReglasReserva;
import com.museo.egipcio.service.ReservaService;
import com.museo.egipcio.service.ReservaService.ReservaException;
import com.museo.egipcio.service.ReservaService.ReservaNoEncontradaException;
import com.museo.egipcio.service.SalaService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

/**
 * Reserva de salas: catálogo y disponibilidad públicos; solicitar exige
 * ROLE_CLIENTE (SecurityConfig protege /cliente/**). La lógica vive en los servicios.
 */
@Controller
public class ReservaController {

    static final String BORRADOR_SESION = "borradorReserva";

    private final SalaService salaService;
    private final ReservaService reservaService;
    private final ReglasReserva reglas;

    public ReservaController(SalaService salaService, ReservaService reservaService, ReglasReserva reglas) {
        this.salaService = salaService;
        this.reservaService = reservaService;
        this.reglas = reglas;
    }

    /** Solo se aceptan estos campos; usuario, estado, precio o total enviados se ignoran. */
    @InitBinder("solicitud")
    void limitarCampos(WebDataBinder binder) {
        binder.setAllowedFields("salaId", "fechaEvento", "horaInicio", "horaFin", "numeroAsistentes",
                "tipoEvento", "motivoEvento", "observaciones", "tokenOperacion", "totalEsperado");
    }

    @GetMapping({ "/reservas", "/reservas/" })
    public String mostrarReservas(Authentication autenticacion, HttpSession sesion, Model model) {
        model.addAttribute("salas", salaService.salasActivas());
        model.addAttribute("tiposEvento", TipoEvento.values());
        model.addAttribute("reglas", reglas);
        model.addAttribute("hoy", reservaService.hoy());
        model.addAttribute("ultimoDia", reservaService.ultimoDiaReservable());
        model.addAttribute("paginaActiva", "reservas");

        if (autenticacion != null && autenticacion.getPrincipal() instanceof UsuarioAutenticado usuario
                && autenticacion.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CLIENTE"))) {
            model.addAttribute("tokenOperacion", TokensOperacion.emitir(sesion, TokensOperacion.RESERVAS));
            model.addAttribute("nombreCliente", usuario.getNombreCompleto());
            model.addAttribute("correoCliente", usuario.getUsername());
            Object borrador = sesion.getAttribute(BORRADOR_SESION);
            sesion.removeAttribute(BORRADOR_SESION);
            if (borrador instanceof BorradorReserva b) {
                model.addAttribute("borrador", b);
            }
        }
        return "reservas/index";
    }

    @GetMapping("/api/reservas/disponibilidad")
    @ResponseBody
    public DisponibilidadSalaDTO disponibilidad(@RequestParam Long salaId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return reservaService.disponibilidad(salaId, fecha)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /** Total calculado por el servidor para mostrarlo antes de confirmar (informativo). */
    @GetMapping("/api/reservas/cotizacion")
    @ResponseBody
    public ResponseEntity<Map<String, BigDecimal>> cotizacion(@RequestParam Long salaId,
            @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime horaInicio,
            @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime horaFin) {
        return reservaService.cotizar(salaId, horaInicio, horaFin)
                .map(total -> ResponseEntity.ok(Map.of("total", total)))
                .orElse(ResponseEntity.badRequest().build());
    }

    /** Guarda la selección de un invitado en la sesión (sin textos libres) y lo envía al login. */
    @PostMapping("/reservas/borrador")
    public String guardarBorrador(@RequestParam(required = false) Long salaId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaEvento,
            @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime horaInicio,
            @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime horaFin,
            @RequestParam(required = false) Integer numeroAsistentes,
            @RequestParam(required = false) TipoEvento tipoEvento,
            HttpSession sesion) {
        if (salaId != null && fechaEvento != null) {
            sesion.setAttribute(BORRADOR_SESION, new BorradorReserva(salaId, fechaEvento.toString(),
                    horaInicio != null ? horaInicio.toString() : null, horaFin != null ? horaFin.toString() : null,
                    numeroAsistentes, tipoEvento != null ? tipoEvento.name() : null));
        }
        DestinoTrasLogin.guardar(sesion, "/reservas");
        return "redirect:/login?continuar";
    }

    @PostMapping("/cliente/reservas")
    public String solicitarReserva(
            @Valid @ModelAttribute("solicitud") SolicitudReservaDTO solicitud,
            BindingResult errores,
            Authentication autenticacion,
            HttpServletRequest request,
            HttpSession sesion,
            RedirectAttributes redireccion) {
        if (errores.hasErrors()) {
            return volverConError(redireccion, errores.getAllErrors().get(0).getDefaultMessage());
        }
        try {
            String codigo = reservaService.crearReserva(solicitud, autenticacion.getName(),
                    TokensOperacion.fueEmitido(sesion, TokensOperacion.RESERVAS, solicitud.getTokenOperacion()), request);
            TokensOperacion.consumir(sesion, TokensOperacion.RESERVAS, solicitud.getTokenOperacion());
            // Post/Redirect/Get: recargar el comprobante nunca vuelve a crear la reserva.
            return "redirect:/cliente/reservas/" + codigo;
        } catch (ReservaException excepcion) {
            return volverConError(redireccion, excepcion.getMessage());
        } catch (DataIntegrityViolationException excepcion) {
            return volverConError(redireccion, "No se pudo registrar la reserva. Revisa los datos y vuelve a intentarlo.");
        }
    }

    @GetMapping("/cliente/reservas/{codigo}")
    public String verComprobante(@PathVariable String codigo, Authentication autenticacion, Model model) {
        try {
            model.addAttribute("comprobante", reservaService.obtenerComprobante(codigo, autenticacion.getName()));
        } catch (ReservaNoEncontradaException excepcion) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("paginaActiva", "reservas");
        return "reservas/comprobante";
    }

    private static String volverConError(RedirectAttributes redireccion, String mensaje) {
        redireccion.addFlashAttribute("errorReserva", mensaje);
        return "redirect:/reservas";
    }

    /** Selección preliminar de un invitado (solo datos estructurados, sin textos libres). */
    public record BorradorReserva(Long salaId, String fechaEvento, String horaInicio, String horaFin,
            Integer numeroAsistentes, String tipoEvento) implements Serializable {
    }
}
