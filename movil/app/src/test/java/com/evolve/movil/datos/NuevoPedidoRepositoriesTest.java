package com.evolve.movil.datos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.evolve.movil.datos.api.ApiClient;
import com.evolve.movil.datos.api.EvolveApi;
import com.evolve.movil.datos.api.modelo.Pagina;
import com.evolve.movil.datos.api.modelo.PedidoCreado;
import com.evolve.movil.datos.api.modelo.Vehiculo;
import com.evolve.movil.datos.sesion.AlmacenSesionMemoria;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/** T8: vehículo, borrador y fotos del nuevo pedido contra un servidor simulado (RF-06, RF-07). */
public class NuevoPedidoRepositoriesTest {

    private MockWebServer server;
    private VehiculoRepository vehicles;
    private PedidoRepository orders;

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        SesionRepository session = new SesionRepository(new AlmacenSesionMemoria());
        session.start("access-1", "refresh-1");
        EvolveApi api = ApiClient.create(server.url("/api/v1/").toString(), session, () -> "es");
        vehicles = new VehiculoRepository(api);
        orders = new PedidoRepository(api);
    }

    @After
    public void tearDown() throws Exception {
        server.shutdown();
    }

    private static <T> Resultado<T> await(CompletableFuture<Resultado<T>> future) throws Exception {
        return future.get(5, TimeUnit.SECONDS);
    }

    private static MockResponse error(int status, String code) {
        return new MockResponse().setResponseCode(status)
                .setBody("{\"error\": {\"code\": \"" + code + "\", \"message\": \"x\"}}");
    }

    /** Foto de prueba en memoria, como la que da el selector de fotos. */
    private static ArchivoLocal photo(String mime) {
        byte[] bytes = "foto".getBytes(StandardCharsets.UTF_8);
        return new ArchivoLocal() {
            @Override
            public String name() {
                return "coche.jpg";
            }

            @Override
            public String mime() {
                return mime;
            }

            @Override
            public long size() {
                return bytes.length;
            }

            @Override
            public InputStream open() {
                return new ByteArrayInputStream(bytes);
            }
        };
    }

    @Test
    public void listsTheClientVehicles() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"data\": [{\"id\": 5, \"marca\": \"Toyota\", \"modelo\": \"Camry\", "
                + "\"anio\": 2014, \"matricula\": \"8812HJT\"}], \"total\": 1, \"page\": 1}"));
        CompletableFuture<Resultado<Pagina<Vehiculo>>> future = new CompletableFuture<>();

        vehicles.list(future::complete);

        Vehiculo vehicle = await(future).getData().data.get(0);
        assertEquals("8812HJT", vehicle.matricula);
        assertEquals(Integer.valueOf(2014), vehicle.anio);
        assertEquals("/api/v1/vehicles", server.takeRequest().getPath());
    }

    @Test
    public void createsAVehicleWithoutYear() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(201).setBody("{\"id\": 9, \"marca\": \"BMW\", "
                + "\"modelo\": \"M4\", \"anio\": null, \"matricula\": \"1234ABC\"}"));
        CompletableFuture<Resultado<Vehiculo>> future = new CompletableFuture<>();

        vehicles.create("BMW", "M4", null, "1234ABC", future::complete);

        assertEquals(9, await(future).getData().id);
        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/v1/vehicles", request.getPath());
        String body = request.getBody().readUtf8();
        assertTrue(body.contains("\"marca\":\"BMW\""));
        assertTrue(body.contains("\"matricula\":\"1234ABC\""));
        assertFalse("Sin año no se manda el campo", body.contains("anio"));
    }

    @Test
    public void plateExistsComesBackAsItsCode() throws Exception {
        server.enqueue(error(409, "PLATE_EXISTS"));
        CompletableFuture<Resultado<Vehiculo>> future = new CompletableFuture<>();

        vehicles.create("BMW", "M4", 2023, "1234ABC", future::complete);

        assertEquals("PLATE_EXISTS", await(future).getCode());
        assertTrue(server.takeRequest().getBody().readUtf8().contains("\"anio\":2023"));
    }

    @Test
    public void createsTheDraftOrder() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(201).setBody("{\"id\": 12, \"codigo\": \"EV-0012\", "
                + "\"estado\": \"borrador\", \"vehiculo_id\": 9}"));
        CompletableFuture<Resultado<PedidoCreado>> future = new CompletableFuture<>();

        orders.createDraft(9, future::complete);

        PedidoCreado order = await(future).getData();
        assertEquals(12, order.id);
        assertEquals("borrador", order.estado);
        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/orders", request.getPath());
        assertEquals("{\"vehiculo_id\":9}", request.getBody().readUtf8());
    }

    @Test
    public void readsTheVehiclePhotos() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"id\": 5, \"fotos\": [{\"id\": 3, \"angulo\": \"frontal\", "
                + "\"url\": \"http://x/f\"}]}"));
        CompletableFuture<Resultado<List<Vehiculo.Foto>>> future = new CompletableFuture<>();

        vehicles.photos(5, future::complete);

        assertEquals("frontal", await(future).getData().get(0).angulo);
    }

    @Test
    public void uploadsAPhotoWithItsAngleWithoutCompressing() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(201).setBody("{\"id\": 7, \"angulo\": \"trasera\", "
                + "\"url\": \"http://x/t\"}"));
        CompletableFuture<Resultado<Vehiculo.Foto>> future = new CompletableFuture<>();

        vehicles.uploadPhoto(5, "trasera", photo("image/jpeg"), future::complete);

        assertEquals(7, await(future).getData().id);
        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/vehicles/5/photos", request.getPath());
        assertTrue(request.getHeader("Content-Type").startsWith("multipart/form-data"));
        String body = request.getBody().readUtf8();
        assertTrue(body.contains("name=\"angulo\""));
        assertTrue(body.contains("trasera"));
        assertTrue(body.contains("name=\"archivo\"; filename=\"coche.jpg\""));
        assertTrue(body.contains("Content-Type: image/jpeg"));
        assertTrue("Los bytes van tal cual", body.contains("\r\n\r\nfoto\r\n"));
    }

    @Test
    public void invalidFileComesBackAsItsCode() throws Exception {
        server.enqueue(error(400, "INVALID_FILE"));
        CompletableFuture<Resultado<Vehiculo.Foto>> future = new CompletableFuture<>();

        vehicles.uploadPhoto(5, "frontal", photo("image/png"), future::complete);

        assertEquals("INVALID_FILE", await(future).getCode());
    }

    @Test
    public void deletesAPhoto() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(204));
        CompletableFuture<Resultado<Void>> future = new CompletableFuture<>();

        vehicles.deletePhoto(5, 7, future::complete);

        assertTrue(await(future).isOk());
        RecordedRequest request = server.takeRequest();
        assertEquals("DELETE", request.getMethod());
        assertEquals("/api/v1/vehicles/5/photos/7", request.getPath());
    }
}
