package com.museo.egipcio.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import com.museo.egipcio.service.HorarioVisitaService;

@Configuration
public class TicketsConfig {

    /**
     * Reloj en la zona horaria del museo (por defecto Africa/Cairo). Así "hoy" y
     * "hora ya pasada" no dependen de la zona del servidor institucional.
     */
    @Bean
    @ConditionalOnMissingBean
    public Clock relojMuseo(@Value("${museo.zona-horaria:Africa/Cairo}") String zona) {
        return Clock.system(ZoneId.of(zona));
    }

    /** Genera los horarios que falten para los próximos días (idempotente). Activado en dev. */
    @Bean
    @Order(3)
    @ConditionalOnProperty(name = "museo.horarios.generar-al-iniciar", havingValue = "true")
    public ApplicationRunner generarHorarios(HorarioVisitaService horarioVisitaService) {
        return argumentos -> horarioVisitaService.generarHorariosFuturos();
    }
}
