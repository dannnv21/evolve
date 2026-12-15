package com.evolve.movil.dominio;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;

import com.evolve.movil.R;

/**
 * RF-12 y plan, sección 5: cómo se enseña cada estado del pedido. El código de la API no se traduce;
 * la etiqueta sí (strings.xml). Solo traduce estados: las reglas de cambio de estado están en la API.
 */
public final class EstadoPedidoUi {

    /** Códigos de estado de la API (ORDER_STATES). */
    public static final String[] STATES = {"borrador", "solicitado", "presupuestado", "aceptado", "rechazado",
            "programado", "en_proceso", "esperando_piezas", "listo", "entregado", "cancelado"};

    /** Tono del StatusTag de Figma: color de fondo y del texto. */
    public enum Tono {
        EDITING(R.color.color_status_editing, R.color.color_text_on_action),
        QUOTE(R.color.color_status_quote, R.color.color_text_on_action),
        DROP_OFF(R.color.color_status_dropoff, R.color.color_text_on_action),
        WORKING(R.color.color_status_working, R.color.color_text_on_action),
        READY(R.color.color_status_ready, R.color.color_text_on_action),
        DONE(R.color.color_status_done, R.color.color_text_done),
        DANGER(R.color.color_bg_danger, R.color.color_text_danger);

        @ColorRes
        public final int background;
        @ColorRes
        public final int text;

        Tono(@ColorRes int background, @ColorRes int text) {
            this.background = background;
            this.text = text;
        }
    }

    private EstadoPedidoUi() {
    }

    @StringRes
    public static int label(String state) {
        if (state == null) {
            return R.string.estado_desconocido;
        }
        switch (state) {
            case "borrador": return R.string.estado_borrador;
            case "solicitado": return R.string.estado_solicitado;
            case "presupuestado": return R.string.estado_presupuestado;
            case "aceptado":
            case "programado": return R.string.estado_pendiente;
            case "en_proceso": return R.string.estado_en_proceso;
            case "esperando_piezas": return R.string.estado_esperando_piezas;
            case "listo": return R.string.estado_listo;
            case "entregado": return R.string.estado_entregado;
            case "rechazado": return R.string.estado_rechazado;
            case "cancelado": return R.string.estado_cancelado;
            default: return R.string.estado_desconocido;
        }
    }

    public static Tono tone(String state) {
        if (state == null) {
            return Tono.DONE;
        }
        switch (state) {
            case "borrador": return Tono.EDITING;
            case "solicitado":
            case "presupuestado": return Tono.QUOTE;
            case "aceptado":
            case "programado": return Tono.DROP_OFF;
            case "en_proceso":
            case "esperando_piezas": return Tono.WORKING;
            case "listo": return Tono.READY;
            case "rechazado":
            case "cancelado": return Tono.DANGER;
            default: return Tono.DONE;
        }
    }
}
