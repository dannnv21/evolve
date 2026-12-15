package com.evolve.movil.datos.api;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.evolve.movil.datos.SesionRepository;
import com.evolve.movil.datos.api.modelo.Pagina;
import com.evolve.movil.datos.api.modelo.Servicio;
import com.evolve.movil.datos.sesion.AlmacenSesionMemoria;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.atomic.AtomicInteger;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import retrofit2.Response;

/** Pruebas del AuthInterceptor contra un servidor simulado (T5, RF-04, LC-08, RF-I06). */
public class AuthInterceptorTest {

    private static final String SERVICES = "{\"data\": [{\"id\": 1, \"nombre\": \"Vinilo integral\", "
            + "\"precio_base\": 1450.0, \"horas_estimadas\": 24.0}], \"total\": 1, \"page\": 1}";
    private static final String EXPIRED = "{\"error\": {\"code\": \"TOKEN_EXPIRED\", \"message\": \"El token ha caducado\"}}";
    private static final String INVALID_REFRESH =
            "{\"error\": {\"code\": \"INVALID_REFRESH\", \"message\": \"El token de refresco no es válido\"}}";

    private MockWebServer server;
    private SesionRepository session;
    private EvolveApi api;
    private final AtomicInteger expiredCount = new AtomicInteger();

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        session = new SesionRepository(new AlmacenSesionMemoria());
        session.addListener(expiredCount::incrementAndGet);
        api = ApiClient.create(server.url("/api/v1/").toString(), session, () -> "ca");
    }

    @After
    public void tearDown() throws Exception {
        server.shutdown();
    }

    @Test
    public void sendsTokenAndLanguage() throws Exception {
        session.start("access-1", "refresh-1");
        server.enqueue(new MockResponse().setBody(SERVICES));

        Response<Pagina<Servicio>> response = api.listServices().execute();

        assertTrue(response.isSuccessful());
        assertEquals(1, response.body().total);
        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/services", request.getPath());
        assertEquals("Bearer access-1", request.getHeader("Authorization"));
        assertEquals("ca", request.getHeader("Accept-Language"));
    }

    @Test
    public void withoutSessionSendsNoToken() throws Exception {
        server.enqueue(new MockResponse().setBody(SERVICES));

        api.listServices().execute();

        RecordedRequest request = server.takeRequest();
        assertNull(request.getHeader("Authorization"));
        assertEquals("ca", request.getHeader("Accept-Language"));
    }

    @Test
    public void expiredTokenIsRenewedAndRequestRepeatedOnce() throws Exception {
        session.start("access-1", "refresh-1");
        server.enqueue(new MockResponse().setResponseCode(401).setBody(EXPIRED));
        server.enqueue(new MockResponse().setBody("{\"access_token\": \"access-2\", \"expires_in\": 900}"));
        server.enqueue(new MockResponse().setBody(SERVICES));

        Response<Pagina<Servicio>> response = api.listServices().execute();

        assertTrue(response.isSuccessful());
        assertEquals("access-2", session.getAccessToken());
        assertEquals("refresh-1", session.getRefreshToken());
        assertEquals("Bearer access-1", server.takeRequest().getHeader("Authorization"));
        RecordedRequest refresh = server.takeRequest();
        assertEquals("/api/v1/auth/refresh", refresh.getPath());
        assertNull(refresh.getHeader("Authorization"));
        assertTrue(refresh.getBody().readUtf8().contains("\"refresh_token\":\"refresh-1\""));
        assertEquals("Bearer access-2", server.takeRequest().getHeader("Authorization"));
        assertEquals(3, server.getRequestCount());
        assertEquals(0, expiredCount.get());
    }

    @Test
    public void invalidRefreshTokenClosesSessionAndNotifies() throws Exception {
        session.start("access-1", "refresh-1");
        server.enqueue(new MockResponse().setResponseCode(401).setBody(EXPIRED));
        server.enqueue(new MockResponse().setResponseCode(401).setBody(INVALID_REFRESH));

        Response<Pagina<Servicio>> response = api.listServices().execute();

        assertEquals(401, response.code());
        assertFalse(session.isLoggedIn());
        assertNull(session.getAccessToken());
        assertEquals(1, expiredCount.get());
        assertEquals(2, server.getRequestCount());
    }

    @Test
    public void serverErrorWhileRenewingKeepsSession() throws Exception {
        session.start("access-1", "refresh-1");
        server.enqueue(new MockResponse().setResponseCode(401).setBody(EXPIRED));
        server.enqueue(new MockResponse().setResponseCode(500));

        Response<Pagina<Servicio>> response = api.listServices().execute();

        assertEquals(401, response.code());
        assertTrue(session.isLoggedIn());
        assertEquals(0, expiredCount.get());
    }

    @Test
    public void secondUnauthorizedAfterRenewingIsNotRetriedAgain() throws Exception {
        session.start("access-1", "refresh-1");
        server.enqueue(new MockResponse().setResponseCode(401).setBody(EXPIRED));
        server.enqueue(new MockResponse().setBody("{\"access_token\": \"access-2\"}"));
        server.enqueue(new MockResponse().setResponseCode(401).setBody(EXPIRED));

        Response<Pagina<Servicio>> response = api.listServices().execute();

        assertEquals(401, response.code());
        assertEquals(3, server.getRequestCount());
    }

    @Test
    public void apiErrorIsReadByCode() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(409)
                .setBody("{\"error\": {\"code\": \"SLOT_TAKEN\", \"message\": \"La franja ya está ocupada\"}}"));

        Response<Pagina<Servicio>> response = api.listServices().execute();

        assertEquals("SLOT_TAKEN", ErroresApi.read(response).code);
    }
}
