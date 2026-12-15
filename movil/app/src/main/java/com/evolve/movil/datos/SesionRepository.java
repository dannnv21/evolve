package com.evolve.movil.datos;

import com.evolve.movil.datos.sesion.AlmacenSesion;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Estado de la sesión del cliente (RF-04). Guarda el access y el refresh token y avisa cuando la
 * sesión deja de ser válida, para que la app vuelva al login.
 */
public class SesionRepository {

    /** Se llama cuando el refresh token ya no sirve y hay que volver a iniciar sesión. */
    public interface SessionExpiredListener {
        void onSessionExpired();
    }

    private final AlmacenSesion store;
    private final List<SessionExpiredListener> listeners = new CopyOnWriteArrayList<>();

    public SesionRepository(AlmacenSesion store) {
        this.store = store;
    }

    public boolean isLoggedIn() {
        return store.getRefreshToken() != null;
    }

    public String getAccessToken() {
        return store.getAccessToken();
    }

    public String getRefreshToken() {
        return store.getRefreshToken();
    }

    public void start(String accessToken, String refreshToken) {
        store.saveTokens(accessToken, refreshToken);
    }

    public void updateAccessToken(String accessToken) {
        store.saveAccessToken(accessToken);
    }

    public void close() {
        store.clear();
    }

    /** Borra la sesión y avisa a quien escuche (la pantalla abierta lleva al login). */
    public void expire() {
        store.clear();
        for (SessionExpiredListener listener : listeners) {
            listener.onSessionExpired();
        }
    }

    public void addListener(SessionExpiredListener listener) {
        listeners.add(listener);
    }

    public void removeListener(SessionExpiredListener listener) {
        listeners.remove(listener);
    }
}
