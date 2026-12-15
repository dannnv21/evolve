package com.evolve.movil.ui.comun;

import android.text.format.DateFormat;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Fechas como las escribe cada idioma: 15/12/2026 en español y catalán, 12/15/2026 en inglés (EE. UU.). */
public final class FormatoFecha {

    private FormatoFecha() {
    }

    public static String date(LocalDate day, Locale locale) {
        String pattern = DateFormat.getBestDateTimePattern(locale, "ddMMyyyy");
        return DateTimeFormatter.ofPattern(pattern, locale).format(day);
    }
}
