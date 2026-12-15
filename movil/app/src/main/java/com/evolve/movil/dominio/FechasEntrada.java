package com.evolve.movil.dominio;

import com.evolve.movil.datos.api.modelo.DiaDisponible;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Paso 4 (RF-09): días en los que se puede dejar el coche. Desde mañana (hoy la API no descarta las
 * franjas ya empezadas) y durante 30 días. Si un día tiene hueco lo decide la API.
 */
public final class FechasEntrada {

    public static final int DAYS = 30;

    private FechasEntrada() {
    }

    public static LocalDate from(LocalDate today) {
        return today.plusDays(1);
    }

    public static LocalDate to(LocalDate today) {
        return today.plusDays(DAYS);
    }

    public static Set<LocalDate> selectable(List<DiaDisponible> days) {
        Set<LocalDate> selectable = new HashSet<>();
        for (DiaDisponible day : days) {
            if (day.disponible) {
                selectable.add(LocalDate.parse(day.fecha));
            }
        }
        return selectable;
    }
}
