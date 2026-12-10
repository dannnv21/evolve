package com.evolve.movil.datos.api.modelo;

import com.google.gson.annotations.SerializedName;

import java.math.BigDecimal;

/** Servicio del catálogo (GET /services). */
public class Servicio {

    public int id;
    public String nombre;
    public String descripcion;

    @SerializedName("tipo_modificacion")
    public String tipoModificacion;

    @SerializedName("precio_base")
    public BigDecimal precioBase;

    @SerializedName("horas_estimadas")
    public double horasEstimadas;
}
