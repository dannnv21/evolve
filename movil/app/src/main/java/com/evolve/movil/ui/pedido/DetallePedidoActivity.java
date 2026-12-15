package com.evolve.movil.ui.pedido;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RatingBar;

import androidx.appcompat.app.AppCompatActivity;

import com.evolve.movil.EvolveApp;
import com.evolve.movil.R;
import com.evolve.movil.databinding.ActivityPantallaBinding;
import com.evolve.movil.datos.Resultado;
import com.evolve.movil.datos.api.EvolveApi;
import com.evolve.movil.datos.api.modelo.Gestion;
import com.evolve.movil.datos.api.modelo.Lista;
import com.evolve.movil.dominio.EstadoPedidoUi;
import com.evolve.movil.dominio.TextoPedido;
import com.evolve.movil.ui.comun.CampoTexto;
import com.evolve.movil.ui.comun.ErroresCarga;
import com.evolve.movil.ui.comun.Ui;
import com.evolve.movil.ui.estudio.EstudioIaActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Detalle del pedido (RF-12, RF-13) con sus acciones (RF-14 a RF-17, RF-40): presupuesto, cancelar, reabrir,
 * pago simulado y valoración. Las reglas las decide la API; aquí solo se enseña lo que aplica al estado.
 */
public class DetallePedidoActivity extends AppCompatActivity {

    private static final String EXTRA_ORDER = "pedido";
    private static final List<String> CANCELLABLE = Arrays.asList("borrador", "solicitado", "presupuestado",
            "aceptado", "programado");
    private static final List<String> PAYABLE = Arrays.asList("aceptado", "programado", "en_proceso",
            "esperando_piezas", "listo", "entregado");
    private static final List<String> STUDIO = Arrays.asList("borrador", "solicitado");

    private ActivityPantallaBinding binding;
    private EvolveApi api;
    private int orderId;

    public static Intent intent(Context context, int orderId) {
        return new Intent(context, DetallePedidoActivity.class).putExtra(EXTRA_ORDER, orderId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPantallaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        api = ((EvolveApp) getApplication()).getApi();
        orderId = getIntent().getIntExtra(EXTRA_ORDER, 0);
        binding.botonVolver.setOnClickListener(view -> finish());
        binding.pantalla.refrescar.setOnRefreshListener(this::load);
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        binding.pantalla.refrescar.setRefreshing(true);
        Ui.call(api.getOrder(orderId), result -> {
            binding.pantalla.refrescar.setRefreshing(false);
            LinearLayout root = binding.pantalla.contenido;
            root.removeAllViews();
            if (!result.isOk()) {
                Ui.error(root, getString(ErroresCarga.message(result.getCode())));
                return;
            }
            show(root, result.getData());
        });
    }

    private void show(LinearLayout root, Gestion.PedidoDetalle order) {
        binding.titulo.setText("#" + order.codigo);
        Ui.eyebrow(root, getString(R.string.detalle_eyebrow));
        Ui.h1(root, TextoPedido.vehicle(order.vehiculo));
        Ui.tag(root, order.estado);
        Ui.body(root, getString(R.string.progreso, order.progreso));

        LinearLayout summary = Ui.card(root);
        Ui.h2(summary, getString(R.string.detalle_resumen));
        Ui.row(summary, R.string.paso4_resumen_modificaciones, TextoPedido.modifications(order.modificaciones));
        Ui.row(summary, R.string.paso4_fecha, Ui.date(root, order.fechaPreferida));
        Ui.row(summary, R.string.paso4_resumen_entrada, Ui.date(root, order.fechaEntrada));
        Ui.row(summary, R.string.detalle_entrega, Ui.date(root, order.entregaEstimada));
        if (order.descripcionCliente != null && !order.descripcionCliente.isEmpty()) {
            Ui.body(summary, order.descripcionCliente);
        }
        if (order.motivoRechazoTaller != null) {
            Ui.error(root, getString(R.string.detalle_motivo_rechazo, order.motivoRechazoTaller));
        }

        if (STUDIO.contains(order.estado)) {
            Ui.secondary(root, R.string.paso3_ia_titulo,
                    view -> startActivity(EstudioIaActivity.intent(this, orderId)));
        }
        if (order.presupuesto != null) {
            showQuote(Ui.card(root));
        }
        if (PAYABLE.contains(order.estado)) {
            showPayment(Ui.card(root));
        }
        if ("entregado".equals(order.estado)) {
            showRating(Ui.card(root));
        }
        showTimeline(Ui.card(root));

        if ("rechazado".equals(order.estado)) {
            Ui.button(root, R.string.detalle_reabrir, view -> act(api.reopenOrder(orderId), R.string.detalle_reabierto,
                    () -> startActivity(NuevoPedidoActivity.intent(this, orderId, order.vehiculo.id))));
        }
        if (CANCELLABLE.contains(order.estado)) {
            Ui.secondary(root, R.string.detalle_cancelar, view -> new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.detalle_cancelar_titulo)
                    .setMessage(R.string.detalle_cancelar_texto)
                    .setNegativeButton(R.string.volver, null)
                    .setPositiveButton(R.string.detalle_cancelar, (dialog, which) ->
                            act(api.cancelOrder(orderId, new HashMap<>()), R.string.detalle_cancelado, null))
                    .show());
        }
    }

