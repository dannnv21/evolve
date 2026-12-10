package com.evolve.movil.datos.api.modelo;

import com.google.gson.annotations.SerializedName;

/** Cuerpo de POST /orders: crea el borrador con el vehículo elegido. */
public class PeticionPedido {

    @SerializedName("vehiculo_id")
    public final int vehiculoId;

    public PeticionPedido(int vehiculoId) {
        this.vehiculoId = vehiculoId;
    }
}
