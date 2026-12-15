package com.evolve.movil.datos.api.modelo;

import com.google.gson.annotations.SerializedName;

/** Cuerpo de POST /auth/reset-password. */
public class PeticionNuevaContrasena {

    public final String token;
    public final String password;

    @SerializedName("password_repetida")
    public final String passwordRepetida;

    public PeticionNuevaContrasena(String token, String password, String passwordRepetida) {
        this.token = token;
        this.password = password;
        this.passwordRepetida = passwordRepetida;
    }
}
