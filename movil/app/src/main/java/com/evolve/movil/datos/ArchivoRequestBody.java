package com.evolve.movil.datos;

import androidx.annotation.NonNull;

import java.io.IOException;
import java.io.InputStream;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okio.BufferedSink;
import okio.Okio;
import okio.Source;

/** Sube un {@link ArchivoLocal} leyéndolo a trozos: los bytes van tal cual y no se carga entero en memoria. */
public final class ArchivoRequestBody extends RequestBody {

    private final ArchivoLocal file;

    public ArchivoRequestBody(ArchivoLocal file) {
        this.file = file;
    }

    @Override
    public MediaType contentType() {
        return MediaType.parse(file.mime());
    }

    @Override
    public long contentLength() {
        return file.size();
    }

    @Override
    public void writeTo(@NonNull BufferedSink sink) throws IOException {
        try (InputStream input = file.open(); Source source = Okio.source(input)) {
            sink.writeAll(source);
        }
    }
}
