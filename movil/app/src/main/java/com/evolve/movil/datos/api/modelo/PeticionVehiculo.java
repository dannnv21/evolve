package com.evolve.movil.datos.api.modelo;

/** Cuerpo de POST /vehicles. Un campo null no se manda (Gson los omite). */
public class PeticionVehiculo {

    public final String marca;
    public final String modelo;
    public final Integer anio;
    public final String matricula;

    public PeticionVehiculo(String marca, String modelo, Integer anio, String matricula) {
        this.marca = marca;
        this.modelo = modelo;
        this.anio = anio;
        this.matricula = matricula;
    }
}
