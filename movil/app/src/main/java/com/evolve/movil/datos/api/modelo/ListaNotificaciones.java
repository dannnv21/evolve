package com.evolve.movil.datos.api.modelo;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Respuesta de GET /notifications: los avisos y cuántos hay sin leer. */
public class ListaNotificaciones {

    @SerializedName("no_leidas")
    public int noLeidas;

    public List<Notificacion> data;
}
