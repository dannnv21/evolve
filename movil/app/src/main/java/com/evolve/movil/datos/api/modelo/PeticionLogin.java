package com.evolve.movil.datos.api.modelo;

/** Cuerpo de POST /auth/login. */
public class PeticionLogin {

    public final String email;
    public final String password;

    public PeticionLogin(String email, String password) {
        this.email = email;
        this.password = password;
    }
}
