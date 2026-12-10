package com.evolve.movil.datos.sesion;

/** Sesión solo en memoria. Se usa en los tests. */
public class AlmacenSesionMemoria implements AlmacenSesion {

    private String accessToken;
    private String refreshToken;

    @Override
    public synchronized String getAccessToken() {
        return accessToken;
    }

    @Override
    public synchronized String getRefreshToken() {
        return refreshToken;
    }

    @Override
    public synchronized void saveTokens(String accessToken, String refreshToken) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
    }

    @Override
    public synchronized void saveAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    @Override
    public synchronized void clear() {
        accessToken = null;
        refreshToken = null;
    }
}
