package com.evolve.movil.ui.pedido;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.evolve.movil.R;
import com.evolve.movil.datos.Resultado;
import com.evolve.movil.dominio.FotosVehiculo;
import com.evolve.movil.dominio.ValidadorPedido;

import org.junit.Test;

/** RF-06 y RF-07: cada fallo tiene su texto, y los errores de la API van al campo o a la foto que toca. */
public class ErroresPedidoTest {

    @Test
    public void everyFieldFailureHasAMessage() {
        assertEquals(R.string.error_obligatorio, ErroresPedido.field(ValidadorPedido.Fallo.OBLIGATORIO));
        assertEquals(R.string.error_anio, ErroresPedido.field(ValidadorPedido.Fallo.ANIO_NO_VALIDO));
        assertEquals(R.string.error_matricula, ErroresPedido.field(ValidadorPedido.Fallo.MATRICULA_NO_VALIDA));
    }

    @Test
    public void plateExistsGoesToThePlateField() {
        assertEquals("matricula", ErroresPedido.fieldOf("PLATE_EXISTS"));
        assertEquals(R.string.error_matricula_existe, ErroresPedido.vehicleMessage("PLATE_EXISTS"));
        assertNull(ErroresPedido.fieldOf("HTTP_500"));
    }

    @Test
    public void vehicleErrorsWithoutFieldAreGeneral() {
        assertEquals(R.string.error_red, ErroresPedido.vehicleMessage(Resultado.SIN_CONEXION));
        assertEquals(R.string.error_servidor, ErroresPedido.vehicleMessage("HTTP_500"));
    }

    @Test
    public void photoFailuresBeforeUploading() {
        assertEquals(R.string.error_foto_grande, ErroresPedido.photo(FotosVehiculo.Fallo.DEMASIADO_GRANDE));
        assertEquals(R.string.error_foto_formato, ErroresPedido.photo(FotosVehiculo.Fallo.NO_ES_IMAGEN));
    }

    @Test
    public void photoErrorsFromTheApi() {
        assertEquals(R.string.error_foto_grande, ErroresPedido.photoApi("FILE_TOO_LARGE"));
        assertEquals(R.string.error_foto_formato, ErroresPedido.photoApi("INVALID_FILE"));
        assertEquals(R.string.error_red, ErroresPedido.photoApi(Resultado.SIN_CONEXION));
        assertEquals(R.string.error_servidor, ErroresPedido.photoApi("HTTP_500"));
    }

    @Test
    public void slotTakenGoesBackToChoosingTheSlot() {
        assertTrue(ErroresPedido.isSlotTaken("SLOT_TAKEN"));
        assertFalse(ErroresPedido.isSlotTaken(Resultado.SIN_CONEXION));
        assertEquals(R.string.error_franja_ocupada, ErroresPedido.submitMessage("SLOT_TAKEN"));
    }

    @Test
    public void submitErrorsKeepTheDialogWithAMessage() {
        assertEquals(R.string.error_red, ErroresPedido.submitMessage(Resultado.SIN_CONEXION));
        assertEquals(R.string.error_servidor, ErroresPedido.submitMessage("HTTP_500"));
    }
}
