package com.evolve.movil.datos;

import java.io.IOException;
import java.io.InputStream;

/** Archivo elegido en el móvil (por ejemplo, una foto de la galería) que se sube tal cual, sin comprimir. */
public interface ArchivoLocal {

    String name();

    String mime();

    /** Tamaño en bytes. */
    long size();

    /** Abre el contenido; quien lo lee lo cierra. */
    InputStream open() throws IOException;
}
