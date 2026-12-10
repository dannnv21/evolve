package com.evolve.movil.datos.api.modelo;

/** Respuesta de POST /orders/{id}/submit: el pedido ya está `solicitado`. */
public class PedidoEnviado {

    public int id;
    public String codigo;
    public String estado;
}
