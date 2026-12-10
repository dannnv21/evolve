package com.evolve.movil.dominio;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

/** Fechas que manda la API: hora local del taller, sin zona (por ejemplo 2026-12-14T19:06:17). */
public final class FechaApi {

    private FechaApi() {
    }

    /**
     * Milisegundos de la fecha en la zona del móvil, sin pasar de {@code now}: si los relojes del
     * servidor y del móvil no cuadran, un aviso nunca sale «dentro de 5 minutos». -1 si no se entiende.
     */
    public static long toMillis(String apiDate, ZoneId zone, long now) {
        if (apiDate == null) {
            return -1;
        }
        try {
            long millis = LocalDateTime.parse(apiDate).atZone(zone).toInstant().toEpochMilli();
            return Math.min(millis, now);
        } catch (DateTimeParseException error) {
            return -1;
        }
    }
}
