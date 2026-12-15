package com.evolve.movil.dominio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.evolve.movil.datos.api.modelo.PeticionBorrador;

import org.junit.Test;

import java.util.List;

/** RF-08 y LC-01: varias modificaciones, un detalle opcional por tipo y al menos una para continuar. */
public class SeleccionModificacionesTest {

    @Test
    public void startsEmptyAndNeedsAtLeastOne() {
        SeleccionModificaciones selection = new SeleccionModificaciones();
        assertFalse(selection.hasAny());
        assertTrue(selection.request().isEmpty());
    }

    @Test
    public void toggleSelectsAndDeselects() {
        SeleccionModificaciones selection = new SeleccionModificaciones();
        assertTrue(selection.toggle("color"));
        assertTrue(selection.isSelected("color"));
        assertTrue(selection.hasAny());
        assertFalse(selection.toggle("color"));
        assertFalse(selection.isSelected("color"));
        assertFalse(selection.hasAny());
    }

    @Test
    public void requestKeepsOrderAndTrimsDetails() {
        SeleccionModificaciones selection = new SeleccionModificaciones();
        selection.toggle("llantas");
        selection.toggle("color");
        selection.setDetail("color", "  Rojo cereza ");
        selection.setDetail("llantas", "   ");

        List<PeticionBorrador.Modificacion> request = selection.request();

        assertEquals(2, request.size());
        assertEquals("llantas", request.get(0).tipo);
        assertNull("Un detalle vacío no se manda", request.get(0).detalle);
        assertEquals("color", request.get(1).tipo);
        assertEquals("Rojo cereza", request.get(1).detalle);
    }

    @Test
    public void deselectingForgetsTheDetail() {
        SeleccionModificaciones selection = new SeleccionModificaciones();
        selection.toggle("color");
        selection.setDetail("color", "Rojo");
        selection.toggle("color");
        selection.toggle("color");
        assertEquals("", selection.detail("color"));
    }

    @Test
    public void detailOfAnUnselectedTypeIsIgnored() {
        SeleccionModificaciones selection = new SeleccionModificaciones();
        selection.setDetail("vinilo", "Mate");
        assertFalse(selection.isSelected("vinilo"));
        assertTrue(selection.request().isEmpty());
    }
}
