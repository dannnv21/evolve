package com.evolve.movil.datos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.evolve.movil.datos.api.ApiClient;
import com.evolve.movil.datos.api.EvolveApi;
import com.evolve.movil.datos.api.modelo.DiaDisponible;
import com.evolve.movil.datos.api.modelo.Franjas;
import com.evolve.movil.datos.api.modelo.PedidoEnviado;
import com.evolve.movil.datos.api.modelo.PeticionBorrador;
import com.evolve.movil.datos.api.modelo.Referencia;
import com.evolve.movil.datos.api.modelo.TipoModificacion;
import com.evolve.movil.datos.sesion.AlmacenSesionMemoria;
import com.evolve.movil.dominio.FranjaEntrada;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/** T9: catálogo, borrador, referencias, franjas y envío contra un servidor simulado (RF-08 a RF-10). */
public class EnviarPedidoRepositoriesTest {

    private MockWebServer server;
    private CatalogoRepository catalog;
    private PedidoRepository orders;

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        SesionRepository session = new SesionRepository(new AlmacenSesionMemoria());
        session.start("access-1", "refresh-1");
        EvolveApi api = ApiClient.create(server.url("/api/v1/").toString(), session, () -> "es");
        catalog = new CatalogoRepository(api);
        orders = new PedidoRepository(api);
    }

    @After
    public void tearDown() throws Exception {
        server.shutdown();
    }

    private static <T> Resultado<T> await(CompletableFuture<Resultado<T>> future) throws Exception {
        return future.get(5, TimeUnit.SECONDS);
    }

    private static ArchivoLocal photo() {
        byte[] bytes = "ref".getBytes(StandardCharsets.UTF_8);
        return new ArchivoLocal() {
            @Override
            public String name() {
                return "llanta.jpg";
            }

            @Override
            public String mime() {
                return "image/jpeg";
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
    public void readsTheModificationTypes() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"data\": [{\"id\": 1, \"codigo\": \"color\", "
                + "\"nombre\": \"Cambio de color\", \"icono\": \"palette\"}]}"));
        CompletableFuture<Resultado<List<TipoModificacion>>> future = new CompletableFuture<>();

        catalog.modificationTypes(future::complete);

        TipoModificacion type = await(future).getData().get(0);
        assertEquals("color", type.codigo);
        assertEquals("Cambio de color", type.nombre);
        assertEquals("/api/v1/modification-types", server.takeRequest().getPath());
    }

    @Test
    public void savesModificationsAndDescriptionInTheDraft() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"id\": 12, \"estado\": \"borrador\", \"modificaciones\": 2}"));
        CompletableFuture<Resultado<Void>> future = new CompletableFuture<>();
        List<PeticionBorrador.Modificacion> modifications = Arrays.asList(
                new PeticionBorrador.Modificacion("color", "Rojo"), new PeticionBorrador.Modificacion("llantas", null));

        orders.updateDraft(12, modifications, "Algo deportivo", future::complete);

        assertTrue(await(future).isOk());
        RecordedRequest request = server.takeRequest();
        assertEquals("PATCH", request.getMethod());
        assertEquals("/api/v1/orders/12", request.getPath());
        assertEquals("{\"modificaciones\":[{\"tipo\":\"color\",\"detalle\":\"Rojo\"},{\"tipo\":\"llantas\"}],"
                + "\"descripcion_cliente\":\"Algo deportivo\"}", request.getBody().readUtf8());
    }

    @Test
    public void uploadsAReferencePhotoForAType() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(201).setBody("{\"id\": 4, \"tipo_modificacion\": "
                + "\"llantas\", \"url\": \"http://x/r\"}"));
        CompletableFuture<Resultado<Referencia>> future = new CompletableFuture<>();

        orders.addReference(12, "llantas", photo(), future::complete);

        Referencia reference = await(future).getData();
        assertEquals(4, reference.id);
        assertEquals("llantas", reference.tipoModificacion);
        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/orders/12/references", request.getPath());
        String body = request.getBody().readUtf8();
        assertTrue(body.contains("name=\"tipo_modificacion\""));
        assertTrue(body.contains("name=\"archivo\"; filename=\"llanta.jpg\""));
    }

    @Test
    public void deletesAReference() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(204));
        CompletableFuture<Resultado<Void>> future = new CompletableFuture<>();

        orders.deleteReference(12, 4, future::complete);

        assertTrue(await(future).isOk());
        RecordedRequest request = server.takeRequest();
        assertEquals("DELETE", request.getMethod());
        assertEquals("/api/v1/orders/12/references/4", request.getPath());
    }

    @Test
    public void readsTheAvailableDays() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"data\": [{\"fecha\": \"2026-12-15\", \"disponible\": true, "
                + "\"plazas_libres\": 18}]}"));
        CompletableFuture<Resultado<List<DiaDisponible>>> future = new CompletableFuture<>();

        orders.availableDays(LocalDate.of(2026, 12, 15), LocalDate.of(2027, 1, 13), future::complete);

        DiaDisponible day = await(future).getData().get(0);
        assertEquals("2026-12-15", day.fecha);
        assertTrue(day.disponible);
        assertEquals("/api/v1/availability?from=2026-12-15&to=2027-01-13", server.takeRequest().getPath());
    }

    @Test
    public void readsTheSlotsOfADay() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"fecha\": \"2026-12-15\", \"duracion_min\": 30, \"franjas\": "
                + "[{\"inicio\": \"09:00\", \"fin\": \"09:30\", \"libre\": false}]}"));
        CompletableFuture<Resultado<Franjas>> future = new CompletableFuture<>();

        orders.slots(LocalDate.of(2026, 12, 15), future::complete);

        Franjas.Franja slot = await(future).getData().franjas.get(0);
        assertEquals("09:00", slot.inicio);
        assertEquals(false, slot.libre);
        assertEquals("/api/v1/availability/slots?date=2026-12-15", server.takeRequest().getPath());
    }

    @Test
    public void submitsWithTheEntrySlot() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"id\": 12, \"codigo\": \"EV-0012\", \"estado\": \"solicitado\"}"));
        CompletableFuture<Resultado<PedidoEnviado>> future = new CompletableFuture<>();

        orders.submit(12, FranjaEntrada.of(LocalDate.of(2026, 12, 15), "09:00", "09:30"), future::complete);

        assertEquals("solicitado", await(future).getData().estado);
        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/orders/12/submit", request.getPath());
        assertEquals("{\"franja_entrada\":{\"inicio\":\"2026-12-15T09:00:00\",\"fin\":\"2026-12-15T09:30:00\"}}",
                request.getBody().readUtf8());
    }

    @Test
    public void slotTakenComesBackAsItsCode() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(409)
                .setBody("{\"error\": {\"code\": \"SLOT_TAKEN\", \"message\": \"x\"}}"));
        CompletableFuture<Resultado<PedidoEnviado>> future = new CompletableFuture<>();

        orders.submit(12, FranjaEntrada.of(LocalDate.of(2026, 12, 15), "09:00", "09:30"), future::complete);

        assertEquals("SLOT_TAKEN", await(future).getCode());
    }
}
