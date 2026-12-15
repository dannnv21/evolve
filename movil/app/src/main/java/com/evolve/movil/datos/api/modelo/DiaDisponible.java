package com.evolve.movil.datos.api.modelo;

import com.google.gson.annotations.SerializedName;

/** Un día de GET /availability: si queda alguna franja libre para dejar el coche. */
public class DiaDisponible {

    /** «2026-12-15» */
    public String fecha;
    public boolean disponible;

    @SerializedName("plazas_libres")
    public int plazasLibres;
}
