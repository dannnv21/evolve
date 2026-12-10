package com.evolve.movil.ui.reservas;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.evolve.movil.EvolveApp;
import com.evolve.movil.R;
import com.evolve.movil.databinding.FragmentPantallaBinding;
import com.evolve.movil.datos.Resultado;
import com.evolve.movil.datos.api.modelo.Pagina;
import com.evolve.movil.datos.api.modelo.Pedido;
import com.evolve.movil.dominio.TextoPedido;
import com.evolve.movil.ui.comun.ErroresCarga;
import com.evolve.movil.ui.comun.Ui;
import com.evolve.movil.ui.pedido.DetallePedidoActivity;

/** Mis reservas (RF-11, RF-12): los pedidos del cliente con filtro por chips y deslizar para refrescar. */
public class ReservasFragment extends Fragment {

    /** Filtros de la API: null (todos), en_curso y finalizadas. */
    private static final String[] FILTERS = {null, "en_curso", "finalizadas"};
    private static final int[] FILTER_LABELS = {R.string.reservas_todas, R.string.reservas_en_curso,
            R.string.reservas_finalizadas};
    private static final int PAGE = 50;

    private FragmentPantallaBinding binding;
    private int filter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPantallaBinding.inflate(inflater, container, false);
        binding.refrescar.setOnRefreshListener(this::load);
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void load() {
        binding.refrescar.setRefreshing(true);
        EvolveApp app = (EvolveApp) requireActivity().getApplication();
        Ui.call(app.getApi().listAllOrders(PAGE, FILTERS[filter]), result -> {
            if (binding != null) {
                binding.refrescar.setRefreshing(false);
                show(result);
            }
        });
    }

    private void show(Resultado<Pagina<Pedido>> result) {
        LinearLayout root = binding.contenido;
        root.removeAllViews();
        Ui.eyebrow(root, getString(R.string.reservas_eyebrow));
        Ui.h1(root, getString(R.string.reservas_titulo));
        LinearLayout chips = Ui.horizontal(root, 16);
        for (int i = 0; i < FILTERS.length; i++) {
            int index = i;
            Ui.chip(chips, getString(FILTER_LABELS[i]), i == filter, view -> {
                filter = index;
                load();
            });
        }
        if (!result.isOk()) {
            Ui.error(root, getString(ErroresCarga.message(result.getCode())));
            return;
        }
        if (result.getData().data.isEmpty()) {
            Ui.body(root, getString(R.string.reservas_vacio));
        }
        for (Pedido order : result.getData().data) {
            LinearLayout card = Ui.card(root);
            card.setClickable(true);
            card.setForeground(requireContext().getDrawable(R.drawable.bg_ripple_card));
            card.setOnClickListener(view -> startActivity(DetallePedidoActivity.intent(requireContext(), order.id)));
            Ui.eyebrow(card, "#" + order.codigo);
            Ui.h2(card, TextoPedido.vehicle(order.vehiculo));
            Ui.body(card, TextoPedido.modifications(order.modificaciones));
            Ui.tag(card, order.estado);
            ProgressBar bar = new ProgressBar(requireContext(), null, android.R.attr.progressBarStyleHorizontal);
            bar.setProgress(order.progreso);
            bar.setProgressTintList(requireContext().getColorStateList(R.color.color_action_primary));
            bar.setContentDescription(getString(R.string.progreso, order.progreso));
            card.addView(bar);
        }
    }
}
