package com.evolve.movil.dominio;

/**
 * Comprobaciones del paso 1 del nuevo pedido al pulsar Continuar (RF-06). Marca, modelo y matrícula
 * son obligatorios; el año es opcional, pero si se escribe va de 1950 al año actual. La matrícula sigue
 * la longitud de la API (de 4 a 15), que es la que decide al final.
 */
public final class ValidadorPedido {

    /** Qué falla en un campo. La pantalla lo convierte en un texto traducido. */
    public enum Fallo {
        OBLIGATORIO,
        ANIO_NO_VALIDO,
        MATRICULA_NO_VALIDA
    }

    public static final int MIN_YEAR = 1950;
    public static final int MIN_PLATE = 4;
    public static final int MAX_PLATE = 15;

    private ValidadorPedido() {
    }

    public static Fallo brand(String value) {
        return isBlank(value) ? Fallo.OBLIGATORIO : null;
    }

    public static Fallo model(String value) {
        return isBlank(value) ? Fallo.OBLIGATORIO : null;
    }

    public static Fallo year(String value, int currentYear) {
        if (isBlank(value)) {
            return null;
        }
        Integer year = parseYear(value);
        return year != null && year >= MIN_YEAR && year <= currentYear ? null : Fallo.ANIO_NO_VALIDO;
    }

    /** El año escrito, o null si está vacío o no es un número. */
    public static Integer parseYear(String value) {
        if (isBlank(value)) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException error) {
            return null;
        }
    }

    public static Fallo plate(String value) {
        if (isBlank(value)) {
            return Fallo.OBLIGATORIO;
        }
        int length = value.trim().length();
        return length >= MIN_PLATE && length <= MAX_PLATE ? null : Fallo.MATRICULA_NO_VALIDA;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
