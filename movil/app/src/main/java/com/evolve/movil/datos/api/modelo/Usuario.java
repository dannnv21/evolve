package com.evolve.movil.datos.api.modelo;

import com.google.gson.annotations.SerializedName;

/** Usuario que devuelven POST /auth/login y GET /auth/me. */
public class Usuario {

    public int id;
    public String rol;

    @SerializedName("nombre_usuario")
    public String nombreUsuario;

    public String nombre;
    public String apellidos;
    public String email;
    public String telefono;
}
