package com.evolve.movil.dominio;

import static org.junit.Assert.assertEquals;

import com.evolve.movil.datos.api.modelo.Pedido;
import com.evolve.movil.datos.api.modelo.Vehiculo;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** Textos de la tarjeta del último pedido (RF-05). */
public class TextoPedidoTest {

    private static Pedido.Modificacion modification(String name, String detail) {
        Pedido.Modificacion modification = new Pedido.Modificacion();
        modification.nombre = name;
        modification.detalle = detail;
        return modification;
    }

    @Test
    public void vehicleJoinsBrandModelAndVariant() {
        Vehiculo vehicle = new Vehiculo();
        vehicle.marca = "BMW";
        vehicle.modelo = "M4";
        vehicle.variante = "Competition";
        assertEquals("BMW M4 Competition", TextoPedido.vehicle(vehicle));
        vehicle.variante = null;
        assertEquals("BMW M4", TextoPedido.vehicle(vehicle));
        assertEquals("", TextoPedido.vehicle(null));
    }

    @Test
    public void oneModificationShowsItsDetail() {
        assertEquals("Wrap completo · Rojo cereza",
                TextoPedido.modifications(Collections.singletonList(modification("Wrap completo", "Rojo cereza"))));
        assertEquals("Llantas",
                TextoPedido.modifications(Collections.singletonList(modification("Llantas", " "))));
    }

    @Test
    public void severalModificationsShowOnlyNames() {
        assertEquals("Wrap · Llantas", TextoPedido.modifications(
                Arrays.asList(modification("Wrap", "Rojo"), modification("Llantas", "19\""))));
        assertEquals("", TextoPedido.modifications(null));
    }

    @Test
    public void vehicleDetailIsYearAndPlate() {
        Vehiculo vehicle = new Vehiculo();
        vehicle.matricula = "8812HJT";
        assertEquals("8812HJT", TextoPedido.vehicleDetail(vehicle));
        vehicle.anio = 2014;
        assertEquals("2014 · 8812HJT", TextoPedido.vehicleDetail(vehicle));
    }
}
