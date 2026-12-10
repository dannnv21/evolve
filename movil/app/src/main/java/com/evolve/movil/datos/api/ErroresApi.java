package com.evolve.movil.datos.api;

import com.evolve.movil.datos.api.modelo.ErrorApi;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import okhttp3.ResponseBody;
import retrofit2.Response;

/** Lee el cuerpo de error de la API ({"error": {...}}). */
public final class ErroresApi {

    private static final Gson GSON = new Gson();

    private ErroresApi() {
    }

    /** Devuelve el error de la respuesta, o uno con code = "HTTP_&lt;status&gt;" si no trae el formato común. */
    public static ErrorApi read(Response<?> response) {
        ErrorApi fallback = new ErrorApi();
        fallback.code = "HTTP_" + response.code();
        try (ResponseBody body = response.errorBody()) {
            if (body == null) {
                return fallback;
            }
            ErrorApi.Respuesta parsed = GSON.fromJson(body.charStream(), ErrorApi.Respuesta.class);
            return parsed != null && parsed.error != null && parsed.error.code != null ? parsed.error : fallback;
        } catch (JsonParseException error) {
            return fallback;
        }
    }
}
