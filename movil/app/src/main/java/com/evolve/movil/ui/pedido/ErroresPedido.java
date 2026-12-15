package com.evolve.movil.ui.pedido;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.evolve.movil.R;
import com.evolve.movil.datos.Resultado;
import com.evolve.movil.dominio.FotosVehiculo;
import com.evolve.movil.dominio.ValidadorPedido;

/** Textos de los errores del nuevo pedido (RF-06, RF-07). Los códigos de la API no se traducen; el texto sí. */
final class ErroresPedido {

    static final String PLATE_EXISTS = "PLATE_EXISTS";
    static final String SLOT_TAKEN = "SLOT_TAKEN";

    private ErroresPedido() {
    }

    @StringRes
    static int field(ValidadorPedido.Fallo fallo) {
        switch (fallo) {
            case ANIO_NO_VALIDO:
                return R.string.error_anio;
            case MATRICULA_NO_VALIDA:
                return R.string.error_matricula;
            default:
                return R.string.error_obligatorio;
        }
    }

    /** Campo del formulario (nombre de la API) al que va un error, o null si es general. */
    @Nullable
    static String fieldOf(String code) {
        return PLATE_EXISTS.equals(code) ? "matricula" : null;
    }

    @StringRes
    static int vehicleMessage(String code) {
        if (PLATE_EXISTS.equals(code)) {
            return R.string.error_matricula_existe;
        }
        return general(code);
    }

    @StringRes
    static int photo(FotosVehiculo.Fallo fallo) {
        return fallo == FotosVehiculo.Fallo.DEMASIADO_GRANDE ? R.string.error_foto_grande : R.string.error_foto_formato;
    }

    @StringRes
    static int photoApi(String code) {
        if ("FILE_TOO_LARGE".equals(code)) {
            return R.string.error_foto_grande;
        }
        if ("INVALID_FILE".equals(code)) {
            return R.string.error_foto_formato;
        }
        return general(code);
    }

    @StringRes
    private static int general(String code) {
        return Resultado.SIN_CONEXION.equals(code) ? R.string.error_red : R.string.error_servidor;
    }

    /** RF-10: si la franja se ha ocupado mientras tanto, se vuelve a elegir franja. */
    static boolean isSlotTaken(String code) {
        return SLOT_TAKEN.equals(code);
    }

    /** Mensaje al enviar. Salvo SLOT_TAKEN, el diálogo sigue abierto con él (LC-02). */
    @StringRes
    static int submitMessage(String code) {
        return isSlotTaken(code) ? R.string.error_franja_ocupada : general(code);
    }
}
