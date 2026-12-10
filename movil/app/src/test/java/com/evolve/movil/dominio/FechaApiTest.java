package com.evolve.movil.dominio;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;

/** Hora de los avisos (RF-18): fecha de la API sin zona, en la zona del móvil. */
public class FechaApiTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    @Test
    public void parsesApiDateInDeviceZone() {
        long expected = LocalDateTime.of(2026, 12, 14, 19, 6, 17).atZone(MADRID).toInstant().toEpochMilli();
        assertEquals(expected, FechaApi.toMillis("2026-12-14T19:06:17", MADRID, Long.MAX_VALUE));
    }

    @Test
    public void neverInTheFuture() {
        assertEquals(1000L, FechaApi.toMillis("2099-01-01T00:00:00", MADRID, 1000L));
    }

    @Test
    public void unreadableDate() {
        assertEquals(-1L, FechaApi.toMillis("ayer", MADRID, 1000L));
        assertEquals(-1L, FechaApi.toMillis(null, MADRID, 1000L));
    }
}
