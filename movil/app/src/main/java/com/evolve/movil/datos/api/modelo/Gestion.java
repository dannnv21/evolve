package com.evolve.movil.datos.api.modelo;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Respuestas de la API para reservas, detalle, presupuesto, pago, valoración, Estudio IA, perfil y taller (T10–T13). */
public final class Gestion {

    private Gestion() {
    }

    /** GET /orders/{id}: el resumen de {@link Pedido} con lo que hace falta en el detalle. */
    public static class PedidoDetalle extends Pedido {
        @SerializedName("fecha_preferida")
        public String fechaPreferida;
        @SerializedName("fecha_entrada")
        public String fechaEntrada;
        @SerializedName("entrega_estimada")
        public String entregaEstimada;
        @SerializedName("descripcion_cliente")
        public String descripcionCliente;
        @SerializedName("motivo_rechazo_taller")
        public String motivoRechazoTaller;
        @SerializedName("version_aprobada_id")
        public Integer versionAprobadaId;
        public ResumenPresupuesto presupuesto;
    }

    public static class ResumenPresupuesto {
        public int id;
        public String estado;
        public double total;
    }

    public static class Historial {
        public String estado;
        public int progreso;
        public String nota;
        public String fecha;
    }

    public static class Presupuesto {
        public int id;
        public int numero;
        public String estado;
        @SerializedName("base_imponible")
        public double baseImponible;
        @SerializedName("iva_pct")
        public double ivaPct;
        public double total;
        @SerializedName("valido_hasta")
        public String validoHasta;
        public List<Linea> lineas;

        public static class Linea {
            public String descripcion;
            public double cantidad;
            public double importe;
        }
    }

    public static class EstadoPago {
        public double total;
        public double pagado;
        public double pendiente;
    }

    public static class Valoracion {
        public int puntuacion;
        public String comentario;
    }

    public static class ListaVersiones {
        @SerializedName("version_actual_id")
        public Integer versionActualId;
        public List<Version> data;
    }

    public static class Version {
        public int id;
        public int numero;
        public String peticion;
        public String estado;
        public List<Fotograma> fotogramas;
    }

    public static class Fotograma {
        public String angulo;
        public String url;
    }

    public static class Trabajo {
        @SerializedName("job_id")
        public int jobId;
        @SerializedName("version_id")
        public Integer versionId;
        public String estado;
        public String fase;
        public int progreso;
        public String error;
    }

    public static class Perfil {
        public String nombre;
        public String apellidos;
        public String email;
        public String telefono;
        public String dni;
        @SerializedName("avatar_url")
        public String avatarUrl;
    }

    public static class Taller {
        public String nombre;
        public String email;
        public String telefono;
        public String horario;
        public String direccion;
    }
}
