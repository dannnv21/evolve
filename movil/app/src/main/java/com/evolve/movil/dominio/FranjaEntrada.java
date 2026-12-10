package com.evolve.movil.dominio;

import java.time.LocalDate;

/**
 * Franja en la que el cliente deja el coche (RF-09, RF-10). Se manda a la API como fecha y hora locales
 * del taller, «2026-12-15T09:00:00», que es como la API las da y las guarda.
 */
public final class FranjaEntrada {

    private static final String SECONDS = ":00";

    public final String inicio;
    public final String fin;

    private FranjaEntrada(String inicio, String fin) {
        this.inicio = inicio;
        this.fin = fin;
    }

    /** start y end como los da /availability/slots: «09:00». */
    public static FranjaEntrada of(LocalDate day, String start, String end) {
        return new FranjaEntrada(day + "T" + start + SECONDS, day + "T" + end + SECONDS);
    }

    public LocalDate date() {
        return LocalDate.parse(inicio.substring(0, inicio.indexOf('T')));
    }

    /** «09:00» */
    public String startTime() {
        return inicio.substring(inicio.indexOf('T') + 1, inicio.length() - SECONDS.length());
    }
}
