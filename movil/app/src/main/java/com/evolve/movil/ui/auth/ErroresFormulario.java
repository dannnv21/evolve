package com.evolve.movil.ui.auth;

import androidx.annotation.StringRes;

import com.evolve.movil.R;
import com.evolve.movil.datos.Resultado;
import com.evolve.movil.dominio.ValidadorCuenta;
import com.evolve.movil.ui.comun.CampoTexto;

/** Pasa fallos de validación y códigos de error de la API a textos traducidos (RF-I07: los códigos no se traducen). */
final class ErroresFormulario {

    private ErroresFormulario() {
    }

    @StringRes
    static int message(ValidadorCuenta.Fallo fallo) {
        switch (fallo) {
            case EMAIL_NO_VALIDO:
                return R.string.error_email_no_valido;
            case CONTRASENA_DEBIL:
                return R.string.error_contrasena_debil;
            case NO_COINCIDEN:
                return R.string.error_no_coinciden;
            case OBLIGATORIO:
            default:
                return R.string.error_obligatorio;
        }
    }

    /** Muestra el fallo en el campo (o lo quita) y dice si había fallo. */
    static boolean show(CampoTexto field, ValidadorCuenta.Fallo fallo) {
        if (fallo == null) {
            field.clearError();
            return false;
        }
        field.showError(message(fallo));
        return true;
    }

    /**
     * Comprueba los campos en orden, muestra cada fallo en su campo y lleva el foco al primero que
     * falle. Devuelve true si todo está bien.
     */
    static boolean check(Object... fieldsAndFallos) {
        CampoTexto first = null;
        for (int i = 0; i < fieldsAndFallos.length; i += 2) {
            CampoTexto field = (CampoTexto) fieldsAndFallos[i];
            ValidadorCuenta.Fallo fallo = (ValidadorCuenta.Fallo) fieldsAndFallos[i + 1];
            if (show(field, fallo) && first == null) {
                first = field;
            }
        }
        if (first != null) {
            first.focus();
            return false;
        }
        return true;
    }

    /** Mensaje general para un error que no es de un campo concreto. */
    @StringRes
    static int general(String code) {
        if (code == null) {
            return R.string.error_servidor;
        }
        switch (code) {
            case Resultado.SIN_CONEXION:
                return R.string.error_red;
            case "INVALID_CREDENTIALS":
                return R.string.error_credenciales;
            case "ACCOUNT_DISABLED":
                return R.string.error_cuenta_desactivada;
            case "TOKEN_EXPIRED":
                return R.string.nueva_enlace_caducado;
            default:
                return R.string.error_servidor;
        }
    }
}
