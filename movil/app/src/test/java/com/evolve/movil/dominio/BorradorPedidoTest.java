package com.evolve.movil.dominio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** RF-06: al continuar el paso 1 se crea el borrador, pero solo una vez por vehículo. */
public class BorradorPedidoTest {

    @Test
    public void withoutDraftOneMustBeCreated() {
        BorradorPedido draft = new BorradorPedido();
        assertNull(draft.getOrderId());
        assertTrue(draft.needsNewDraft(5));
    }

    @Test
    public void sameVehicleReusesTheDraft() {
        BorradorPedido draft = new BorradorPedido();
        draft.created(12, 5);
        assertFalse(draft.needsNewDraft(5));
        assertEquals(Integer.valueOf(12), draft.getOrderId());
        assertEquals(Integer.valueOf(5), draft.getVehicleId());
    }

    @Test
    public void otherVehicleNeedsANewDraft() {
        BorradorPedido draft = new BorradorPedido();
        draft.created(12, 5);
        assertTrue(draft.needsNewDraft(6));
    }
}
