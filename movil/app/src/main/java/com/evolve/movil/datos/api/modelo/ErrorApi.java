package com.evolve.movil.datos.api.modelo;

import java.util.Map;

/**
 * Error de la API: {"error": {"code", "message", "fields"}}. La app decide qué mostrar por el
 * {@link #code}, que nunca se traduce (RF-I07, RF-I08).
 */
public class ErrorApi {

    public String code;
    public String message;
    public Map<String, String> fields;

    /** Envoltorio del JSON de error tal como lo manda la API. */
    public static class Respuesta {
        public ErrorApi error;
    }
}
