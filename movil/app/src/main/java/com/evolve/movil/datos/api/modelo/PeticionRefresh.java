package com.evolve.movil.datos.api.modelo;

import com.google.gson.annotations.SerializedName;

/** Cuerpo de POST /auth/refresh. */
public class PeticionRefresh {

    @SerializedName("refresh_token")
    public final String refreshToken;

    public PeticionRefresh(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
