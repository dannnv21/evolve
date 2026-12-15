package com.evolve.movil.datos.api.modelo;

import java.util.List;

/** Vehículo dentro de un pedido y en GET /vehicles/{id} (este último trae además las fotos). */
public class Vehiculo {

    public int id;
    public String marca;
    public String modelo;
    public String variante;
    public Integer anio;
    public String matricula;
    public List<Foto> fotos;

    /** Foto activa de un ángulo del coche. La URL va firmada y caduca: no se guarda. */
    public static class Foto {
        public int id;
        public String angulo;
        public String url;
    }
}
