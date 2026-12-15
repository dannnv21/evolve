package com.evolve.movil.datos.api.modelo;

import com.google.gson.annotations.SerializedName;

/** Respuesta de POST /auth/login y POST /auth/refresh (este no trae refresh_token). */
public class RespuestaTokens {

    @SerializedName("access_token")
    public String accessToken;

    @SerializedName("refresh_token")
    public String refreshToken;

    @SerializedName("expires_in")
    public int expiresIn;
}
