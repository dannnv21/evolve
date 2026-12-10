package com.evolve.movil.dominio;

import java.util.regex.Pattern;

/**
 * Comprobaciones de los formularios de acceso antes de enviarlos, para avisar en el campo (RF-01).
 * Son las mismas reglas que aplica la API (`app/schemas/common.py`), que es la que decide al final.
 */
public final class ValidadorCuenta {

    /** Qué falla en un campo. La pantalla lo convierte en un texto traducido. */
    public enum Fallo {
        OBLIGATORIO,
        EMAIL_NO_VALIDO,
        CONTRASENA_DEBIL,
        NO_COINCIDEN
    }

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern UPPERCASE = Pattern.compile("[A-Z]");
    private static final Pattern DIGIT = Pattern.compile("\\d");
    public static final int MIN_PASSWORD_LENGTH = 8;

    private ValidadorCuenta() {
    }

    public static Fallo required(String value) {
        return isBlank(value) ? Fallo.OBLIGATORIO : null;
    }

    public static Fallo email(String value) {
        if (isBlank(value)) {
            return Fallo.OBLIGATORIO;
        }
        return EMAIL.matcher(value.trim()).matches() ? null : Fallo.EMAIL_NO_VALIDO;
    }

    /** Contraseña nueva: mínimo 8 caracteres, una mayúscula y un número. */
    public static Fallo newPassword(String value) {
        if (value == null || value.isEmpty()) {
            return Fallo.OBLIGATORIO;
        }
        boolean strong = value.length() >= MIN_PASSWORD_LENGTH
                && UPPERCASE.matcher(value).find()
                && DIGIT.matcher(value).find();
        return strong ? null : Fallo.CONTRASENA_DEBIL;
    }

    public static Fallo repeatedPassword(String password, String repeated) {
        if (repeated == null || repeated.isEmpty()) {
            return Fallo.OBLIGATORIO;
        }
        return repeated.equals(password) ? null : Fallo.NO_COINCIDEN;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
