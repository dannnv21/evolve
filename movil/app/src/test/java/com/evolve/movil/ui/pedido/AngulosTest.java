package com.evolve.movil.ui.pedido;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import com.evolve.movil.R;
import com.evolve.movil.dominio.FotosVehiculo;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

/** RF-07: el código del ángulo no se traduce, pero cada uno tiene su texto distinto. */
public class AngulosTest {

    @Test
    public void everyApiAngleHasItsOwnLabel() {
        Set<Integer> labels = new HashSet<>();
        for (String angle : FotosVehiculo.ANGLES) {
            int label = Angulos.label(angle);
            assertNotEquals(angle, 0, label);
            labels.add(label);
        }
        assertEquals(FotosVehiculo.ANGLES.size(), labels.size());
        assertEquals(R.string.angulo_lateral_izq, Angulos.label("lateral_izq"));
    }
}
