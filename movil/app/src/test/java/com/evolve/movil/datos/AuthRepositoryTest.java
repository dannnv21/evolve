package com.evolve.movil.datos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.evolve.movil.datos.api.ApiClient;
import com.evolve.movil.datos.api.modelo.Usuario;
import com.evolve.movil.datos.sesion.AlmacenSesionMemoria;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/** T6: registro, login, recuperar contraseña y logout contra un servidor simulado (RF-01 a RF-03, RF-19). */
public class AuthRepositoryTest {

    private static final String LOGIN_OK = "{\"access_token\": \"access-1\", \"token_type\": \"Bearer\", "
            + "\"expires_in\": 900, \"refresh_token\": \"refresh-1\", \"usuario\": {\"id\": 10, \"rol\": \"cliente\", "
            + "\"nombre\": \"Alex\", \"apellidos\": \"Martínez\", \"email\": \"alex@correo.test\"}}";

    private MockWebServer server;
    private SesionRepository session;
    private AuthRepository auth;

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        session = new SesionRepository(new AlmacenSesionMemoria());
        auth = new AuthRepository(ApiClient.create(server.url("/api/v1/").toString(), session, () -> "es"), session);
    }

    @After
    public void tearDown() throws Exception {
        server.shutdown();
    }

    private static MockResponse error(int status, String code) {
        return new MockResponse().setResponseCode(status)
                .setBody("{\"error\": {\"code\": \"" + code + "\", \"message\": \"x\"}}");
    }

    private static <T> Resultado<T> await(CompletableFuture<Resultado<T>> future) throws Exception {
        return future.get(5, TimeUnit.SECONDS);
    }

    @Test
    public void loginSavesSession() throws Exception {
        server.enqueue(new MockResponse().setBody(LOGIN_OK));
        CompletableFuture<Resultado<Usuario>> future = new CompletableFuture<>();

        auth.login("alex@correo.test", "Evolve2026!", future::complete);
        Resultado<Usuario> result = await(future);

        assertTrue(result.isOk());
        assertEquals("Alex", result.getData().nombre);
        assertEquals("access-1", session.getAccessToken());
        assertEquals("refresh-1", session.getRefreshToken());
        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/login", request.getPath());
        assertTrue(request.getBody().readUtf8().contains("\"email\":\"alex@correo.test\""));
    }

    @Test
    public void wrongCredentialsKeepNoSession() throws Exception {
        server.enqueue(error(401, "INVALID_CREDENTIALS"));
        CompletableFuture<Resultado<Usuario>> future = new CompletableFuture<>();

        auth.login("alex@correo.test", "mala", future::complete);
        Resultado<Usuario> result = await(future);

        assertEquals("INVALID_CREDENTIALS", result.getCode());
        assertFalse(session.isLoggedIn());
    }

    @Test
    public void registerCreatesAccountAndLogsIn() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(201).setBody("{\"id\": 11, \"rol\": \"cliente\"}"));
        server.enqueue(new MockResponse().setBody(LOGIN_OK));
        CompletableFuture<Resultado<Usuario>> future = new CompletableFuture<>();

        auth.register("Alex", "Martínez", "nuevo@correo.test", "Evolve2026!", "Evolve2026!", future::complete);
        Resultado<Usuario> result = await(future);

        assertTrue(result.isOk());
        assertTrue(session.isLoggedIn());
        RecordedRequest register = server.takeRequest();
        assertEquals("/api/v1/auth/register", register.getPath());
        String body = register.getBody().readUtf8();
        assertTrue(body.contains("\"password_repetida\":\"Evolve2026!\""));
        assertFalse(body.contains("telefono"));
        assertEquals("/api/v1/auth/login", server.takeRequest().getPath());
    }

    @Test
    public void existingEmailIsReported() throws Exception {
        server.enqueue(error(409, "EMAIL_EXISTS"));
        CompletableFuture<Resultado<Usuario>> future = new CompletableFuture<>();

        auth.register("Alex", "Martínez", "alex@correo.test", "Evolve2026!", "Evolve2026!", future::complete);

        assertEquals("EMAIL_EXISTS", await(future).getCode());
        assertFalse(session.isLoggedIn());
        assertEquals(1, server.getRequestCount());
    }

    @Test
    public void accountCreatedButLoginFailedSendsToLogin() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(201).setBody("{\"id\": 11}"));
        server.enqueue(new MockResponse().setResponseCode(500));
        CompletableFuture<Resultado<Usuario>> future = new CompletableFuture<>();

        auth.register("Alex", "Martínez", "nuevo@correo.test", "Evolve2026!", "Evolve2026!", future::complete);

        assertEquals(AuthRepository.ACCOUNT_CREATED, await(future).getCode());
    }

    @Test
    public void validationErrorKeepsFields() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(400).setBody(
                "{\"error\": {\"code\": \"BAD_REQUEST\", \"message\": \"Revisa\", \"fields\": {\"password\": \"Mínimo 8\"}}}"));
        CompletableFuture<Resultado<Usuario>> future = new CompletableFuture<>();

        auth.register("Alex", "Martínez", "nuevo@correo.test", "corta", "corta", future::complete);
        Resultado<Usuario> result = await(future);

        assertEquals("BAD_REQUEST", result.getCode());
        assertTrue(result.getError().fields.containsKey("password"));
    }

    @Test
    public void forgotAndResetPassword() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"mensaje\": \"Si el email existe…\"}"));
        server.enqueue(error(400, "TOKEN_EXPIRED"));
        CompletableFuture<Resultado<Void>> forgot = new CompletableFuture<>();
        CompletableFuture<Resultado<Void>> reset = new CompletableFuture<>();

        auth.forgotPassword("alex@correo.test", forgot::complete);
        assertTrue(await(forgot).isOk());
        auth.resetPassword("token-caducado", "Evolve2027!", "Evolve2027!", reset::complete);

        assertEquals("TOKEN_EXPIRED", await(reset).getCode());
        assertEquals("/api/v1/auth/forgot-password", server.takeRequest().getPath());
        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/reset-password", request.getPath());
        assertTrue(request.getBody().readUtf8().contains("\"token\":\"token-caducado\""));
    }

    @Test
    public void noConnectionIsReported() throws Exception {
        server.shutdown();
        CompletableFuture<Resultado<Usuario>> future = new CompletableFuture<>();

        auth.login("alex@correo.test", "Evolve2026!", future::complete);

        assertEquals(Resultado.SIN_CONEXION, await(future).getCode());
    }

    @Test
    public void logoutInvalidatesRefreshTokenAndClearsSession() throws Exception {
        session.start("access-1", "refresh-1");
        server.enqueue(new MockResponse().setResponseCode(204));
        CompletableFuture<Resultado<Void>> future = new CompletableFuture<>();

        auth.logout(future::complete);
        await(future);

        assertFalse(session.isLoggedIn());
        assertNull(session.getAccessToken());
        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/logout", request.getPath());
        assertEquals("Bearer access-1", request.getHeader("Authorization"));
        assertTrue(request.getBody().readUtf8().contains("\"refresh_token\":\"refresh-1\""));
    }
}
