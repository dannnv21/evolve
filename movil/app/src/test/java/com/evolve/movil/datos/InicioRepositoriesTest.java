package com.evolve.movil.datos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.evolve.movil.datos.api.ApiClient;
import com.evolve.movil.datos.api.EvolveApi;
import com.evolve.movil.datos.api.modelo.ListaNotificaciones;
import com.evolve.movil.datos.api.modelo.Pagina;
import com.evolve.movil.datos.api.modelo.Pedido;
import com.evolve.movil.datos.api.modelo.Vehiculo;
import com.evolve.movil.datos.sesion.AlmacenSesionMemoria;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/** T7: datos de Inicio y de la campana contra un servidor simulado (RF-05, RF-18). */
public class InicioRepositoriesTest {

    private MockWebServer server;
    private PedidoRepository orders;
    private NotificacionRepository notifications;

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        SesionRepository session = new SesionRepository(new AlmacenSesionMemoria());
        session.start("access-1", "refresh-1");
        EvolveApi api = ApiClient.create(server.url("/api/v1/").toString(), session, () -> "es");
        orders = new PedidoRepository(api);
        notifications = new NotificacionRepository(api);
    }

    @After
    public void tearDown() throws Exception {
        server.shutdown();
    }

    private static <T> Resultado<T> await(CompletableFuture<Resultado<T>> future) throws Exception {
        return future.get(5, TimeUnit.SECONDS);
    }

    @Test
    public void latestOrderAsksForOneAndReadsTotal() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"data\": [{\"id\": 7, \"codigo\": \"EV-0007\", "
                + "\"estado\": \"presupuestado\", \"progreso\": 0, \"vehiculo\": {\"id\": 5, \"marca\": \"Toyota\", "
                + "\"modelo\": \"Camry\"}, \"modificaciones\": [{\"tipo\": \"iluminacion\", \"nombre\": \"Iluminación\", "
                + "\"detalle\": \"LED\"}]}], \"total\": 3, \"page\": 1}"));
        CompletableFuture<Resultado<Pagina<Pedido>>> future = new CompletableFuture<>();

        orders.latest(future::complete);
        Resultado<Pagina<Pedido>> result = await(future);

        assertTrue(result.isOk());
        assertEquals(3, result.getData().total);
        Pedido order = result.getData().data.get(0);
        assertEquals("EV-0007", order.codigo);
        assertEquals("presupuestado", order.estado);
        assertEquals(5, order.vehiculo.id);
        assertEquals("Iluminación", order.modificaciones.get(0).nombre);
        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/orders?limit=1", request.getPath());
        assertEquals("Bearer access-1", request.getHeader("Authorization"));
    }

    @Test
    public void coverPhotoPrefersFrontal() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"id\": 5, \"fotos\": ["
                + "{\"id\": 1, \"angulo\": \"lateral_izq\", \"url\": \"http://x/lateral\"}, "
                + "{\"id\": 2, \"angulo\": \"frontal\", \"url\": \"http://x/frontal\"}]}"));
        CompletableFuture<Resultado<String>> future = new CompletableFuture<>();

        orders.coverPhoto(5, future::complete);

        assertEquals("http://x/frontal", await(future).getData());
        assertEquals("/api/v1/vehicles/5", server.takeRequest().getPath());
    }

    @Test
    public void coverPhotoFallsBackToFirstOrNull() {
        Vehiculo.Foto side = new Vehiculo.Foto();
        side.angulo = "trasera";
        side.url = "http://x/trasera";
        assertEquals("http://x/trasera", PedidoRepository.coverUrl(Arrays.asList(side)));
        assertNull(PedidoRepository.coverUrl(null));
    }

    @Test
    public void notificationsReadUnreadCount() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"no_leidas\": 2, \"data\": [{\"id\": 5, \"tipo\": \"replica\", "
                + "\"titulo\": \"Tu réplica está lista\", \"cuerpo\": null, \"pedido_id\": 5, "
                + "\"creado_en\": \"2026-12-14T19:06:17\", \"leida\": false}]}"));
        CompletableFuture<Resultado<ListaNotificaciones>> future = new CompletableFuture<>();

        notifications.list(future::complete);
        Resultado<ListaNotificaciones> result = await(future);

        assertEquals(2, result.getData().noLeidas);
        assertEquals(Integer.valueOf(5), result.getData().data.get(0).pedidoId);
        assertFalse(result.getData().data.get(0).leida);
        assertEquals("2026-12-14T19:06:17", result.getData().data.get(0).creadoEn);
    }

    @Test
    public void markOneAndAllAsRead() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(204));
        server.enqueue(new MockResponse().setBody("{\"marcadas\": 2}"));
        CompletableFuture<Resultado<Void>> one = new CompletableFuture<>();
        CompletableFuture<Resultado<Void>> all = new CompletableFuture<>();

        notifications.markRead(5, one::complete);
        assertTrue(await(one).isOk());
        notifications.markAllRead(all::complete);
        assertTrue(await(all).isOk());

        RecordedRequest first = server.takeRequest();
        assertEquals("PATCH", first.getMethod());
        assertEquals("/api/v1/notifications/5/read", first.getPath());
        RecordedRequest second = server.takeRequest();
        assertEquals("POST", second.getMethod());
        assertEquals("/api/v1/notifications/read-all", second.getPath());
    }

    @Test
    public void noConnectionIsReported() throws Exception {
        server.shutdown();
        CompletableFuture<Resultado<ListaNotificaciones>> future = new CompletableFuture<>();

        notifications.list(future::complete);

        assertEquals(Resultado.SIN_CONEXION, await(future).getCode());
    }
}
