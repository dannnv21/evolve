package com.evolve.movil.datos.sesion;

import android.content.Context;
import android.content.SharedPreferences;

/** Guarda los tokens en las preferencias privadas de la app (no las ve ninguna otra app). */
public class AlmacenSesionPreferencias implements AlmacenSesion {

    private static final String FILE = "evolve_sesion";
    private static final String KEY_ACCESS = "access_token";
    private static final String KEY_REFRESH = "refresh_token";

    private final SharedPreferences preferences;

    public AlmacenSesionPreferencias(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    @Override
    public String getAccessToken() {
        return preferences.getString(KEY_ACCESS, null);
    }

    @Override
    public String getRefreshToken() {
        return preferences.getString(KEY_REFRESH, null);
    }

    @Override
    public void saveTokens(String accessToken, String refreshToken) {
        preferences.edit().putString(KEY_ACCESS, accessToken).putString(KEY_REFRESH, refreshToken).apply();
    }

    @Override
    public void saveAccessToken(String accessToken) {
        preferences.edit().putString(KEY_ACCESS, accessToken).apply();
    }

    @Override
    public void clear() {
        preferences.edit().clear().apply();
    }
}
