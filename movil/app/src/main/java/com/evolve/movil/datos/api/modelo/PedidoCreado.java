package com.evolve.movil.datos.api.modelo;

import com.google.gson.annotations.SerializedName;

/** Respuesta de POST /orders: el borrador recién creado (RF-06). */
public class PedidoCreado {

    public int id;
    public String codigo;
    public String estado;

    @SerializedName("vehiculo_id")
    public int vehiculoId;
}
