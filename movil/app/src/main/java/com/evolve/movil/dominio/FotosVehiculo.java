package com.evolve.movil.dominio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * Fotos del paso 2 (RF-07): hasta 5, solo imágenes que acepta la API (JPG, PNG o WEBP) de hasta 10 MB,
 * sin comprimir. Se comprueban antes de subirlas para no gastar datos; la API vuelve a comprobarlas.
 */
public final class FotosVehiculo {

    /** Por qué no se sube una foto. La pantalla lo convierte en un texto traducido. */
    public enum Fallo {
        DEMASIADO_GRANDE,
        NO_ES_IMAGEN
    }

    public static final int MAX_PHOTOS = 5;
    public static final int MAX_MB = 10;
    public static final long MAX_BYTES = MAX_MB * 1024L * 1024L;

    private static final List<String> IMAGE_TYPES = Arrays.asList("image/jpeg", "image/png", "image/webp");

    /** Ángulos de la API: primero los 4 recomendados y después el resto. */
    public static final List<String> ANGLES = Arrays.asList("frontal", "trasera", "lateral_izq", "lateral_der",
            "frontal_izq", "frontal_der", "trasera_izq", "trasera_der");

    private FotosVehiculo() {
    }

    public static Fallo check(long size, String mime) {
        if (mime == null || !IMAGE_TYPES.contains(mime)) {
            return Fallo.NO_ES_IMAGEN;
        }
        return size > MAX_BYTES ? Fallo.DEMASIADO_GRANDE : null;
    }

    public static boolean canAdd(int count) {
        return count < MAX_PHOTOS;
    }

    /** Cuántas fotos más caben. */
    public static int free(int count) {
        return Math.max(0, MAX_PHOTOS - count);
    }

    /** Ángulos que aún no tienen foto, en el orden en que se ofrecen. */
    public static List<String> freeAngles(Collection<String> taken) {
        List<String> free = new ArrayList<>(ANGLES);
        free.removeAll(taken);
        return free;
    }
}
