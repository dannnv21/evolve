package com.evolve.movil.datos.api.modelo;

/** Cuerpo de POST /auth/forgot-password. */
public class PeticionEmail {

    public final String email;

    public PeticionEmail(String email) {
        this.email = email;
    }
}
