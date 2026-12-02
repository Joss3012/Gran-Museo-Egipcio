package com.museo.egipcio.controller;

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

import com.museo.egipcio.dto.CrearUsuarioDTO;
import com.museo.egipcio.dto.EditarUsuarioDTO;
import com.museo.egipcio.dto.FiltroUsuariosDTO;
import com.museo.egipcio.dto.UsuarioListadoDTO;
import com.museo.egipcio.security.SesionesUsuario;
import com.museo.egipcio.service.AdminService;
import com.museo.egipcio.service.ReglaNegocioException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * CRUD de usuarios del administrador. "Eliminar" es bloquear (eliminación lógica).
 * Tras bloquear, cambiar el rol o el correo, se cierran las sesiones del usuario
 * afectado; se hace DESPUÉS de que el servicio confirmó la transacción.
 */
@Controller
@RequestMapping("/admin/usuarios")
public class AdminUsuarioController {

    private final AdminService adminService;
    private final SesionesUsuario sesionesUsuario;

    public AdminUsuarioController(AdminService adminService, SesionesUsuario sesionesUsuario) {
        this.adminService = adminService;
        this.sesionesUsuario = sesionesUsuario;
    }

    @InitBinder("filtro")
    void camposFiltro(WebDataBinder binder) {
        binder.setAllowedFields("texto", "rol", "estado", "desde", "hasta", "pagina");
    }

    @InitBinder("nuevo")
    void camposNuevo(WebDataBinder binder) {
        binder.setAllowedFields("nombres", "apellidos", "correo", "password", "confirmarPassword", "rolId", "passwordAdmin");
    }

    @InitBinder("edicion")
    void camposEdicion(WebDataBinder binder) {
        binder.setAllowedFields("nombres", "apellidos", "correo", "rolId", "passwordAdmin");
    }

    @GetMapping
    public String listado(@ModelAttribute("filtro") FiltroUsuariosDTO filtro, BindingResult errores,
            Authentication auth, Model model) {
        adminService.adminActivo(auth.getName());
        String error = errores.hasErrors() ? "Revisa el formato de las fechas." : adminService.validarFiltro(filtro);
        if (error == null) {
            model.addAttribute("pagina", adminService.buscarUsuarios(filtro));
        }
        model.addAttribute("errorFiltro", error);
        model.addAttribute("seccion", "usuarios");
        return "admin/usuarios/listado";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("nuevo", new CrearUsuarioDTO());
        return formularioNuevo(model);
    }

    @PostMapping
    public String crear(@Valid @ModelAttribute("nuevo") CrearUsuarioDTO datos, BindingResult errores,
            Authentication auth, HttpServletRequest request, Model model, RedirectAttributes redireccion) {
        if (!errores.hasFieldErrors("password") && !datos.passwordDentroDelLimite()) {
            errores.rejectValue("password", "limite", "La contraseña es demasiado larga");
        }
        if (!errores.hasFieldErrors("confirmarPassword") && !datos.passwordsCoinciden()) {
            errores.rejectValue("confirmarPassword", "coincidencia", "Las contraseñas no coinciden");
        }
        if (!errores.hasErrors()) {
            try {
                Long id = adminService.crearUsuario(datos, auth.getName(), request);
                redireccion.addFlashAttribute("exito", "Usuario creado.");
                return "redirect:/admin/usuarios/" + id;
            } catch (ReglaNegocioException excepcion) {
                errores.reject("regla", excepcion.getMessage());
            }
        }
        return formularioNuevo(model);
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Authentication auth, Model model) {
        adminService.adminActivo(auth.getName());
        model.addAttribute("usuario", adminService.usuario(id));
        model.addAttribute("seccion", "usuarios");
        return "admin/usuarios/detalle";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        UsuarioListadoDTO usuario = adminService.usuario(id);
        EditarUsuarioDTO edicion = new EditarUsuarioDTO();
        edicion.setNombres(usuario.nombres());
        edicion.setApellidos(usuario.apellidos());
        edicion.setCorreo(usuario.correo());
        edicion.setRolId(usuario.rolId());
        model.addAttribute("edicion", edicion);
        return formularioEdicion(model, usuario);
    }

    @PostMapping("/{id}/actualizar")
    public String actualizar(@PathVariable Long id, @Valid @ModelAttribute("edicion") EditarUsuarioDTO datos,
            BindingResult errores, Authentication auth, HttpServletRequest request, Model model,
            RedirectAttributes redireccion) {
        if (!errores.hasErrors()) {
            try {
                String correoACerrar = adminService.actualizarUsuario(id, datos, auth.getName(), request);
                if (correoACerrar != null) {
                    // Cambió el rol o el correo: sus sesiones abiertas ya no son válidas.
                    sesionesUsuario.cerrarTodas(correoACerrar);
                }
                redireccion.addFlashAttribute("exito", correoACerrar != null
                        ? "Usuario actualizado. Sus sesiones abiertas se cerraron y deberá iniciar sesión de nuevo."
                        : "Usuario actualizado.");
                return "redirect:/admin/usuarios/" + id;
            } catch (ReglaNegocioException excepcion) {
                errores.reject("regla", excepcion.getMessage());
            }
        }
        return formularioEdicion(model, adminService.usuario(id));
    }

    @PostMapping("/{id}/bloquear")
    public String bloquear(@PathVariable Long id, Authentication auth, HttpServletRequest request,
            RedirectAttributes redireccion) {
        try {
            String correo = adminService.bloquear(id, auth.getName(), request);
            sesionesUsuario.cerrarTodas(correo);
            redireccion.addFlashAttribute("exito", "Usuario bloqueado. Sus sesiones abiertas se cerraron.");
        } catch (ReglaNegocioException excepcion) {
            redireccion.addFlashAttribute("error", excepcion.getMessage());
        }
        return "redirect:/admin/usuarios/" + id;
    }

    @PostMapping("/{id}/desbloquear")
    public String desbloquear(@PathVariable Long id, Authentication auth, HttpServletRequest request,
            RedirectAttributes redireccion) {
        try {
            adminService.desbloquear(id, auth.getName(), request);
            redireccion.addFlashAttribute("exito", "Usuario desbloqueado. Podrá iniciar sesión de nuevo.");
        } catch (ReglaNegocioException excepcion) {
            redireccion.addFlashAttribute("error", excepcion.getMessage());
        }
        return "redirect:/admin/usuarios/" + id;
    }

    private String formularioNuevo(Model model) {
        model.addAttribute("roles", adminService.roles());
        model.addAttribute("seccion", "usuarios");
        return "admin/usuarios/formulario";
    }

    private String formularioEdicion(Model model, UsuarioListadoDTO usuario) {
        model.addAttribute("usuario", usuario);
        model.addAttribute("roles", adminService.roles());
        model.addAttribute("seccion", "usuarios");
        return "admin/usuarios/editar";
    }
}
