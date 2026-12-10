package com.evolve.movil.dominio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.evolve.movil.dominio.ValidadorCuenta.Fallo;

import org.junit.Test;

/** RF-01: misma regla que la API (8 caracteres, una mayúscula y un número). */
public class ValidadorCuentaTest {

    @Test
    public void requiredFields() {
        assertEquals(Fallo.OBLIGATORIO, ValidadorCuenta.required(null));
        assertEquals(Fallo.OBLIGATORIO, ValidadorCuenta.required("   "));
        assertNull(ValidadorCuenta.required("Alex"));
    }

    @Test
    public void email() {
        assertEquals(Fallo.OBLIGATORIO, ValidadorCuenta.email(""));
        assertEquals(Fallo.EMAIL_NO_VALIDO, ValidadorCuenta.email("alex"));
        assertEquals(Fallo.EMAIL_NO_VALIDO, ValidadorCuenta.email("alex@correo"));
        assertEquals(Fallo.EMAIL_NO_VALIDO, ValidadorCuenta.email("al ex@correo.test"));
        assertNull(ValidadorCuenta.email(" alex@correo.test "));
    }

    @Test
    public void newPasswordFollowsApiRule() {
        assertEquals(Fallo.OBLIGATORIO, ValidadorCuenta.newPassword(""));
        assertEquals(Fallo.CONTRASENA_DEBIL, ValidadorCuenta.newPassword("Corta1"));
        assertEquals(Fallo.CONTRASENA_DEBIL, ValidadorCuenta.newPassword("sinmayuscula1"));
        assertEquals(Fallo.CONTRASENA_DEBIL, ValidadorCuenta.newPassword("SinNumeroNunca"));
        assertNull(ValidadorCuenta.newPassword("Evolve2026!"));
        assertNull(ValidadorCuenta.newPassword("Abcdefg1"));
    }

    @Test
    public void repeatedPasswordMustMatch() {
        assertEquals(Fallo.OBLIGATORIO, ValidadorCuenta.repeatedPassword("Evolve2026!", ""));
        assertEquals(Fallo.NO_COINCIDEN, ValidadorCuenta.repeatedPassword("Evolve2026!", "Evolve2026"));
        assertNull(ValidadorCuenta.repeatedPassword("Evolve2026!", "Evolve2026!"));
    }
}
