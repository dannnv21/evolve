package com.evolve.movil.dominio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.evolve.movil.dominio.ValidadorPedido.Fallo;

import org.junit.Test;

/** RF-06: validación del paso 1 al pulsar Continuar. Marca, modelo y matrícula obligatorios; año opcional. */
public class ValidadorPedidoTest {

    private static final int THIS_YEAR = 2026;

    @Test
    public void brandAndModelAreRequired() {
        assertEquals(Fallo.OBLIGATORIO, ValidadorPedido.brand(null));
        assertEquals(Fallo.OBLIGATORIO, ValidadorPedido.brand("  "));
        assertNull(ValidadorPedido.brand("BMW"));
        assertEquals(Fallo.OBLIGATORIO, ValidadorPedido.model(""));
        assertNull(ValidadorPedido.model("M4 Competition"));
    }

    @Test
    public void yearIsOptionalButNumericBetween1950AndThisYear() {
        assertNull(ValidadorPedido.year("", THIS_YEAR));
        assertNull(ValidadorPedido.year(null, THIS_YEAR));
        assertNull(ValidadorPedido.year("1950", THIS_YEAR));
        assertNull(ValidadorPedido.year(" 2026 ", THIS_YEAR));
        assertEquals(Fallo.ANIO_NO_VALIDO, ValidadorPedido.year("1949", THIS_YEAR));
        assertEquals(Fallo.ANIO_NO_VALIDO, ValidadorPedido.year("2027", THIS_YEAR));
        assertEquals(Fallo.ANIO_NO_VALIDO, ValidadorPedido.year("dos mil", THIS_YEAR));
    }

    @Test
    public void yearIsParsedOnlyWhenWritten() {
        assertNull(ValidadorPedido.parseYear(" "));
        assertEquals(Integer.valueOf(2023), ValidadorPedido.parseYear("2023"));
    }

    @Test
    public void plateIsRequiredWithApiLength() {
        assertEquals(Fallo.OBLIGATORIO, ValidadorPedido.plate(""));
        assertEquals(Fallo.MATRICULA_NO_VALIDA, ValidadorPedido.plate("12A"));
        assertEquals(Fallo.MATRICULA_NO_VALIDA, ValidadorPedido.plate("1234567890ABCDEF"));
        assertNull(ValidadorPedido.plate(" 1234 abc "));
        assertNull(ValidadorPedido.plate("1234567890ABCDE"));
    }
}
