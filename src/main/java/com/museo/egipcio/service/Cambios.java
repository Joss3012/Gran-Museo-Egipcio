package com.museo.egipcio.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Anota qué campos cambiaron en una edición para escribir un detalle útil en la
 * bitácora. Ejemplo: "precio: 12.00 → 15.00; descripción".
 */
class Cambios {

    private final List<String> lista = new ArrayList<>();

    /** Campo corto (número, fecha, estado): guarda el valor anterior y el nuevo. */
    Cambios valor(String campo, Object antes, Object despues) {
        if (!Objects.equals(normalizar(antes), normalizar(despues))) {
            lista.add(campo + ": " + antes + " → " + despues);
        }
        return this;
    }

    /** Campo de texto largo: solo indica que cambió. */
    Cambios texto(String campo, String antes, String despues) {
        if (!Objects.equals(antes, despues)) {
            lista.add(campo);
        }
        return this;
    }

    String resumen() {
        return lista.isEmpty() ? "sin cambios" : String.join("; ", lista);
    }

    /** 12.0 y 12.00 se consideran iguales. */
    private static Object normalizar(Object valor) {
        return valor instanceof java.math.BigDecimal numero ? numero.stripTrailingZeros() : valor;
    }
}
