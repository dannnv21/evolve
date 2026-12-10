package com.evolve.movil.datos.api.modelo;

import com.evolve.movil.dominio.FranjaEntrada;
import com.google.gson.annotations.SerializedName;

/** Cuerpo de POST /orders/{id}/submit: la franja en la que el cliente deja el coche (RF-10). */
public class PeticionEnvio {

    @SerializedName("franja_entrada")
    public final FranjaEntrada franjaEntrada;

    /** Versión del Estudio IA elegida con «Usar en el pedido» (RF-25); null si no hay. */
    @SerializedName("version_aprobada_id")
    public final Integer versionAprobadaId;

    public PeticionEnvio(FranjaEntrada franjaEntrada) {
        this(franjaEntrada, null);
    }

    public PeticionEnvio(FranjaEntrada franjaEntrada, Integer versionAprobadaId) {
        this.franjaEntrada = franjaEntrada;
        this.versionAprobadaId = versionAprobadaId;
    }
}
