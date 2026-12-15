package com.evolve.movil.ui.pedido;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.evolve.movil.R;
import com.evolve.movil.databinding.FragmentPaso2FotosBinding;
import com.evolve.movil.databinding.ItemFotoBinding;
import com.evolve.movil.dominio.FotosVehiculo;
import com.evolve.movil.ui.comun.ErroresCarga;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

/**
 * Paso 2 (RF-07): hasta 5 fotos del vehículo, sin comprimir. Sin fotos se ve la zona de subida; con
 * fotos, cuadrícula de 3 columnas con X. Una foto que no vale enseña el motivo en su hueco.
 */
public class Paso2FotosFragment extends Fragment {

    private static final int COLUMNS = 3;

    private FragmentPaso2FotosBinding binding;
    private NuevoPedidoViewModel model;
    private ActivityResultLauncher<PickVisualMediaRequest> picker;
    private AlertDialog angleDialog;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        picker = registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
            if (uri != null) {
                model.photoPicked(uri);
            }
        });
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPaso2FotosBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        model = new ViewModelProvider(requireActivity()).get(NuevoPedidoViewModel.class);
        binding.eyebrow.setText(getString(R.string.nuevo_paso, 2, StepperView.STEPS));
        binding.zonaSubida.setOnClickListener(button -> pick());
        binding.botonContinuar.setOnClickListener(button -> model.next());

        model.getPhotos().observe(getViewLifecycleOwner(), this::render);
        model.isLoadingPhotos().observe(getViewLifecycleOwner(), loading ->
                binding.cargando.setVisibility(loading ? View.VISIBLE : View.GONE));
        model.getPhotosError().observe(getViewLifecycleOwner(), code -> {
            binding.avisoError.getRoot().setVisibility(code == null ? View.GONE : View.VISIBLE);
            if (code != null) {
                binding.avisoError.avisoErrorTexto.setText(ErroresCarga.message(code));
            }
        });
        model.getPending().observe(getViewLifecycleOwner(), this::askAngle);
        model.loadPhotos(false);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (angleDialog != null) {
            angleDialog.setOnDismissListener(null);
            angleDialog.dismiss();
            angleDialog = null;
        }
        binding = null;
    }

    private void pick() {
        if (!FotosVehiculo.canAdd(model.countedPhotos())) {
            return;
        }
        model.photosErrorShown();
        picker.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    /** Diálogo de ángulo: primero los 4 recomendados, y solo los que aún no tienen foto. */
    private void askAngle(@Nullable Uri uri) {
        if (uri == null || angleDialog != null) {
            return;
        }
        List<String> angles = FotosVehiculo.freeAngles(model.takenAngles());
        String[] labels = new String[angles.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = getString(Angulos.label(angles.get(i)));
        }
        angleDialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.paso2_angulo_titulo)
                .setItems(labels, (dialog, which) -> model.upload(angles.get(which)))
                .setNegativeButton(R.string.cancelar, null)
                .setOnDismissListener(dialog -> {
                    angleDialog = null;
                    model.cancelPending();
                })
                .show();
    }

    private void render(List<FotoUi> photos) {
        binding.zonaSubida.setVisibility(photos.isEmpty() ? View.VISIBLE : View.GONE);
        binding.cuadricula.setVisibility(photos.isEmpty() ? View.GONE : View.VISIBLE);
        binding.quedan.setVisibility(photos.isEmpty() ? View.GONE : View.VISIBLE);
        binding.cuadricula.removeAllViews();
        int position = 0;
        for (FotoUi photo : photos) {
            position++;
            addTile(photo, position);
        }
        int counted = model.countedPhotos();
        if (FotosVehiculo.canAdd(counted)) {
            View add = getLayoutInflater().inflate(R.layout.item_foto_anadir, binding.cuadricula, false);
            add.setOnClickListener(view -> pick());
            place(add);
            int free = FotosVehiculo.free(counted);
            binding.quedan.setText(getResources().getQuantityString(R.plurals.paso2_quedan, free, free));
        } else {
            binding.quedan.setText(R.string.paso2_completo);
        }
    }

    private void addTile(FotoUi photo, int position) {
        ItemFotoBinding tile = ItemFotoBinding.inflate(getLayoutInflater(), binding.cuadricula, false);
        Glide.with(this).load(photo.image()).centerCrop().into(tile.miniatura);
        String label = photo.angle == null ? String.valueOf(position) : getString(Angulos.label(photo.angle));
        tile.angulo.setText(label);
        tile.angulo.setVisibility(photo.angle == null ? View.GONE : View.VISIBLE);
        tile.subiendo.setVisibility(photo.busy ? View.VISIBLE : View.GONE);
        tile.subiendo.setContentDescription(getString(R.string.paso2_subiendo));
        tile.bloqueError.setVisibility(photo.error != 0 ? View.VISIBLE : View.GONE);
        if (photo.error != 0) {
            tile.textoError.setText(photo.error);
        }
        tile.botonQuitar.setVisibility(photo.busy ? View.GONE : View.VISIBLE);
        tile.botonQuitar.setContentDescription(getString(R.string.paso2_quitar, label));
        tile.botonQuitar.setOnClickListener(view -> model.remove(photo.key));
        place(tile.getRoot());
    }

    /**
     * Tres columnas iguales con un hueco entre fotos. El ancho se calcula a mano: con pesos, GridLayout
     * reparte solo las columnas que se usan y con 1 o 2 fotos saldrían más anchas.
     */
    private void place(View tile) {
        int gap = getResources().getDimensionPixelSize(R.dimen.space_4);
        int page = getResources().getDimensionPixelSize(R.dimen.space_page_x);
        int width = (getResources().getDisplayMetrics().widthPixels - 2 * page) / COLUMNS - 2 * gap;
        GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED));
        params.width = width;
        params.setMargins(gap, gap, gap, gap);
        tile.setLayoutParams(params);
        binding.cuadricula.addView(tile);
    }
}
