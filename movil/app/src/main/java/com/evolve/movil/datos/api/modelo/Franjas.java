package com.evolve.movil.datos.api.modelo;

import java.util.List;

/** Respuesta de GET /availability/slots: las franjas de entrada de un día. */
public class Franjas {

    public String fecha;
    public List<Franja> franjas;

    public static class Franja {

        /** «09:00» */
        public String inicio;
        public String fin;
        public boolean libre;
    }
}
