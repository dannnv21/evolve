package com.evolve.movil.ui.comun;

import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.evolve.movil.dominio.EstadoPedidoUi;

/** Pinta un StatusTag (view_status_tag) con la etiqueta y el tono del estado del pedido (RF-12). */
public final class StatusTag {

    private StatusTag() {
    }

    public static void show(TextView tag, String state) {
        EstadoPedidoUi.Tono tone = EstadoPedidoUi.tone(state);
        tag.setText(EstadoPedidoUi.label(state));
        tag.setBackgroundColor(ContextCompat.getColor(tag.getContext(), tone.background));
        tag.setTextColor(ContextCompat.getColor(tag.getContext(), tone.text));
    }
}
