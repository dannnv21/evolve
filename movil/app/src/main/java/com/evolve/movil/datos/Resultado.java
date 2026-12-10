package com.evolve.movil.datos;

import com.evolve.movil.datos.api.modelo.ErrorApi;

/** Resultado de una llamada a la API: o el dato, o el error con su código (que nunca se traduce). */
public final class Resultado<T> {

    /** Código propio de la app para cuando no se llega al servidor. */
    public static final String SIN_CONEXION = "NETWORK";

    private final T data;
    private final ErrorApi error;

    private Resultado(T data, ErrorApi error) {
        this.data = data;
        this.error = error;
    }

    public static <T> Resultado<T> ok(T data) {
        return new Resultado<>(data, null);
    }

    public static <T> Resultado<T> error(ErrorApi error) {
        return new Resultado<>(null, error);
    }

    public static <T> Resultado<T> sinConexion() {
        ErrorApi error = new ErrorApi();
        error.code = SIN_CONEXION;
        return new Resultado<>(null, error);
    }

    public boolean isOk() {
        return error == null;
    }

    public T getData() {
        return data;
    }

    public ErrorApi getError() {
        return error;
    }

    /** Código del error, o null si ha ido bien. */
    public String getCode() {
        return error == null ? null : error.code;
    }

    /** Recibe el resultado. En la app llega en el hilo principal (Retrofit lo hace así en Android). */
    public interface Callback<T> {
        void onResult(Resultado<T> result);
    }
}
