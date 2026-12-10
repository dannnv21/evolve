package com.evolve.movil.datos.api.modelo;

import com.google.gson.annotations.SerializedName;

/** Aviso de GET /notifications (RF-18). tipo es un código: estado_pedido, presupuesto, diseno_listo… */
public class Notificacion {

    public long id;
    public String tipo;
    public String titulo;
    public String cuerpo;

    @SerializedName("pedido_id")
    public Integer pedidoId;

    /** Fecha y hora del servidor, sin zona (por ejemplo 2026-12-14T19:06:17). */
    @SerializedName("creado_en")
    public String creadoEn;

    public boolean leida;
}