    private void showQuote(LinearLayout card) {
        Ui.h2(card, getString(R.string.presupuesto_titulo));
        Ui.call(api.quote(orderId), result -> {
            if (!result.isOk()) {
                Ui.body(card, getString(ErroresCarga.message(result.getCode())));
                return;
            }
            Gestion.Presupuesto quote = result.getData();
            for (Gestion.Presupuesto.Linea line : quote.lineas) {
                Ui.row(card, line.descripcion, Ui.money(line.importe));
            }
            Ui.row(card, R.string.presupuesto_base, Ui.money(quote.baseImponible));
            Ui.row(card, R.string.presupuesto_iva, Ui.money(quote.total - quote.baseImponible));
            Ui.row(card, R.string.presupuesto_total, Ui.money(quote.total));
            Ui.row(card, R.string.presupuesto_valido, Ui.date(card, quote.validoHasta));
            Ui.row(card, R.string.presupuesto_estado, getString(quoteState(quote.estado)));
            if ("enviado".equals(quote.estado)) {
                Ui.button(card, R.string.presupuesto_aceptar,
                        view -> act(api.acceptQuote(orderId), R.string.presupuesto_aceptado, null));
                Ui.secondary(card, R.string.presupuesto_rechazar, view -> askReject());
            }
        });
    }

