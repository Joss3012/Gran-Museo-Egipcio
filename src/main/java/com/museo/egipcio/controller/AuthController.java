package com.museo.egipcio.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.museo.egipcio.dto.RegistroUsuarioDTO;
import com.museo.egipcio.security.LimiteIntentosRegistro;
import com.museo.egipcio.security.PanelPorRol;
import com.museo.egipcio.security.VerificacionHumana;
import com.museo.egipcio.service.UsuarioService;
import com.museo.egipcio.service.UsuarioService.CorreoDuplicadoException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

/**
 * Muestra el login y gestiona el registro público.
 * El POST /login lo procesa Spring Security; aquí no se comparan contraseñas.
 */
@Controller
public class AuthController {

    private static final String VISTA_REGISTRO = "auth/registro";
    private static final String MENSAJE_CORREO_DUPLICADO = "Este correo ya tiene una cuenta. Inicia sesión o usa otro correo.";
    /** Se usa cuando hay indicios de enumeración: no confirma si el correo existe. */
    private static final String MENSAJE_CORREO_GENERICO = "No pudimos crear la cuenta con este correo. Si ya tienes una, inicia sesión.";

    private final UsuarioService usuarioService;
    private final LimiteIntentosRegistro limiteIntentos;
    private final VerificacionHumana verificacionHumana;

    public AuthController(UsuarioService usuarioService, LimiteIntentosRegistro limiteIntentos,
            VerificacionHumana verificacionHumana) {
        this.usuarioService = usuarioService;
        this.limiteIntentos = limiteIntentos;
        this.verificacionHumana = verificacionHumana;
    }

    /** Solo se aceptan los campos del DTO; cualquier parámetro extra (rol, bloqueado...) se ignora. */
    @InitBinder("registro")
    void limitarCampos(WebDataBinder binder) {
        binder.setAllowedFields("nombres", "apellidos", "correo", "password", "confirmarPassword", "respuestaVerificacion");
    }

    @GetMapping("/login")
    public String mostrarLogin(Authentication autenticacion, HttpServletRequest request, Model model) {
        if (estaAutenticado(autenticacion)) {
            return "redirect:" + PanelPorRol.ruta(autenticacion);
        }
        model.addAttribute("errorLogin", request.getParameter("error") != null);
        model.addAttribute("paginaActiva", "login");
        return "auth/login";
    }

    @GetMapping("/registro")
    public String mostrarRegistro(Authentication autenticacion, HttpSession sesion, Model model) {
        if (estaAutenticado(autenticacion)) {
            return "redirect:" + PanelPorRol.ruta(autenticacion);
        }
        model.addAttribute("registro", new RegistroUsuarioDTO());
        model.addAttribute("preguntaVerificacion", verificacionHumana.generar(sesion));
        model.addAttribute("paginaActiva", "registro");
        return VISTA_REGISTRO;
    }

    @PostMapping("/registro")
    public String registrar(
            @Valid @ModelAttribute("registro") RegistroUsuarioDTO registro,
            BindingResult errores,
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession sesion,
            Model model,
            RedirectAttributes redireccion) {
        model.addAttribute("paginaActiva", "registro");

        if (!limiteIntentos.permitirIntento(request.getRemoteAddr())) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            errores.reject("registro.limite",
                    "Demasiados intentos de registro desde tu conexión. Espera un momento e inténtalo de nuevo.");
            return volverAlFormulario(registro, sesion, model);
        }

        // La verificación va primero: sin superarla no se revela si un correo ya existe.
        boolean verificada = verificacionHumana.comprobar(sesion, registro.getRespuestaVerificacion());
        if (!verificada) {
            if (!errores.hasFieldErrors("respuestaVerificacion")) {
                errores.rejectValue("respuestaVerificacion", "verificacion.incorrecta",
                        "La respuesta de verificación no es correcta. Resuelve la nueva operación.");
            }
            return volverAlFormulario(registro, sesion, model);
        }

        // Validaciones entre campos que Bean Validation no cubre por sí sola.
        if (!registro.passwordDentroDelLimite()) {
            errores.rejectValue("password", "password.larga",
                    "La contraseña no puede superar los " + RegistroUsuarioDTO.MAX_BYTES_PASSWORD + " bytes");
        }
        if (!errores.hasFieldErrors("confirmarPassword") && !registro.passwordsCoinciden()) {
            errores.rejectValue("confirmarPassword", "password.distinta", "Las contraseñas no coinciden");
        }
        if (!errores.hasFieldErrors("correo") && usuarioService.existeCorreo(registro.getCorreo())) {
            rechazarCorreoRegistrado(errores);
        }
        if (errores.hasErrors()) {
            return volverAlFormulario(registro, sesion, model);
        }

        try {
            usuarioService.registrarCliente(registro, request);
        } catch (CorreoDuplicadoException | DataIntegrityViolationException excepcion) {
            // Registro simultáneo con el mismo correo: lo detecta la restricción UNIQUE.
            rechazarCorreoRegistrado(errores);
            return volverAlFormulario(registro, sesion, model);
        }

        redireccion.addAttribute("registrado", "");
        return "redirect:/login";
    }

    private void rechazarCorreoRegistrado(BindingResult errores) {
        String mensaje = limiteIntentos.permitirRevelarCorreoRegistrado()
                ? MENSAJE_CORREO_DUPLICADO
                : MENSAJE_CORREO_GENERICO;
        errores.rejectValue("correo", "correo.duplicado", mensaje);
    }

    // Las contraseñas nunca se vuelven a escribir en el HTML y cada intento recibe una pregunta nueva.
    private String volverAlFormulario(RegistroUsuarioDTO registro, HttpSession sesion, Model model) {
        registro.setPassword(null);
        registro.setConfirmarPassword(null);
        registro.setRespuestaVerificacion(null);
        model.addAttribute("preguntaVerificacion", verificacionHumana.generar(sesion));
        return VISTA_REGISTRO;
    }

    private static boolean estaAutenticado(Authentication autenticacion) {
        return autenticacion != null && autenticacion.isAuthenticated()
                && !(autenticacion instanceof AnonymousAuthenticationToken);
    }
}
