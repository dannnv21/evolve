package com.evolve.movil.ui.pedido;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.evolve.movil.R;
import com.evolve.movil.databinding.FragmentPaso1VehiculoBinding;
import com.evolve.movil.databinding.ItemVehiculoBinding;
import com.evolve.movil.datos.Resultado;
import com.evolve.movil.datos.api.modelo.ErrorApi;
import com.evolve.movil.datos.api.modelo.Vehiculo;
import com.evolve.movil.dominio.TextoPedido;
import com.evolve.movil.dominio.ValidadorPedido;
import com.evolve.movil.ui.comun.CampoTexto;
import com.evolve.movil.ui.comun.ErroresCarga;

import java.time.Year;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Paso 1 (RF-06): elegir uno de tus vehículos o añadir otro. La validación salta al pulsar Continuar, con
 * borde, icono y texto, y el foco va al primer campo con error. PLATE_EXISTS se enseña en la matrícula.
 */
public class Paso1VehiculoFragment extends Fragment {

    private FragmentPaso1VehiculoBinding binding;
    private NuevoPedidoViewModel model;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPaso1VehiculoBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        model = new ViewModelProvider(requireActivity()).get(NuevoPedidoViewModel.class);
        binding.eyebrow.setText(getString(R.string.nuevo_paso, 1, StepperView.STEPS));
        binding.botonContinuar.setOnClickListener(button -> submit());
        binding.campoMatricula.getInput().setOnEditorActionListener((input, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        });

        model.getVehicles().observe(getViewLifecycleOwner(), this::showVehicles);
        model.isBusy().observe(getViewLifecycleOwner(), busy -> {
            binding.botonContinuar.setEnabled(!busy);
            binding.cargando.setVisibility(busy ? View.VISIBLE : View.GONE);
        });
        model.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                showError(error);
                model.errorShown();
            }
        });
        model.loadVehicles(false);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    /** null = cargando. Sin vehículos se ve directamente el formulario del Figma. */
    private void showVehicles(@Nullable Resultado<List<Vehiculo>> result) {
        binding.avisoError.getRoot().setVisibility(View.GONE);
        if (result == null) {
            binding.cargando.setVisibility(View.VISIBLE);
            binding.bloqueVehiculos.setVisibility(View.GONE);
            binding.formulario.setVisibility(View.GONE);
            binding.ayuda.setVisibility(View.GONE);
            return;
        }
        binding.cargando.setVisibility(Boolean.TRUE.equals(model.isBusy().getValue()) ? View.VISIBLE : View.GONE);
        if (!result.isOk()) {
            showGeneral(ErroresCarga.message(result.getCode()));
        }
        List<Vehiculo> list = result.isOk() ? result.getData() : null;
        boolean hasVehicles = list != null && !list.isEmpty();
        binding.bloqueVehiculos.setVisibility(hasVehicles ? View.VISIBLE : View.GONE);
        binding.listaVehiculos.removeAllViews();
        if (hasVehicles) {
            for (Vehiculo vehicle : list) {
                addCard(TextoPedido.vehicle(vehicle), TextoPedido.vehicleDetail(vehicle), R.drawable.ic_car_front,
                        vehicle.id);
            }
            addCard(getString(R.string.paso1_anadir_otro), null, R.drawable.ic_plus, null);
        }
        showForm(model.getSelected() == null);
    }

    private void addCard(String name, @Nullable String detail, int icon, @Nullable Integer vehicleId) {
        ItemVehiculoBinding card = ItemVehiculoBinding.inflate(getLayoutInflater(), binding.listaVehiculos, true);
        card.nombre.setText(name);
        card.detalle.setText(detail);
        card.detalle.setVisibility(detail == null ? View.GONE : View.VISIBLE);
        card.icono.setImageResource(icon);
        View root = card.getRoot();
        root.setTag(vehicleId);
        root.setOnClickListener(view -> {
            model.select(vehicleId);
            markSelected();
            showForm(vehicleId == null);
            if (vehicleId == null) {
                binding.campoMarca.focus();
            }
        });
        markSelected();
    }

    /** La elegida lleva borde rojo y check (no solo color). */
    private void markSelected() {
        Integer selected = model.getSelected();
        for (int i = 0; i < binding.listaVehiculos.getChildCount(); i++) {
            View card = binding.listaVehiculos.getChildAt(i);
            Object tag = card.getTag();
            boolean chosen = selected == null ? tag == null : selected.equals(tag);
            card.setSelected(chosen);
            card.findViewById(R.id.check).setVisibility(chosen ? View.VISIBLE : View.INVISIBLE);
        }
    }

    private void showForm(boolean visible) {
        binding.formulario.setVisibility(visible ? View.VISIBLE : View.GONE);
        binding.ayuda.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void submit() {
        binding.avisoError.getRoot().setVisibility(View.GONE);
        Integer selected = model.getSelected();
        if (selected != null) {
            model.continueWith(selected);
            return;
        }
        String marca = binding.campoMarca.getText();
        String modelo = binding.campoModelo.getText();
        String anio = binding.campoAnio.getText();
        String matricula = binding.campoMatricula.getText();
        CampoTexto first = null;
        first = mark(binding.campoMarca, ValidadorPedido.brand(marca), first);
        first = mark(binding.campoModelo, ValidadorPedido.model(modelo), first);
        first = mark(binding.campoAnio, ValidadorPedido.year(anio, Year.now().getValue()), first);
        first = mark(binding.campoMatricula, ValidadorPedido.plate(matricula), first);
        if (first != null) {
            first.focus();
            return;
        }
        model.createVehicle(marca.trim(), modelo.trim(), ValidadorPedido.parseYear(anio), matricula.trim());
    }

    /** Marca o limpia el campo y devuelve el primero con error. */
    private static CampoTexto mark(CampoTexto field, @Nullable ValidadorPedido.Fallo fallo, CampoTexto first) {
        if (fallo == null) {
            field.clearError();
            return first;
        }
        field.showError(ErroresPedido.field(fallo));
        return first == null ? field : first;
    }

    private void showError(ErrorApi error) {
        if ("matricula".equals(ErroresPedido.fieldOf(error.code))) {
            binding.campoMatricula.showError(ErroresPedido.vehicleMessage(error.code));
            binding.campoMatricula.focus();
            return;
        }
        if (error.fields != null && markApiFields(error.fields)) {
            return;
        }
        showGeneral(ErroresPedido.vehicleMessage(error.code));
    }

    /** Error 400 con campos: se marcan los que señala la API (su texto aún no está traducido, TI2). */
    private boolean markApiFields(Map<String, String> fields) {
        Map<String, CampoTexto> byName = new LinkedHashMap<>();
        byName.put("marca", binding.campoMarca);
        byName.put("modelo", binding.campoModelo);
        byName.put("anio", binding.campoAnio);
        byName.put("matricula", binding.campoMatricula);
        CampoTexto first = null;
        for (Map.Entry<String, CampoTexto> entry : byName.entrySet()) {
            if (fields.containsKey(entry.getKey())) {
                entry.getValue().showError(R.string.error_revisa_campo);
                first = first == null ? entry.getValue() : first;
            }
        }
        if (first != null) {
            first.focus();
        }
        return first != null;
    }

    private void showGeneral(int message) {
        binding.avisoError.avisoErrorTexto.setText(message);
        binding.avisoError.getRoot().setVisibility(View.VISIBLE);
    }
}
