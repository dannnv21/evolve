package com.evolve.movil.datos.api.modelo;

import com.google.gson.annotations.SerializedName;

/** Cuerpo de POST /auth/register. El teléfono no se pide al registrarse (spec 001, sección 11). */
public class PeticionRegistro {

    public final String nombre;
    public final String apellidos;
    public final String email;
    public final String password;

    @SerializedName("password_repetida")
    public final String passwordRepetida;

    public PeticionRegistro(String nombre, String apellidos, String email, String password, String passwordRepetida) {
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.email = email;
        this.password = password;
        this.passwordRepetida = passwordRepetida;
    }
}
