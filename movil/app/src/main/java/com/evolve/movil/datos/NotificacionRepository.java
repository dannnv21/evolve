package com.evolve.movil.datos;

import com.evolve.movil.datos.api.EvolveApi;
import com.evolve.movil.datos.api.modelo.ListaNotificaciones;

/** Avisos del cliente (RF-18). Las preferencias por tipo van en Perfil (T13). */
public class NotificacionRepository {

    private final EvolveApi api;

    public NotificacionRepository(EvolveApi api) {
        this.api = api;
    }

    /** Los últimos avisos y el número de no leídas (para el punto rojo de la campana). */
    public void list(Resultado.Callback<ListaNotificaciones> callback) {
        api.listNotifications().enqueue(new RetrofitCallback<>(callback));
    }

    public void markRead(long notificationId, Resultado.Callback<Void> callback) {
        api.markNotificationRead(notificationId).enqueue(new RetrofitCallback<>(callback));
    }

    public void markAllRead(Resultado.Callback<Void> callback) {
        api.markAllNotificationsRead().enqueue(new RetrofitCallback<>(callback));
    }
}
