package com.museo.egipcio.security;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpSession;

/**
 * Prueba sencilla de que quien se registra es una persona: una suma cuya
 * respuesta solo conoce el servidor (en la sesión) y que sirve una sola vez.
 * Frena las altas automáticas en masa sin servicios externos ni dependencias.
 */
@Component
public class VerificacionHumana {

    static final String ATRIBUTO_SESION = "verificacionRegistro";
    private static final SecureRandom ALEATORIO = new SecureRandom();

    /** Genera una pregunta nueva, guarda su respuesta en la sesión y devuelve el texto. */
    public String generar(HttpSession sesion) {
        int a = 2 + ALEATORIO.nextInt(8);
        int b = 2 + ALEATORIO.nextInt(8);
        sesion.setAttribute(ATRIBUTO_SESION, a + b);
        return "¿Cuánto es " + a + " + " + b + "?";
    }

    /** Comprueba la respuesta y la invalida, acierte o no (un solo intento por pregunta). */
    public boolean comprobar(HttpSession sesion, String respuesta) {
        Object esperada = sesion.getAttribute(ATRIBUTO_SESION);
        sesion.removeAttribute(ATRIBUTO_SESION);
        if (!(esperada instanceof Integer valor) || respuesta == null) {
            return false;
        }
        return respuesta.strip().equals(String.valueOf(valor));
    }
}
