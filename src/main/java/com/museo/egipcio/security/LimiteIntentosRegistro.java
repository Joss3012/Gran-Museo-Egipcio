package com.museo.egipcio.security;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Frena que alguien pruebe correos en masa en POST /registro para averiguar
 * cuáles están registrados (ventanas deslizantes en memoria):
 *
 * 1. Límite por origen: cada IP (IPv6 agrupada por su prefijo /64) tiene un
 *    número máximo de envíos por ventana.
 * 2. Presupuesto global de coincidencias: solo cuentan los envíos que dan con
 *    un correo ya registrado. Al agotarse, el registro sigue funcionando para
 *    todos, pero el formulario deja de revelar si un correo existe. Así un
 *    atacante no puede bloquear el registro de los demás.
 *
 * La tabla de orígenes se purga y tiene un tamaño máximo. El estado se
 * reinicia con la aplicación; basta para un único servidor.
 */
@Component
public class LimiteIntentosRegistro {

    private static final Logger LOG = LoggerFactory.getLogger(LimiteIntentosRegistro.class);
    static final int MAX_ORIGENES = 10_000;

    private final int maximoPorOrigen;
    private final int maximoCoincidenciasGlobales;
    private final Duration ventana;
    private final Clock reloj;
    private final Map<String, Deque<Instant>> intentosPorOrigen = new ConcurrentHashMap<>();
    private final Deque<Instant> coincidenciasGlobales = new ArrayDeque<>();
    private boolean avisoEmitido;

    @Autowired
    public LimiteIntentosRegistro(
            @Value("${museo.registro.max-intentos:10}") int maximoPorOrigen,
            @Value("${museo.registro.max-coincidencias-global:50}") int maximoCoincidenciasGlobales,
            @Value("${museo.registro.ventana:1h}") Duration ventana) {
        this(maximoPorOrigen, maximoCoincidenciasGlobales, ventana, Clock.systemUTC());
    }

    LimiteIntentosRegistro(int maximoPorOrigen, int maximoCoincidenciasGlobales, Duration ventana, Clock reloj) {
        this.maximoPorOrigen = maximoPorOrigen;
        this.maximoCoincidenciasGlobales = maximoCoincidenciasGlobales;
        this.ventana = ventana;
        this.reloj = reloj;
    }

    /** Registra el envío y devuelve false si su origen superó el límite de la ventana. */
    /**
     * Un único bloqueo para todo el método: comprobar, anotar y purgar ocurren
     * juntos, sin condiciones de carrera. Suficiente para el tráfico del registro.
     */
    public synchronized boolean permitirIntento(String ip) {
        Instant ahora = reloj.instant();
        Instant limite = ahora.minus(ventana);
        String clave = claveDeOrigen(ip);

        if (intentosPorOrigen.size() >= MAX_ORIGENES && !intentosPorOrigen.containsKey(clave)) {
            // Solo se eliminan orígenes cuya ventana ya venció: nunca se reinicia un contador activo.
            intentosPorOrigen.values().forEach(intentos -> descartarAntiguos(intentos, limite));
            intentosPorOrigen.values().removeIf(Deque::isEmpty);
            if (intentosPorOrigen.size() >= MAX_ORIGENES) {
                return false; // 10.000 orígenes activos a la vez: se rechaza por precaución.
            }
        }

        Deque<Instant> intentos = intentosPorOrigen.computeIfAbsent(clave, c -> new ArrayDeque<>());
        descartarAntiguos(intentos, limite);
        if (intentos.size() >= maximoPorOrigen) {
            return false;
        }
        intentos.addLast(ahora);
        return true;
    }

    /**
     * Anota un envío que dio con un correo ya registrado y devuelve true si
     * todavía se puede informar de ello. Si el presupuesto global se agotó,
     * devuelve false y avisa a los operadores en el log.
     */
    public boolean permitirRevelarCorreoRegistrado() {
        Instant ahora = reloj.instant();
        synchronized (coincidenciasGlobales) {
            descartarAntiguos(coincidenciasGlobales, ahora.minus(ventana));
            if (coincidenciasGlobales.size() >= maximoCoincidenciasGlobales) {
                if (!avisoEmitido) {
                    LOG.warn("Muchos registros con correos ya existentes: posible enumeración. "
                            + "El formulario ocultará temporalmente si un correo está registrado.");
                    avisoEmitido = true;
                }
                return false;
            }
            avisoEmitido = false;
            coincidenciasGlobales.addLast(ahora);
            return true;
        }
    }

    int origenesRegistrados() {
        return intentosPorOrigen.size();
    }

    /** IPv4 completa; IPv6 reducida a su prefijo /64. */
    static String claveDeOrigen(String ip) {
        if (ip == null || ip.isBlank()) {
            return "desconocido";
        }
        if (!ip.contains(":")) {
            return ip;
        }
        try {
            // La IP llega como literal (getRemoteAddr), así que no se realiza ninguna consulta DNS.
            byte[] bytes = InetAddress.getByName(ip).getAddress();
            if (bytes.length == 16) {
                return HexFormat.of().formatHex(bytes, 0, 8) + "::/64";
            }
            return InetAddress.getByAddress(bytes).getHostAddress();
        } catch (UnknownHostException excepcion) {
            return ip;
        }
    }

    private static void descartarAntiguos(Deque<Instant> intentos, Instant limite) {
        while (!intentos.isEmpty() && intentos.peekFirst().isBefore(limite)) {
            intentos.pollFirst();
        }
    }
}
