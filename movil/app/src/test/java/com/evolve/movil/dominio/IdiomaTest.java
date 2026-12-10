package com.evolve.movil.dominio;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Locale;

/** RF-I01 y LC-I01: solo es, en y ca; cualquier otro idioma cae en español. */
public class IdiomaTest {

    @Test
    public void supportedLanguagesAreKept() {
        assertEquals("es", Idioma.code(new Locale("es", "ES")));
        assertEquals("en", Idioma.code(Locale.UK));
        assertEquals("ca", Idioma.code(new Locale("ca", "ES")));
    }

    @Test
    public void otherLanguagesFallBackToSpanish() {
        assertEquals("es", Idioma.code(Locale.FRANCE));
        assertEquals("es", Idioma.code(null));
    }
}
