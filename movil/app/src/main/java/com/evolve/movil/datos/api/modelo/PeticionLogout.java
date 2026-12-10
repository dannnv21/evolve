package com.evolve.movil.datos.api.modelo;

import com.google.gson.annotations.SerializedName;

/** Cuerpo de POST /auth/logout: invalida el refresh token en el servidor. */
public class PeticionLogout {

    @SerializedName("refresh_token")
    public final String refreshToken;

    public PeticionLogout(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