    private void askReject() {
        EditText reason = new EditText(this);
        reason.setHint(R.string.presupuesto_motivo);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.presupuesto_rechazar)
                .setView(reason)
                .setNegativeButton(R.string.volver, null)
                .setPositiveButton(R.string.presupuesto_rechazar, (dialog, which) -> {
                    Map<String, Object> body = new HashMap<>();
                    String text = reason.getText().toString().trim();
                    if (!text.isEmpty()) {
                        body.put("motivo", text);
                    }
                    act(api.rejectQuote(orderId, body), R.string.presupuesto_rechazado, null);
                })
                .show();
    }

    private static int quoteState(String state) {
        if ("aceptado".equals(state)) {
            return R.string.presupuesto_estado_aceptado;
        }
        if ("rechazado".equals(state)) {
            return R.string.presupuesto_estado_rechazado;
        }
        return R.string.presupuesto_estado_enviado;
    }

    private void showPayment(LinearLayout card) {
        Ui.h2(card, getString(R.string.pago_titulo));
        Ui.call(api.payment(orderId), result -> {
            if (!result.isOk()) {
                Ui.body(card, getString(ErroresCarga.message(result.getCode())));
                return;
            }
            Gestion.EstadoPago payment = result.getData();
            Ui.row(card, R.string.presupuesto_total, Ui.money(payment.total));
            Ui.row(card, R.string.pago_pagado, Ui.money(payment.pagado));
            Ui.row(card, R.string.pago_pendiente, Ui.money(payment.pendiente));
            if (payment.pendiente <= 0) {
                Ui.strong(card, getString(R.string.pago_completo));
                return;
            }
            CampoTexto amount = Ui.field(card, R.string.pago_importe,
                    InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL,
                    String.format(java.util.Locale.ROOT, "%.2f", payment.pendiente));
            Ui.body(card, getString(R.string.pago_simulado));
            MaterialButton pay = Ui.button(card, R.string.pago_pagar, null);
            pay.setOnClickListener(view -> {
                double value;
                try {
                    value = Double.parseDouble(amount.getText().replace(',', '.'));
                } catch (NumberFormatException e) {
                    value = 0;
                }
                // LC-10: no se paga más de lo pendiente (la API también lo comprueba).
                if (value <= 0 || value > payment.pendiente + 0.001) {
                    amount.showError(R.string.pago_importe_invalido);
                    return;
                }
                Map<String, Object> body = new HashMap<>();
                body.put("metodo", "simulado");
                body.put("importe", Math.round(value * 100) / 100.0);
                pay.setEnabled(false);
                act(api.pay(orderId, body), R.string.pago_hecho, null);
            });
        });
    }

    private void showRating(LinearLayout card) {
        Ui.h2(card, getString(R.string.valorar_titulo));
        RatingBar stars = new RatingBar(this);
        stars.setNumStars(5);
        stars.setStepSize(1);
        stars.setProgressTintList(getColorStateList(R.color.color_action_primary));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        Ui.call(api.rating(orderId), result -> {
            card.addView(stars, params);
            if (result.isOk()) {
                stars.setRating(result.getData().puntuacion);
                stars.setIsIndicator(true);
                if (result.getData().comentario != null) {
                    Ui.body(card, result.getData().comentario);
                }
                Ui.strong(card, getString(R.string.valorar_hecho));
                return;
            }
            CampoTexto comment = Ui.field(card, R.string.valorar_comentario,
                    InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE, "");
            Ui.button(card, R.string.valorar_enviar, view -> {
                if (stars.getRating() < 1) {
                    Snackbar.make(binding.getRoot(), R.string.valorar_sin_estrellas, Snackbar.LENGTH_SHORT).show();
                    return;
                }
                Map<String, Object> body = new HashMap<>();
                body.put("puntuacion", (int) stars.getRating());
                if (!comment.getText().isEmpty()) {
                    body.put("comentario", comment.getText());
                }
                act(api.rate(orderId, body), R.string.valorar_gracias, null);
            });
        });
    }

    private void showTimeline(LinearLayout card) {
        Ui.h2(card, getString(R.string.detalle_historial));
        Ui.call(api.timeline(orderId), (Resultado<Lista<Gestion.Historial>> result) -> {
            if (!result.isOk()) {
                return;
            }
            List<Gestion.Historial> items = result.getData().data;
            Collections.reverse(items);
            for (Gestion.Historial item : items) {
                Ui.row(card, EstadoPedidoUi.label(item.estado), Ui.date(card, item.fecha));
            }
        });
    }

    /** Lanza una acción; si va bien avisa y recarga (o sigue con next); si no, enseña el motivo de la API. */
    private void act(retrofit2.Call<Object> call, int done, Runnable next) {
        Ui.call(call, result -> {
            if (result.isOk()) {
                Snackbar.make(binding.getRoot(), done, Snackbar.LENGTH_SHORT).show();
                if (next != null) {
                    next.run();
                } else {
                    load();
                }
            } else {
                String message = result.getError() != null && result.getError().message != null
                        ? result.getError().message : getString(ErroresCarga.message(result.getCode()));
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                load();
            }
        });
    }
}
