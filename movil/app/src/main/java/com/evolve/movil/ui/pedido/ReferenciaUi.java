package com.evolve.movil.ui.pedido;

import android.net.Uri;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.evolve.movil.datos.api.modelo.Referencia;

/** Foto de referencia de un tipo del paso 3: subida, subiéndose o rechazada con su motivo. */
final class ReferenciaUi {

    @Nullable
    final Uri local;
    @Nullable
    final Referencia remote;
    @StringRes
    final int error;
    final boolean busy;

    private ReferenciaUi(@Nullable Uri local, @Nullable Referencia remote, int error, boolean busy) {
        this.local = local;
        this.remote = remote;
        this.error = error;
        this.busy = busy;
    }

    static ReferenciaUi uploading(Uri local) {
        return new ReferenciaUi(local, null, 0, true);
    }

    static ReferenciaUi uploaded(Uri local, Referencia remote) {
        return new ReferenciaUi(local, remote, 0, false);
    }

    static ReferenciaUi failed(Uri local, @StringRes int error) {
        return new ReferenciaUi(local, null, error, false);
    }

    /** La miniatura: la foto del móvil si la tenemos, si no la URL firmada. */
    Object image() {
        return local != null ? local : remote == null ? null : remote.url;
    }
}
