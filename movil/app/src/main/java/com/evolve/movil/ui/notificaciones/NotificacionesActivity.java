package com.evolve.movil.ui.notificaciones;

import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.evolve.movil.EvolveApp;
import com.evolve.movil.R;
import com.evolve.movil.databinding.ActivityNotificacionesBinding;
import com.evolve.movil.databinding.ItemNotificacionBinding;
import com.evolve.movil.datos.NotificacionRepository;
import com.evolve.movil.datos.Resultado;
import com.evolve.movil.datos.api.modelo.ListaNotificaciones;
import com.evolve.movil.datos.api.modelo.Notificacion;
import com.evolve.movil.dominio.FechaApi;
import com.evolve.movil.ui.MainActivity;
import com.evolve.movil.ui.comun.ErroresCarga;
import com.google.android.material.snackbar.Snackbar;

import java.time.ZoneId;

/**
 * Centro de notificaciones (RF-18): lista de avisos, los no leídos con «Nuevo». Al abrir uno se marca
 * como leído; «Marcar todas como leídas» las marca todas. Las preferencias por tipo van en Perfil (T13).
 */
public class NotificacionesActivity extends AppCompatActivity {

    private ActivityNotificacionesBinding binding;
    private NotificacionRepository notifications;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNotificacionesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        notifications = ((EvolveApp) getApplication()).getNotifications();

        binding.botonVolver.setOnClickListener(view -> finish());
        binding.botonReintentar.setOnClickListener(view -> load());
        binding.botonMarcarTodas.setOnClickListener(view -> markAllRead());
        load();
    }

    private void load() {
        binding.bloqueError.setVisibility(View.GONE);
        binding.cargando.setVisibility(binding.lista.getChildCount() == 0 ? View.VISIBLE : View.GONE);
        notifications.list(result -> {
            if (isDestroyed()) {
                return;
            }
            binding.cargando.setVisibility(View.GONE);
            if (result.isOk()) {
                show(result.getData());
            } else {
                showError(result);
            }
        });
    }

    private void show(ListaNotificaciones list) {
        binding.lista.removeAllViews();
        boolean empty = list.data == null || list.data.isEmpty();
        binding.textoVacio.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.botonMarcarTodas.setVisibility(list.noLeidas > 0 ? View.VISIBLE : View.GONE);
        binding.botonMarcarTodas.setEnabled(true);
        if (empty) {
            return;
        }
        LayoutInflater inflater = getLayoutInflater();
        long now = System.currentTimeMillis();
        for (Notificacion notification : list.data) {
            ItemNotificacionBinding item = ItemNotificacionBinding.inflate(inflater, binding.lista, false);
            item.titulo.setText(notification.titulo);
            item.cuerpo.setText(notification.cuerpo);
            item.cuerpo.setVisibility(notification.cuerpo == null ? View.GONE : View.VISIBLE);
            long when = FechaApi.toMillis(notification.creadoEn, ZoneId.systemDefault(), now);
            if (when < 0) {
                item.cuando.setVisibility(View.GONE);
            } else {
                item.cuando.setText(DateUtils.getRelativeTimeSpanString(when, now, DateUtils.MINUTE_IN_MILLIS));
            }
            showRead(item, notification.leida);

            boolean hasOrder = notification.pedidoId != null;
            item.botonVerPedido.setVisibility(hasOrder ? View.VISIBLE : View.GONE);
            item.botonVerPedido.setOnClickListener(view -> open(notification, item));
            item.getRoot().setOnClickListener(view -> open(notification, item));
            binding.lista.addView(item.getRoot());
        }
    }

    /** Sin leer: etiqueta «Nuevo» y fondo destacado. Leída: solo el borde. */
    private static void showRead(ItemNotificacionBinding item, boolean read) {
        item.etiquetaNuevo.setVisibility(read ? View.GONE : View.VISIBLE);
        item.getRoot().setBackgroundResource(read ? R.drawable.bg_notification_read
                : R.drawable.bg_notification_unread);
    }

    /**
     * Marca el aviso como leído y, si es de un pedido, abre Mis reservas.
     * El detalle del pedido llega en la T11 y entonces se abrirá directamente.
     */
    private void open(Notificacion notification, ItemNotificacionBinding item) {
        if (!notification.leida) {
            notification.leida = true;
            showRead(item, true);
            notifications.markRead(notification.id, result -> { });
        }
        if (notification.pedidoId != null) {
            startActivity(MainActivity.intent(this, R.id.nav_reservas));
            finish();
        } else {
            binding.botonMarcarTodas.setVisibility(anyUnread() ? View.VISIBLE : View.GONE);
        }
    }

    private boolean anyUnread() {
        for (int i = 0; i < binding.lista.getChildCount(); i++) {
            if (binding.lista.getChildAt(i).findViewById(R.id.etiqueta_nuevo).getVisibility() == View.VISIBLE) {
                return true;
            }
        }
        return false;
    }

    private void markAllRead() {
        binding.botonMarcarTodas.setEnabled(false);
        notifications.markAllRead(result -> {
            if (isDestroyed()) {
                return;
            }
            if (result.isOk()) {
                load();
            } else {
                binding.botonMarcarTodas.setEnabled(true);
                Snackbar.make(binding.getRoot(), ErroresCarga.message(result.getCode()), Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void showError(Resultado<?> result) {
        binding.avisoError.avisoErrorTexto.setText(ErroresCarga.message(result.getCode()));
        binding.avisoError.getRoot().setVisibility(View.VISIBLE);
        binding.bloqueError.setVisibility(View.VISIBLE);
    }
}
