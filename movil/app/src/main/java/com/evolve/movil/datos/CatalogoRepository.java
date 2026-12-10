package com.evolve.movil.datos;

import com.evolve.movil.datos.api.EvolveApi;
import com.evolve.movil.datos.api.modelo.Lista;
import com.evolve.movil.datos.api.modelo.TipoModificacion;

import java.util.ArrayList;
import java.util.List;

/** Catálogo de la API (RF-08). Los nombres llegan en el idioma de la app cuando la API los traduce (RF-I09). */
public class CatalogoRepository {

    private final EvolveApi api;

    public CatalogoRepository(EvolveApi api) {
        this.api = api;
    }

    public void modificationTypes(Resultado.Callback<List<TipoModificacion>> callback) {
        api.listModificationTypes().enqueue(new RetrofitCallback<>(unwrap(callback)));
    }

    /** De {"data": [...]} a la lista (vacía si no viene). */
    static <T> Resultado.Callback<Lista<T>> unwrap(Resultado.Callback<List<T>> callback) {
        return result -> {
            if (!result.isOk()) {
                callback.onResult(Resultado.error(result.getError()));
                return;
            }
            List<T> data = result.getData() == null ? null : result.getData().data;
            callback.onResult(Resultado.ok(data == null ? new ArrayList<>() : data));
        };
    }
}
