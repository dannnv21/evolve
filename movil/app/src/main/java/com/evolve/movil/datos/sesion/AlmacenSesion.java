package com.evolve.movil.datos.sesion;

/** Dónde se guardan los tokens de la sesión. En la app, SharedPreferences; en los tests, memoria. */
public interface AlmacenSesion {

    String getAccessToken();

    String getRefreshToken();

    void saveTokens(String accessToken, String refreshToken);

    void saveAccessToken(String accessToken);

    void clear();
}
