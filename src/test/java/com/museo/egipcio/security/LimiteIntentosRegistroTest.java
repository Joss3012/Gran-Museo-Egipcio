package com.museo.egipcio.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class LimiteIntentosRegistroTest {

    /** Reloj que la prueba puede adelantar a voluntad. */
    private static final class RelojManual extends Clock {
        private Instant ahora = Instant.parse("2026-11-30T12:00:00Z");

        void avanzar(Duration duracion) {
            ahora = ahora.plus(duracion);
        }

        @Override
        public Instant instant() {
            return ahora;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return this;
        }
    }

    @Test
    void bloqueaAlSuperarElMaximoYLiberaCuandoPasaLaVentana() {
        RelojManual reloj = new RelojManual();
        LimiteIntentosRegistro limite = new LimiteIntentosRegistro(3, 1000, Duration.ofHours(1), reloj);

        assertThat(limite.permitirIntento("10.0.0.1")).isTrue();
        assertThat(limite.permitirIntento("10.0.0.1")).isTrue();
        assertThat(limite.permitirIntento("10.0.0.1")).isTrue();
        assertThat(limite.permitirIntento("10.0.0.1")).isFalse();

        reloj.avanzar(Duration.ofMinutes(61));
        assertThat(limite.permitirIntento("10.0.0.1")).isTrue();
    }

    @Test
    void cadaIpv4TieneSuPropioContador() {
        LimiteIntentosRegistro limite = new LimiteIntentosRegistro(1, 1000, Duration.ofHours(1), new RelojManual());

        assertThat(limite.permitirIntento("10.0.0.1")).isTrue();
        assertThat(limite.permitirIntento("10.0.0.1")).isFalse();
        assertThat(limite.permitirIntento("10.0.0.2")).isTrue();
    }

    @Test
    void lasDireccionesIpv6DelMismoPrefijo64CompartenContador() {
        LimiteIntentosRegistro limite = new LimiteIntentosRegistro(2, 1000, Duration.ofHours(1), new RelojManual());

        assertThat(limite.permitirIntento("2001:db8:1:2::1")).isTrue();
        assertThat(limite.permitirIntento("2001:db8:1:2:ffff::99")).isTrue();
        assertThat(limite.permitirIntento("2001:db8:1:2:abcd::7")).isFalse();
        assertThat(limite.permitirIntento("2001:db8:1:3::1")).isTrue();
    }

    @Test
    void agotarElPresupuestoDeCoincidenciasNoBloqueaElRegistroDeLosDemas() {
        LimiteIntentosRegistro limite = new LimiteIntentosRegistro(10, 2, Duration.ofHours(1), new RelojManual());

        assertThat(limite.permitirRevelarCorreoRegistrado()).isTrue();
        assertThat(limite.permitirRevelarCorreoRegistrado()).isTrue();
        // Presupuesto agotado: se deja de revelar si el correo existe...
        assertThat(limite.permitirRevelarCorreoRegistrado()).isFalse();
        // ...pero cualquier otra IP puede seguir registrándose con normalidad.
        assertThat(limite.permitirIntento("10.0.0.50")).isTrue();
        assertThat(limite.permitirIntento("10.0.0.51")).isTrue();
    }

    @Test
    void elPresupuestoDeCoincidenciasSeRecuperaAlPasarLaVentana() {
        RelojManual reloj = new RelojManual();
        LimiteIntentosRegistro limite = new LimiteIntentosRegistro(10, 1, Duration.ofHours(1), reloj);

        assertThat(limite.permitirRevelarCorreoRegistrado()).isTrue();
        assertThat(limite.permitirRevelarCorreoRegistrado()).isFalse();
        reloj.avanzar(Duration.ofMinutes(61));
        assertThat(limite.permitirRevelarCorreoRegistrado()).isTrue();
    }

    @Test
    void laTablaNoCreceSinLimiteYSePurganLosOrigenesVencidos() {
        RelojManual reloj = new RelojManual();
        LimiteIntentosRegistro limite = new LimiteIntentosRegistro(10, Integer.MAX_VALUE, Duration.ofHours(1), reloj);

        for (int i = 0; i < LimiteIntentosRegistro.MAX_ORIGENES; i++) {
            limite.permitirIntento("10." + (i >> 16 & 255) + "." + (i >> 8 & 255) + "." + (i & 255));
        }
        assertThat(limite.origenesRegistrados()).isEqualTo(LimiteIntentosRegistro.MAX_ORIGENES);
        // Tabla llena de orígenes activos: el nuevo se rechaza y ningún contador activo se reinicia.
        assertThat(limite.permitirIntento("192.168.0.1")).isFalse();

        reloj.avanzar(Duration.ofMinutes(61));
        assertThat(limite.permitirIntento("192.168.0.1")).isTrue();
        assertThat(limite.origenesRegistrados()).isEqualTo(1);
    }
}
