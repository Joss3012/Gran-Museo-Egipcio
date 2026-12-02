package com.museo.egipcio.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Reglas académicas de reserva en un único lugar (configurables en
 * application.properties): horizonte, duración mínima y máxima en horas.
 * Los bloques son de una hora y las reservas empiezan y terminan en punto.
 */
@Component
public class ReglasReserva {

    private final int horizonteDias;
    private final int duracionMinimaHoras;
    private final int duracionMaximaHoras;

    public ReglasReserva(
            @Value("${museo.reservas.horizonte-dias:90}") int horizonteDias,
            @Value("${museo.reservas.duracion-minima-horas:1}") int duracionMinimaHoras,
            @Value("${museo.reservas.duracion-maxima-horas:4}") int duracionMaximaHoras) {
        this.horizonteDias = horizonteDias;
        this.duracionMinimaHoras = duracionMinimaHoras;
        this.duracionMaximaHoras = duracionMaximaHoras;
    }

    public int getHorizonteDias() {
        return horizonteDias;
    }

    public int getDuracionMinimaHoras() {
        return duracionMinimaHoras;
    }

    public int getDuracionMaximaHoras() {
        return duracionMaximaHoras;
    }
}
