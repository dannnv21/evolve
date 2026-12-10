package com.evolve.movil.datos;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;

/** Foto elegida con el selector del sistema. Nombre, tipo y tamaño se leen del propio archivo. */
public final class ArchivoUri implements ArchivoLocal {

    private static final String DEFAULT_NAME = "foto";

    private final ContentResolver resolver;
    private final Uri uri;
    private final String name;
    private final String mime;
    private final long size;

    public ArchivoUri(ContentResolver resolver, Uri uri) {
        this.resolver = resolver;
        this.uri = uri;
        this.mime = resolver.getType(uri);
        String foundName = null;
        long foundSize = -1;
        try (Cursor cursor = resolver.query(uri, new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE},
                null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                foundName = cursor.isNull(0) ? null : cursor.getString(0);
                foundSize = cursor.isNull(1) ? -1 : cursor.getLong(1);
            }
        }
        this.name = foundName == null ? DEFAULT_NAME : foundName;
        this.size = foundSize;
    }

    public Uri getUri() {
        return uri;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public String mime() {
        return mime;
    }

    /** -1 si el sistema no lo dice: entonces lo comprueba solo la API. */
    @Override
    public long size() {
        return size;
    }

    @Override
    public InputStream open() throws IOException {
        InputStream input = resolver.openInputStream(uri);
        if (input == null) {
            throw new FileNotFoundException(uri.toString());
        }
        return input;
    }
}
