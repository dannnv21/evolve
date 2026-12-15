package com.evolve.movil.ui.pedido;

import androidx.annotation.StringRes;

import com.evolve.movil.R;

/** Texto de cada ángulo de foto. El código (`frontal`, `lateral_izq`…) es el de la API y no se traduce. */
final class Angulos {

    private Angulos() {
    }

    @StringRes
    static int label(String angle) {
        switch (angle) {
            case "frontal":
                return R.string.angulo_frontal;
            case "trasera":
                return R.string.angulo_trasera;
            case "lateral_izq":
                return R.string.angulo_lateral_izq;
            case "lateral_der":
                return R.string.angulo_lateral_der;
            case "frontal_izq":
                return R.string.angulo_frontal_izq;
            case "frontal_der":
                return R.string.angulo_frontal_der;
            case "trasera_izq":
                return R.string.angulo_trasera_izq;
            case "trasera_der":
                return R.string.angulo_trasera_der;
            default:
                return 0;
        }
    }
}
