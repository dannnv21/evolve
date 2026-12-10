package com.evolve.movil.datos;

import com.evolve.movil.datos.api.EvolveApi;
import com.evolve.movil.datos.api.modelo.ErrorApi;
import com.evolve.movil.datos.api.modelo.PeticionEmail;
import com.evolve.movil.datos.api.modelo.PeticionLogin;
import com.evolve.movil.datos.api.modelo.PeticionLogout;
import com.evolve.movil.datos.api.modelo.PeticionNuevaContrasena;
import com.evolve.movil.datos.api.modelo.PeticionRegistro;
import com.evolve.movil.datos.api.modelo.RespuestaLogin;
import com.evolve.movil.datos.api.modelo.Usuario;

/**
 * Registro, inicio y cierre de sesión y recuperación de contraseña (RF-01 a RF-04).
 * Las reglas las decide la API; aquí solo se llama y se guarda la sesión.
 */
public class AuthRepository {

    private final EvolveApi api;
    private final SesionRepository session;

    public AuthRepository(EvolveApi api, SesionRepository session) {
        this.api = api;
        this.session = session;
    }

    /** RF-02: si va bien, guarda el access y el refresh token. */
    public void login(String email, String password, Resultado.Callback<Usuario> callback) {
        api.login(new PeticionLogin(email, password)).enqueue(new RetrofitCallback<RespuestaLogin>(response -> {
            if (!response.isOk()) {
                callback.onResult(Resultado.error(response.getError()));
                return;
            }
            RespuestaLogin body = response.getData();
            session.start(body.accessToken, body.refreshToken);
            callback.onResult(Resultado.ok(body.usuario));
        }));
    }

    /**
     * RF-01: crea la cuenta y, si va bien, inicia la sesión con ella para abrir Inicio.
     * Si la cuenta se crea pero el login falla, devuelve {@link #ACCOUNT_CREATED} para mandar al login.
     */
    public void register(String nombre, String apellidos, String email, String password, String passwordRepetida,
                         Resultado.Callback<Usuario> callback) {
        PeticionRegistro body = new PeticionRegistro(nombre, apellidos, email, password, passwordRepetida);
        api.register(body).enqueue(new RetrofitCallback<Usuario>(response -> {
            if (!response.isOk()) {
                callback.onResult(response);
                return;
            }
            login(email, password, loginResult -> {
                if (loginResult.isOk()) {
                    callback.onResult(loginResult);
                } else {
                    ErrorApi created = new ErrorApi();
                    created.code = ACCOUNT_CREATED;
                    callback.onResult(Resultado.error(created));
                }
            });
        }));
    }

    /** Código propio de la app: la cuenta existe pero no se pudo iniciar la sesión. */
    public static final String ACCOUNT_CREATED = "ACCOUNT_CREATED";

    /** RF-03: la API responde lo mismo exista o no el email. */
    public void forgotPassword(String email, Resultado.Callback<Void> callback) {
        api.forgotPassword(new PeticionEmail(email)).enqueue(new RetrofitCallback<>(callback));
    }

    /** RF-03: fija la contraseña nueva con el token del enlace. */
    public void resetPassword(String token, String password, String passwordRepetida, Resultado.Callback<Void> callback) {
        api.resetPassword(new PeticionNuevaContrasena(token, password, passwordRepetida))
                .enqueue(new RetrofitCallback<>(callback));
    }

    /** RF-19: invalida el refresh token en el servidor y borra la sesión aunque la llamada falle. */
    public void logout(Resultado.Callback<Void> callback) {
        String refreshToken = session.getRefreshToken();
        api.logout(new PeticionLogout(refreshToken)).enqueue(new RetrofitCallback<Void>(response -> {
            session.close();
            callback.onResult(Resultado.ok(null));
        }));
    }

    /** Datos del usuario con la sesión abierta (saludo de Inicio, RF-05). */
    public void me(Resultado.Callback<Usuario> callback) {
        api.me().enqueue(new RetrofitCallback<>(callback));
    }
}
