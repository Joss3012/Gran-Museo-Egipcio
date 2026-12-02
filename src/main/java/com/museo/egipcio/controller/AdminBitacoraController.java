package com.museo.egipcio.controller;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.museo.egipcio.dto.BitacoraFiltroDTO;
import com.museo.egipcio.model.AccionBitacora;
import com.museo.egipcio.model.ModuloAuditoria;
import com.museo.egipcio.model.ResultadoAuditoria;
import com.museo.egipcio.model.Usuario;
import com.museo.egipcio.service.AdminService;
import com.museo.egipcio.service.BitacoraService;
import com.museo.egipcio.service.ReglaNegocioException;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Consulta y exportación de la bitácora (solo ADMINISTRADOR por SecurityConfig).
 * No existen rutas para crear, editar ni borrar eventos: la bitácora es de solo lectura.
 */
@Controller
@RequestMapping("/admin/bitacora")
public class AdminBitacoraController {

    private static final DateTimeFormatter NOMBRE_ARCHIVO = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm");

    private final BitacoraService bitacoraService;
    private final AdminService adminService;

    public AdminBitacoraController(BitacoraService bitacoraService, AdminService adminService) {
        this.bitacoraService = bitacoraService;
        this.adminService = adminService;
    }

    @InitBinder("filtro")
    void camposFiltro(WebDataBinder binder) {
        binder.setAllowedFields("desde", "hasta", "usuario", "rol", "modulo", "accion", "ip", "resultado", "pagina", "tamanio");
    }

    @GetMapping
    public String index(@ModelAttribute("filtro") BitacoraFiltroDTO filtro, BindingResult errores, Authentication auth,
            Model model) {
        adminService.adminActivo(auth.getName());
        String error = errores.hasErrors() ? "Revisa el formato de las fechas." : bitacoraService.validar(filtro);
        if (error == null) {
            model.addAttribute("pagina", bitacoraService.buscar(filtro));
        }
        model.addAttribute("errorFiltro", error);
        model.addAttribute("indicadores", bitacoraService.indicadores());
        model.addAttribute("modulos", ModuloAuditoria.values());
        model.addAttribute("acciones", AccionBitacora.values());
        model.addAttribute("resultados", ResultadoAuditoria.values());
        model.addAttribute("zona", bitacoraService.getZonaAuditoria().getId());
        model.addAttribute("limiteExportacion", bitacoraService.getLimiteExportacion());
        model.addAttribute("seccion", "bitacora");
        return "admin/bitacora/index";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Authentication auth, Model model) {
        adminService.adminActivo(auth.getName());
        model.addAttribute("evento", bitacoraService.detalle(id));
        model.addAttribute("zona", bitacoraService.getZonaAuditoria().getId());
        model.addAttribute("seccion", "bitacora");
        return "admin/bitacora/detalle";
    }

    /** Exportación CSV por POST (lleva token CSRF y queda registrada como BITACORA_EXPORTADA). */
    @PostMapping("/exportar")
    public Object exportar(@ModelAttribute("filtro") BitacoraFiltroDTO filtro, BindingResult errores,
            Authentication auth, HttpServletRequest request, RedirectAttributes redireccion) {
        Usuario admin = adminService.adminActivo(auth.getName());
        String error = errores.hasErrors() ? "Revisa el formato de las fechas." : bitacoraService.validar(filtro);
        if (error == null) {
            try {
                String csv = bitacoraService.exportar(filtro, admin, request);
                String nombre = "bitacora-" + NOMBRE_ARCHIVO.format(LocalDateTime.now(bitacoraService.getZonaAuditoria())) + ".csv";
                return ResponseEntity.ok()
                        .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                        .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nombre).build().toString())
                        .cacheControl(CacheControl.noStore().cachePrivate())
                        .body(csv.getBytes(StandardCharsets.UTF_8));
            } catch (ReglaNegocioException excepcion) {
                error = excepcion.getMessage();
            }
        }
        redireccion.addFlashAttribute("error", error);
        return "redirect:/admin/bitacora";
    }
}
