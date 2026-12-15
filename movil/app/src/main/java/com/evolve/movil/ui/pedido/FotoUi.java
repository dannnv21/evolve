package com.evolve.movil.ui.pedido;

import android.net.Uri;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.evolve.movil.datos.api.modelo.Vehiculo;

/** Una foto de la cuadrícula del paso 2: ya subida, subiéndose, o rechazada con su motivo. */
final class FotoUi {

    final long key;
    @Nullable
    final String angle;
    @Nullable
    final Uri local;
    @Nullable
    final Vehiculo.Foto remote;
    @StringRes
    final int error;
    final boolean busy;

    private FotoUi(long key, @Nullable String angle, @Nullable Uri local, @Nullable Vehiculo.Foto remote,
                   int error, boolean busy) {
        this.key = key;
        this.angle = angle;
        this.local = local;
        this.remote = remote;
        this.error = error;
        this.busy = busy;
    }

    static FotoUi uploaded(long key, Vehiculo.Foto photo) {
        return new FotoUi(key, photo.angulo, null, photo, 0, false);
    }

    static FotoUi uploading(long key, String angle, Uri local) {
        return new FotoUi(key, angle, local, null, 0, true);
    }

    static FotoUi failed(long key, @Nullable String angle, Uri local, @StringRes int error) {
        return new FotoUi(key, angle, local, null, error, false);
    }

    FotoUi deleting() {
        return new FotoUi(key, angle, local, remote, 0, true);
    }

    FotoUi idle() {
        return new FotoUi(key, angle, local, remote, error, false);
    }

    /** Las rechazadas no cuentan para el máximo de 5. */
    boolean counts() {
        return error == 0;
    }

    /** Lo que carga Glide: la URL firmada de la API o la foto del móvil. */
    Object image() {
        return remote != null ? remote.url : local;
    }
}
