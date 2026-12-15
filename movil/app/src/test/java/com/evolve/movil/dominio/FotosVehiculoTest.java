package com.evolve.movil.dominio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.evolve.movil.dominio.FotosVehiculo.Fallo;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** RF-07: hasta 5 fotos, solo imágenes JPG, PNG o WEBP de hasta 10 MB, y un ángulo por foto. */
public class FotosVehiculoTest {

    private static final long TEN_MB = 10L * 1024 * 1024;

    @Test
    public void imagesUpTo10MbAreAccepted() {
        assertNull(FotosVehiculo.check(TEN_MB, "image/jpeg"));
        assertNull(FotosVehiculo.check(1, "image/png"));
        assertNull(FotosVehiculo.check(1, "image/webp"));
    }

    @Test
    public void biggerThan10MbIsRejected() {
        assertEquals(Fallo.DEMASIADO_GRANDE, FotosVehiculo.check(TEN_MB + 1, "image/jpeg"));
    }

    @Test
    public void onlyImagesTheApiAccepts() {
        assertEquals(Fallo.NO_ES_IMAGEN, FotosVehiculo.check(1, "application/pdf"));
        assertEquals(Fallo.NO_ES_IMAGEN, FotosVehiculo.check(1, "image/gif"));
        assertEquals(Fallo.NO_ES_IMAGEN, FotosVehiculo.check(1, null));
    }

    @Test
    public void atMostFivePhotos() {
        assertEquals(5, FotosVehiculo.MAX_PHOTOS);
        assertTrue(FotosVehiculo.canAdd(4));
        assertFalse(FotosVehiculo.canAdd(5));
        assertEquals(3, FotosVehiculo.free(2));
        assertEquals(0, FotosVehiculo.free(7));
    }

    @Test
    public void recommendedAnglesComeFirst() {
        assertEquals(Arrays.asList("frontal", "trasera", "lateral_izq", "lateral_der",
                        "frontal_izq", "frontal_der", "trasera_izq", "trasera_der"),
                FotosVehiculo.freeAngles(Collections.emptyList()));
    }

    @Test
    public void anglesWithPhotoAreNotOffered() {
        assertEquals(Arrays.asList("trasera", "lateral_der", "frontal_izq", "frontal_der", "trasera_izq",
                        "trasera_der"),
                FotosVehiculo.freeAngles(Arrays.asList("frontal", "lateral_izq")));
    }
}
