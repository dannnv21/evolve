package com.evolve.movil.datos.api.modelo;

import java.util.List;

/** Listados de la API: {"data": [...], "total": n, "page": n}. */
public class Pagina<T> {

    public List<T> data;
    public int total;
    public int page;
}
