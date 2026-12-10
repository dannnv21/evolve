package com.evolve.movil.ui.pedido;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.evolve.movil.R;
import com.evolve.movil.databinding.DialogConfirmarBinding;
import com.evolve.movil.dominio.FranjaEntrada;
import com.evolve.movil.ui.comun.FormatoFecha;

import java.util.Locale;

/**
 * Overlay/ConfirmRequest (RF-10). «Enviar solicitud» se deshabilita mientras se envía. Si falla la red, el
 * diálogo sigue abierto con el mensaje (LC-02). Si la franja se ocupó (SLOT_TAKEN), se cierra y el paso 4
 * vuelve a pedir hora.
 */
public class ConfirmarDialog extends DialogFragment {

    private DialogConfirmarBinding binding;
    private NuevoPedidoViewModel order;
    private DisenoPedidoViewModel model;

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        order = new ViewModelProvider(requireActivity()).get(NuevoPedidoViewModel.class);
        model = new ViewModelProvider(requireActivity()).get(DisenoPedidoViewModel.class);
        binding = DialogConfirmarBinding.inflate(getLayoutInflater());

        Dialog dialog = new Dialog(requireContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(binding.getRoot());
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int margin = getResources().getDimensionPixelSize(R.dimen.space_20);
            window.setLayout(getResources().getDisplayMetrics().widthPixels - 2 * margin,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        binding.filaVehiculo.etiqueta.setText(R.string.paso4_resumen_vehiculo);
        binding.filaVehiculo.valor.setText(order.vehicleName());
        binding.filaFecha.etiqueta.setText(R.string.paso4_fecha);
        FranjaEntrada slot = model.getChosenSlot().getValue();
        if (slot != null) {
            Locale locale = getResources().getConfiguration().getLocales().get(0);
            binding.filaFecha.valor.setText(getString(R.string.fecha_y_hora,
                    FormatoFecha.date(slot.date(), locale), slot.startTime()));
        }
        binding.botonRevisar.setOnClickListener(button -> dismiss());
        binding.botonEnviar.setOnClickListener(button -> {
            Integer orderId = order.getOrderId();
            if (orderId != null) {
                model.send(orderId);
            }
        });
        observe();
        return dialog;
    }

    /** Una sola vez por diálogo: el dueño es el propio diálogo, así no se duplican al volver a la app. */
    private void observe() {
        model.isSending().observe(this, sending -> {
            binding.botonEnviar.setEnabled(!sending);
            binding.botonRevisar.setEnabled(!sending);
            setCancelable(!sending);
            if (sending) {
                binding.avisoError.getRoot().setVisibility(View.GONE);
            }
        });
        model.getSendError().observe(this, message -> {
            binding.avisoError.getRoot().setVisibility(message == null ? View.GONE : View.VISIBLE);
            if (message != null) {
                binding.avisoError.avisoErrorTexto.setText(message);
            }
        });
        model.getSlotTaken().observe(this, taken -> {
            if (taken) {
                model.slotTakenShown();
                dismiss();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
