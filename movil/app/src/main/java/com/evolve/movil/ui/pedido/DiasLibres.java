package com.evolve.movil.ui.pedido;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

import com.google.android.material.datepicker.CalendarConstraints;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collection;

/**
 * Calendario del paso 4 (RF-09): solo se pueden elegir los días con franjas libres. El calendario de
 * Material trabaja en milisegundos UTC a medianoche; se guarda como Parcelable para sobrevivir al giro.
 */
final class DiasLibres implements CalendarConstraints.DateValidator {

    public static final Creator<DiasLibres> CREATOR = new Creator<DiasLibres>() {
        @Override
        public DiasLibres createFromParcel(Parcel source) {
            return new DiasLibres(source.createLongArray());
        }

        @Override
        public DiasLibres[] newArray(int size) {
            return new DiasLibres[size];
        }
    };

    private final long[] days;

    private DiasLibres(long[] days) {
        this.days = days;
        Arrays.sort(this.days);
    }

    static DiasLibres of(Collection<LocalDate> free) {
        long[] millis = new long[free.size()];
        int i = 0;
        for (LocalDate day : free) {
            millis[i++] = toMillis(day);
        }
        return new DiasLibres(millis);
    }

    static long toMillis(LocalDate day) {
        return day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }

    static LocalDate toDate(long millis) {
        return java.time.Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate();
    }

    @Override
    public boolean isValid(long date) {
        return Arrays.binarySearch(days, date) >= 0;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        dest.writeLongArray(days);
    }
}
