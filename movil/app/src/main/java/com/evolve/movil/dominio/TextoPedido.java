package com.evolve.movil.dominio;

import com.evolve.movil.datos.api.modelo.Pedido;
import com.evolve.movil.datos.api.modelo.Vehiculo;

import java.util.ArrayList;
import java.util.List;

/** Textos de un pedido que salen de sus datos (no de strings.xml): nombre del coche y cambios. */
public final class TextoPedido {

    static final String SEPARATOR = " · ";

    private TextoPedido() {
    }

    /** «BMW M4 Competition»: marca, modelo y variante si la hay. */
    public static String vehicle(Vehiculo vehicle) {
        if (vehicle == null) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        for (String part : new String[]{vehicle.marca, vehicle.modelo, vehicle.variante}) {
            if (part != null && !part.trim().isEmpty()) {
                if (text.length() > 0) {
                    text.append(' ');
                }
                text.append(part.trim());
            }
        }
        return text.toString();
    }

    /** «2014 · 8812HJT»: año (si lo hay) y matrícula, para reconocer el coche en el paso 1. */
    public static String vehicleDetail(Vehiculo vehicle) {
        if (vehicle.anio == null) {
            return vehicle.matricula;
        }
        return vehicle.anio + SEPARATOR + vehicle.matricula;
    }

    /**
     * Con una modificación: «Wrap completo · Rojo cereza» (nombre y detalle).
     * Con varias: solo los nombres, «Wrap · Llantas · Iluminación».
     */
    public static String modifications(List<Pedido.Modificacion> modifications) {
        if (modifications == null || modifications.isEmpty()) {
            return "";
        }
        if (modifications.size() == 1) {
            Pedido.Modificacion only = modifications.get(0);
            if (only.detalle != null && !only.detalle.trim().isEmpty()) {
                return only.nombre + SEPARATOR + only.detalle.trim();
            }
            return only.nombre;
        }
        List<String> names = new ArrayList<>();
        for (Pedido.Modificacion modification : modifications) {
            names.add(modification.nombre);
        }
        return String.join(SEPARATOR, names);
    }
}
