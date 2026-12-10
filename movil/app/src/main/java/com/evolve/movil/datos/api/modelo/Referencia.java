package com.evolve.movil.datos.api.modelo;

import com.google.gson.annotations.SerializedName;

/** Foto de referencia de un tipo de modificación (RF-08). */
public class Referencia {

    public int id;

    @SerializedName("tipo_modificacion")
    public String tipoModificacion;

    public String url;
}
