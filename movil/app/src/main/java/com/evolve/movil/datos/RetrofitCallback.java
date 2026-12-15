package com.evolve.movil.datos;

import androidx.annotation.NonNull;

import com.evolve.movil.datos.api.ErroresApi;

import retrofit2.Call;
import retrofit2.Response;

/** Pasa la respuesta de Retrofit a un {@link Resultado}. Lo usan todos los repositorios. */
public final class RetrofitCallback<T> implements retrofit2.Callback<T> {

    private final Resultado.Callback<T> callback;

    public RetrofitCallback(Resultado.Callback<T> callback) {
        this.callback = callback;
    }

    @Override
    public void onResponse(@NonNull Call<T> call, @NonNull Response<T> response) {
        if (response.isSuccessful()) {
            callback.onResult(Resultado.ok(response.body()));
        } else {
            callback.onResult(Resultado.error(ErroresApi.read(response)));
        }
    }

    @Override
    public void onFailure(@NonNull Call<T> call, @NonNull Throwable error) {
        callback.onResult(Resultado.sinConexion());
    }
}
