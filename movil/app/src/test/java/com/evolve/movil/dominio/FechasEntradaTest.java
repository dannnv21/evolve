package com.evolve.movil.dominio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.evolve.movil.datos.api.modelo.DiaDisponible;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Set;

/** RF-09: se ofrecen los días con franjas libres desde mañana y durante 30 días. */
public class FechasEntradaTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 14);

    private static DiaDisponible day(String date, boolean free) {
        DiaDisponible day = new DiaDisponible();
        day.fecha = date;
        day.disponible = free;
        return day;
    }

    @Test
    public void rangeStartsTomorrowAndLasts30Days() {
        assertEquals(LocalDate.of(2026, 12, 15), FechasEntrada.from(TODAY));
        assertEquals(LocalDate.of(2027, 1, 13), FechasEntrada.to(TODAY));
    }

    @Test
    public void onlyDaysWithFreeSlotsCanBeChosen() {
        Set<LocalDate> days = FechasEntrada.selectable(Arrays.asList(day("2026-12-15", true),
                day("2026-12-19", false), day("2026-12-21", true)));
        assertEquals(2, days.size());
        assertTrue(days.contains(LocalDate.of(2026, 12, 15)));
        assertFalse(days.contains(LocalDate.of(2026, 12, 19)));
    }

    @Test
    public void slotIsSentAsLocalDateTime() {
        FranjaEntrada slot = FranjaEntrada.of(LocalDate.of(2026, 12, 15), "09:30", "10:00");
        assertEquals("2026-12-15T09:30:00", slot.inicio);
        assertEquals("2026-12-15T10:00:00", slot.fin);
        assertEquals(LocalDate.of(2026, 12, 15), slot.date());
        assertEquals("09:30", slot.startTime());
    }
}
