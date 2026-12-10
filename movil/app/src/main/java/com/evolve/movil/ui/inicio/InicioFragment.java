package com.evolve.movil.ui.inicio;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.evolve.movil.EvolveApp;
import com.evolve.movil.R;
import com.evolve.movil.databinding.FragmentInicioBinding;
import com.evolve.movil.datos.Resultado;
import com.evolve.movil.datos.api.modelo.Pagina;
import com.evolve.movil.datos.api.modelo.Pedido;
import com.evolve.movil.datos.api.modelo.Usuario;
import com.evolve.movil.dominio.EstadoPedidoUi;
import com.evolve.movil.dominio.TextoPedido;
import com.evolve.movil.ui.MainActivity;
import com.evolve.movil.ui.comun.ErroresCarga;
import com.evolve.movil.ui.pedido.NuevoPedidoActivity;
import com.evolve.movil.ui.comun.StatusTag;

/**
 * Inicio (RF-05): saludo con el nombre, número de reservas, tarjeta del último pedido,
 * «Iniciar nuevo pedido» y accesos rápidos. Se recarga cada vez que se vuelve a ver.
 */
public class InicioFragment extends Fragment {

    private FragmentInicioBinding binding;
    private EvolveApp app;
    /** Número de la carga actual: las respuestas de una carga anterior se ignoran. */
    private int generation;
    /** Llamadas de la carga actual (usuario y pedidos) que aún no han vuelto. */
    private int pending;
    private boolean failed;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentInicioBinding.inflate(inflater, container, false);
        app = (EvolveApp) requireActivity().getApplication();

        binding.botonReintentar.setOnClickListener(view -> load());
        // El detalle del pedido llega en la T11: de momento la tarjeta lleva a Mis reservas.
        binding.tarjetaPedido.setOnClickListener(view -> {
            if (lastOrder != null) {
                startActivity(com.evolve.movil.ui.pedido.DetallePedidoActivity.intent(requireContext(), lastOrder.id));
            }
        });
        binding.rapidoReservas.setOnClickListener(view -> openTab(R.id.nav_reservas));
        // Nuevo pedido (T8) y Estudio IA (T10) aún no existen.
        binding.botonNuevoPedido.setOnClickListener(view -> startActivity(NuevoPedidoActivity.intent(requireContext())));
        // Estudio IA del último pedido si aún se puede diseñar; si no, un pedido nuevo.
        binding.rapidoIa.setOnClickListener(view -> startActivity(lastOrder != null
                && ("borrador".equals(lastOrder.estado) || "solicitado".equals(lastOrder.estado))
                ? com.evolve.movil.ui.estudio.EstudioIaActivity.intent(requireContext(), lastOrder.id)
                : NuevoPedidoActivity.intent(requireContext())));
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) {
            load();
        }
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden && isResumed()) {
            load();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        generation++;
        pending = 0;
    }

    private void load() {
        if (pending > 0) {
            return;
        }
        int current = ++generation;
        pending = 2;
        failed = false;
        binding.bloqueError.setVisibility(View.GONE);
        // La barra solo sale la primera vez; al volver se ve lo de antes mientras se actualiza.
        boolean firstLoad = binding.saludo.getText().length() == 0;
        binding.cargando.setVisibility(firstLoad ? View.VISIBLE : View.GONE);

        app.getAuth().me(result -> {
            if (current == generation) {
                showUser(result);
            }
        });
        app.getOrders().latest(result -> {
            if (current == generation) {
                showOrders(result);
            }
        });
    }

    private void showUser(Resultado<Usuario> result) {
        if (result.isOk()) {
            binding.saludo.setText(getString(R.string.inicio_saludo, result.getData().nombre));
        }
        finish(result);
    }

    private void showOrders(Resultado<Pagina<Pedido>> result) {
        if (result.isOk()) {
            Pagina<Pedido> page = result.getData();
            binding.numeroReservas.setText(
                    getResources().getQuantityString(R.plurals.inicio_reservas, page.total, page.total));
            boolean hasOrder = page.data != null && !page.data.isEmpty();
            binding.tarjetaPedido.setVisibility(hasOrder ? View.VISIBLE : View.GONE);
            binding.tarjetaSinPedidos.setVisibility(hasOrder ? View.GONE : View.VISIBLE);
            if (hasOrder) {
                showLastOrder(page.data.get(0));
            }
        }
        finish(result);
    }

    private void showLastOrder(Pedido order) {
        lastOrder = order;
        StatusTag.show(binding.estadoPedido.estado, order.estado);
        binding.codigoPedido.setText(getString(R.string.codigo_pedido, order.codigo));
        String vehicle = TextoPedido.vehicle(order.vehiculo);
        binding.vehiculoPedido.setText(vehicle);
        String changes = TextoPedido.modifications(order.modificaciones);
        binding.cambiosPedido.setText(changes);
        binding.cambiosPedido.setVisibility(changes.isEmpty() ? View.GONE : View.VISIBLE);
        binding.progresoPedido.setProgress(order.progreso);
        binding.porcentajePedido.setText(getString(R.string.inicio_porcentaje, order.progreso));
        binding.tarjetaPedido.setContentDescription(getString(R.string.inicio_abrir_pedido, order.codigo)
                + ". " + getString(EstadoPedidoUi.label(order.estado)) + ". " + vehicle + ". " + changes);

        if (order.vehiculo == null) {
            Glide.with(this).clear(binding.fotoPedido);
            return;
        }
        int current = generation;
        app.getOrders().coverPhoto(order.vehiculo.id, result -> {
            if (current != generation) {
                return;
            }
            String url = result.isOk() ? result.getData() : null;
            if (url == null) {
                Glide.with(this).clear(binding.fotoPedido);
            } else {
                Glide.with(this).load(url).centerCrop().into(binding.fotoPedido);
            }
        });
    }

    /** Cuando acaban las dos llamadas, quita la barra o enseña el error con «Reintentar». */
    private void finish(Resultado<?> result) {
        if (!result.isOk() && !failed) {
            failed = true;
            binding.avisoError.avisoErrorTexto.setText(ErroresCarga.message(result.getCode()));
            binding.avisoError.getRoot().setVisibility(View.VISIBLE);
            binding.bloqueError.setVisibility(View.VISIBLE);
        }
        pending--;
        if (pending == 0) {
            binding.cargando.setVisibility(View.GONE);
        }
    }

    private Pedido lastOrder;

    private void openTab(int tab) {
        ((MainActivity) requireActivity()).openTab(tab);
    }


}
