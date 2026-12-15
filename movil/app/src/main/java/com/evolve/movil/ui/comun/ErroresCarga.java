package com.evolve.movil.ui.comun;

import androidx.annotation.StringRes;

import com.evolve.movil.R;
import com.evolve.movil.datos.Resultado;

/** Mensaje para cuando una pantalla no puede cargar sus datos. */
public final class ErroresCarga {

    private ErroresCarga() {
    }

    @StringRes
    public static int message(String code) {
        return Resultado.SIN_CONEXION.equals(code) ? R.string.error_red : R.string.error_servidor;
    }
}
