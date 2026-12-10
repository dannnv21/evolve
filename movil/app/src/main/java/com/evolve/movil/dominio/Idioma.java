package com.evolve.movil.dominio;

import java.util.Locale;

/** Idiomas de la app (spec 002): español (principal y respaldo), inglés y catalán. */
public final class Idioma {

    public static final String ES = "es";
    public static final String EN = "en";
    public static final String CA = "ca";

    private Idioma() {
    }

    /** Código que se manda a la API en Accept-Language. Cualquier otro idioma cae en español (RF-I01, LC-I01). */
    public static String code(Locale locale) {
        if (locale == null) {
            return ES;
        }
        String language = locale.getLanguage();
        if (EN.equals(language) || CA.equals(language)) {
            return language;
        }
        return ES;
    }
}
