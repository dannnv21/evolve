package com.evolve.movil.dominio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;

import com.evolve.movil.R;

import org.junit.Test;

/** RF-12 y plan, sección 5: todos los estados de la API tienen etiqueta y tono propios. */
public class EstadoPedidoUiTest {

    @Test
    public void everyApiStateHasItsOwnLabelAndTone() {
        for (String state : EstadoPedidoUi.STATES) {
            assertNotEquals("Sin etiqueta: " + state, R.string.estado_desconocido, EstadoPedidoUi.label(state));
            assertNotNull("Sin tono: " + state, EstadoPedidoUi.tone(state));
        }
    }

    @Test
    public void statesGroupedLikeTheDesign() {
        assertEquals(R.string.estado_pendiente, EstadoPedidoUi.label("aceptado"));
        assertEquals(R.string.estado_pendiente, EstadoPedidoUi.label("programado"));
        assertEquals(EstadoPedidoUi.Tono.QUOTE, EstadoPedidoUi.tone("solicitado"));
        assertEquals(EstadoPedidoUi.Tono.QUOTE, EstadoPedidoUi.tone("presupuestado"));
        assertEquals(EstadoPedidoUi.Tono.WORKING, EstadoPedidoUi.tone("esperando_piezas"));
        assertEquals(EstadoPedidoUi.Tono.READY, EstadoPedidoUi.tone("listo"));
        assertEquals(EstadoPedidoUi.Tono.DONE, EstadoPedidoUi.tone("entregado"));
        assertEquals(EstadoPedidoUi.Tono.DANGER, EstadoPedidoUi.tone("rechazado"));
        assertEquals(EstadoPedidoUi.Tono.DANGER, EstadoPedidoUi.tone("cancelado"));
    }

    @Test
    public void unknownStateDoesNotBreakTheScreen() {
        assertEquals(R.string.estado_desconocido, EstadoPedidoUi.label("nuevo_estado"));
        assertEquals(R.string.estado_desconocido, EstadoPedidoUi.label(null));
        assertEquals(EstadoPedidoUi.Tono.DONE, EstadoPedidoUi.tone(null));
    }
}
