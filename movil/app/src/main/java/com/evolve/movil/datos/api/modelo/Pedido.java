package com.evolve.movil.datos.api.modelo;

import java.util.List;

/** Pedido tal como lo devuelve GET /orders (resumen). El estado es el código de la API, sin traducir. */
public class Pedido {

    public int id;
    public String codigo;
    public String estado;
    public int progreso;
    public Vehiculo vehiculo;
    public List<Modificacion> modificaciones;

    /** Modificación pedida: tipo es el código; nombre y detalle se muestran tal cual. */
    public static class Modificacion {
        public String tipo;
        public String nombre;
        public String detalle;
    }
}
