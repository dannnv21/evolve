package com.evolve.movil.datos.api;

import com.evolve.movil.datos.SesionRepository;
import com.evolve.movil.datos.api.modelo.PeticionRefresh;
import com.evolve.movil.datos.api.modelo.RespuestaTokens;
import com.google.gson.Gson;

import java.io.IOException;
import java.util.function.Supplier;

import okhttp3.HttpUrl;
import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Añade a cada petición el access token y el idioma activo, y renueva el token cuando caduca
 * (RF-04, RF-I06, LC-08):
 * <ul>
 *   <li>Si la API responde 401 y había token, pide uno nuevo con el refresh token y repite la
 *       petición una sola vez.</li>
 *   <li>Si el refresh token ya no vale, cierra la sesión y avisa para volver al login.</li>
 *   <li>Si varias peticiones caducan a la vez, solo se renueva una vez.</li>
 * </ul>
 */
public class AuthInterceptor implements Interceptor {

    static final String HEADER_AUTHORIZATION = "Authorization";
    static final String HEADER_LANGUAGE = "Accept-Language";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final SesionRepository session;
    private final Supplier<String> language;
    private final HttpUrl refreshUrl;
    private final OkHttpClient refreshClient;
    private final Gson gson = new Gson();
    private final Object refreshLock = new Object();

    /**
     * @param baseUrl       URL base de la API (termina en /api/v1/)
     * @param refreshClient cliente sin este interceptor, para que pedir el token no entre en bucle
     */
    public AuthInterceptor(SesionRepository session, Supplier<String> language, HttpUrl baseUrl,
                           OkHttpClient refreshClient) {
        this.session = session;
        this.language = language;
        this.refreshUrl = baseUrl.resolve(EvolveApi.PATH_REFRESH);
        this.refreshClient = refreshClient;
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request original = chain.request();
        String usedToken = session.getAccessToken();
        Response response = chain.proceed(withHeaders(original, usedToken));

        if (response.code() != 401 || usedToken == null || isAuthRequest(original)) {
            return response;
        }

        RefreshResult result = renew(usedToken);
        if (result.newToken == null) {
            if (result.sessionInvalid) {
                session.expire();
            }
            return response;
        }
        response.close();
        return chain.proceed(withHeaders(original, result.newToken));
    }

    private Request withHeaders(Request request, String token) {
        Request.Builder builder = request.newBuilder().header(HEADER_LANGUAGE, language.get());
        if (token != null && !isAuthRequest(request)) {
            builder.header(HEADER_AUTHORIZATION, "Bearer " + token);
        }
        return builder.build();
    }

    /** Login, registro, refresco y recuperar contraseña no llevan token. */
    private boolean isAuthRequest(Request request) {
        String path = request.url().encodedPath();
        return path.endsWith("/auth/login") || path.endsWith("/auth/register") || path.endsWith("/auth/refresh")
                || path.endsWith("/auth/forgot-password") || path.endsWith("/auth/reset-password");
    }

    private RefreshResult renew(String expiredToken) throws IOException {
        synchronized (refreshLock) {
            String current = session.getAccessToken();
            if (current != null && !current.equals(expiredToken)) {
                return RefreshResult.renewed(current);   // otra petición ya lo renovó
            }
            String refreshToken = session.getRefreshToken();
            if (refreshToken == null) {
                return RefreshResult.invalid();
            }
            Request request = new Request.Builder()
                    .url(refreshUrl)
                    .header(HEADER_LANGUAGE, language.get())
                    .post(RequestBody.create(gson.toJson(new PeticionRefresh(refreshToken)), JSON))
                    .build();
            try (Response response = refreshClient.newCall(request).execute()) {
                if (response.code() == 401 || response.code() == 400) {
                    return RefreshResult.invalid();
                }
                ResponseBody body = response.body();
                if (!response.isSuccessful() || body == null) {
                    return RefreshResult.unavailable();   // fallo del servidor: no se cierra la sesión
                }
                RespuestaTokens tokens = gson.fromJson(body.charStream(), RespuestaTokens.class);
                if (tokens == null || tokens.accessToken == null) {
                    return RefreshResult.unavailable();
                }
                session.updateAccessToken(tokens.accessToken);
                return RefreshResult.renewed(tokens.accessToken);
            }
        }
    }

    private static final class RefreshResult {
        final String newToken;
        final boolean sessionInvalid;

        private RefreshResult(String newToken, boolean sessionInvalid) {
            this.newToken = newToken;
            this.sessionInvalid = sessionInvalid;
        }

        static RefreshResult renewed(String token) {
            return new RefreshResult(token, false);
        }

        static RefreshResult invalid() {
            return new RefreshResult(null, true);
        }

        static RefreshResult unavailable() {
            return new RefreshResult(null, false);
        }
    }
}
