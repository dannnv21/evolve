package com.evolve.movil.ui.pedido;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.evolve.movil.R;
import com.evolve.movil.databinding.FragmentPaso3ModificacionesBinding;
import com.evolve.movil.databinding.ItemDetalleModificacionBinding;
import com.evolve.movil.databinding.ItemTipoModificacionBinding;
import com.evolve.movil.datos.Resultado;
import com.evolve.movil.datos.api.modelo.TipoModificacion;
import com.evolve.movil.dominio.SeleccionModificaciones;
import com.evolve.movil.ui.comun.ErroresCarga;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Paso 3 (RF-08): tipos del catálogo en tarjetas de selección múltiple, un detalle y una foto de
 * referencia por tipo elegido, descripción libre y el banner de IA. Hace falta al menos un tipo.
 */
public class Paso3ModificacionesFragment extends Fragment {

    private static final int COLUMNS = 2;

    private FragmentPaso3ModificacionesBinding binding;
    private NuevoPedidoViewModel order;
    private DisenoPedidoViewModel model;
    private ActivityResultLauncher<PickVisualMediaRequest> picker;
    /** Bloque de detalle de cada tipo elegido, para refrescar solo su foto. */
    private final Map<String, ItemDetalleModificacionBinding> detailViews = new HashMap<>();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        picker = registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
            Integer orderId = order.getOrderId();
            if (uri != null && orderId != null) {
                model.referencePicked(orderId, uri);
            }
        });
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPaso3ModificacionesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        order = new ViewModelProvider(requireActivity()).get(NuevoPedidoViewModel.class);
        model = new ViewModelProvider(requireActivity()).get(DisenoPedidoViewModel.class);
        binding.eyebrow.setText(getString(R.string.nuevo_paso, 3, StepperView.STEPS));
        binding.campoDescripcion.getInput().setMinLines(3);
        if (savedInstanceState == null) {
            binding.campoDescripcion.setText(model.getDescription());
        }
        binding.campoDescripcion.getInput().addTextChangedListener(new Escritura(model::setDescription));
        // RF-21: el Estudio IA llega en la T10.
        binding.bannerIa.setOnClickListener(banner -> {
            Integer orderId = order.getOrderId();
            if (orderId != null) {
                startActivity(com.evolve.movil.ui.estudio.EstudioIaActivity.intent(requireContext(), orderId));
            }
        });
        binding.botonContinuar.setOnClickListener(button -> {
            binding.avisoError.getRoot().setVisibility(View.GONE);
            Integer orderId = order.getOrderId();
            if (orderId != null) {
                model.saveModifications(orderId, order::next);
            }
        });

        model.getTypes().observe(getViewLifecycleOwner(), this::showTypes);
        model.getReferences().observe(getViewLifecycleOwner(), references -> {
            for (Map.Entry<String, ItemDetalleModificacionBinding> entry : detailViews.entrySet()) {
                showReference(entry.getKey(), entry.getValue(), references.get(entry.getKey()));
            }
        });
        model.isBusy().observe(getViewLifecycleOwner(), busy -> {
            binding.botonContinuar.setEnabled(!busy);
            binding.cargando.setVisibility(busy || model.getTypes().getValue() == null ? View.VISIBLE : View.GONE);
        });
        model.getNotice().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                showError(message);
                model.noticeShown();
            }
        });
        model.loadTypes(false);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        detailViews.clear();
        binding = null;
    }

    /** null = cargando. Los nombres los da la API (traducidos cuando la API lo haga, RF-I09). */
    private void showTypes(@Nullable Resultado<List<TipoModificacion>> result) {
        binding.cargando.setVisibility(result == null ? View.VISIBLE : View.GONE);
        binding.tipos.removeAllViews();
        if (result == null) {
            return;
        }
        if (!result.isOk()) {
            showError(ErroresCarga.message(result.getCode()));
            return;
        }
        for (TipoModificacion type : result.getData()) {
            ItemTipoModificacionBinding card = ItemTipoModificacionBinding.inflate(getLayoutInflater(),
                    binding.tipos, false);
            card.nombre.setText(type.nombre);
            card.getRoot().setOnClickListener(view -> {
                Integer orderId = order.getOrderId();
                if (orderId != null) {
                    model.toggle(orderId, type.codigo);
                    markCard(card, type.codigo);
                    showDetails(result.getData());
                    binding.avisoError.getRoot().setVisibility(View.GONE);
                }
            });
            markCard(card, type.codigo);
            place(card.getRoot());
        }
        showDetails(result.getData());
    }

    /** Elegida: borde rojo, fondo rojizo y check; además se anuncia como seleccionada. */
    private void markCard(ItemTipoModificacionBinding card, String code) {
        boolean selected = model.getSelection().isSelected(code);
        card.getRoot().setSelected(selected);
        card.nombre.setSelected(selected);
        card.check.setVisibility(selected ? View.VISIBLE : View.GONE);
    }

    /** Un bloque de detalle por tipo elegido, en el orden del catálogo. */
    private void showDetails(List<TipoModificacion> types) {
        binding.listaDetalles.removeAllViews();
        detailViews.clear();
        SeleccionModificaciones selection = model.getSelection();
        Map<String, ReferenciaUi> references = model.getReferences().getValue();
        for (TipoModificacion type : types) {
            if (!selection.isSelected(type.codigo)) {
                continue;
            }
            ItemDetalleModificacionBinding detail = ItemDetalleModificacionBinding.inflate(getLayoutInflater(),
                    binding.listaDetalles, true);
            // Todos comparten id: su texto lo guarda el ViewModel, no el estado de la vista.
            detail.campoDetalle.setSaveEnabled(false);
            detail.campoDetalle.setLabel(getString(R.string.paso3_detalle, type.nombre));
            detail.campoDetalle.setText(selection.detail(type.codigo));
            detail.campoDetalle.getInput().addTextChangedListener(
                    new Escritura(text -> selection.setDetail(type.codigo, text)));
            detail.botonReferencia.setOnClickListener(button -> {
                model.pickReferenceFor(type.codigo);
                picker.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build());
            });
            detail.botonQuitar.setContentDescription(getString(R.string.paso3_referencia_quitar, type.nombre));
            detail.botonQuitar.setOnClickListener(button -> {
                Integer orderId = order.getOrderId();
                if (orderId != null) {
                    model.removeReference(orderId, type.codigo);
                }
            });
            detailViews.put(type.codigo, detail);
            showReference(type.codigo, detail, references == null ? null : references.get(type.codigo));
        }
    }

    private void showReference(String code, ItemDetalleModificacionBinding detail, @Nullable ReferenciaUi reference) {
        detail.botonReferencia.setVisibility(reference == null ? View.VISIBLE : View.GONE);
        detail.bloqueReferencia.setVisibility(reference == null ? View.GONE : View.VISIBLE);
        if (reference == null) {
            return;
        }
        Glide.with(this).load(reference.image()).centerCrop().into(detail.miniatura);
        detail.subiendo.setVisibility(reference.busy ? View.VISIBLE : View.GONE);
        detail.subiendo.setContentDescription(getString(R.string.paso2_subiendo));
        detail.botonQuitar.setVisibility(reference.busy ? View.INVISIBLE : View.VISIBLE);
        detail.textoError.setVisibility(reference.error != 0 ? View.VISIBLE : View.GONE);
        if (reference.error != 0) {
            detail.textoError.setText(reference.error);
        }
    }

    /** Dos columnas iguales (ancho calculado: con pesos, GridLayout no las iguala si sobra una). */
    private void place(View card) {
        int gap = getResources().getDimensionPixelSize(R.dimen.space_4);
        int page = getResources().getDimensionPixelSize(R.dimen.space_page_x);
        GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED));
        // La rejilla tiene márgenes de -gap: mide el ancho de página más 2·gap.
        params.width = (getResources().getDisplayMetrics().widthPixels - 2 * page + 2 * gap) / COLUMNS - 2 * gap;
        params.height = getResources().getDimensionPixelSize(R.dimen.select_card_height);
        params.setMargins(gap, gap, gap, gap);
        card.setLayoutParams(params);
        binding.tipos.addView(card);
    }

    private void showError(int message) {
        binding.avisoError.avisoErrorTexto.setText(message);
        binding.avisoError.getRoot().setVisibility(View.VISIBLE);
    }

    /** TextWatcher de una sola función: avisa del texto tras cada cambio. */
    static final class Escritura implements TextWatcher {

        interface Destino {
            void onText(String text);
        }

        private final Destino destino;

        Escritura(Destino destino) {
            this.destino = destino;
        }

        @Override
        public void beforeTextChanged(CharSequence text, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence text, int start, int before, int count) {
        }

        @Override
        public void afterTextChanged(Editable text) {
            destino.onText(text.toString());
        }
    }
}
