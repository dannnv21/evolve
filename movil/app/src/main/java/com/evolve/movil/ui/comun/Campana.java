package com.evolve.movil.ui.comun;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.ImageButton;

import com.evolve.movil.EvolveApp;
import com.evolve.movil.R;
import com.evolve.movil.ui.notificaciones.NotificacionesActivity;

/** Campana de la cabecera (RF-05, RF-18): abre las notificaciones y enseña el punto rojo si hay sin leer. */
public final class Campana {

    private Campana() {
    }

    public static void setUp(Activity activity, ImageButton button) {
        button.setOnClickListener(view -> activity.startActivity(new Intent(activity, NotificacionesActivity.class)));
    }

    public static void refresh(Activity activity, ImageButton button, View dot) {
        ((EvolveApp) activity.getApplication()).getNotifications().list(result -> {
            if (activity.isFinishing() || activity.isDestroyed()) {
                return;
            }
            int unread = result.isOk() ? result.getData().noLeidas : 0;
            dot.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);
            button.setContentDescription(unread > 0
                    ? activity.getResources().getQuantityString(R.plurals.notificaciones_abrir_sin_leer, unread, unread)
                    : activity.getString(R.string.notificaciones_abrir));
        });
    }
}
