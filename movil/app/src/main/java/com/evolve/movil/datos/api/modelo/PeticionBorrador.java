package com.evolve.movil.datos.api.modelo;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Cuerpo de PATCH /orders/{id} en el paso 3: modificaciones elegidas y descripción libre. */
public class PeticionBorrador {

    public final List<Modificacion> modificaciones;

    @SerializedName("descripcion_cliente")
    public final String descripcionCliente;

    public PeticionBorrador(List<Modificacion> modificaciones, String descripcionCliente) {
        this.modificaciones = modificaciones;
        this.descripcionCliente = descripcionCliente;
    }

    /** Un tipo elegido y su detalle opcional (null no se manda). */
    public static class Modificacion {

        public final String tipo;
        public final String detalle;

        public Modificacion(String tipo, String detalle) {
            this.tipo = tipo;
            this.detalle = detalle;
        }
    }
}
