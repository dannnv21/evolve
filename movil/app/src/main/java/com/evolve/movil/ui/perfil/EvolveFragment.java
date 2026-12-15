package com.evolve.movil.ui.perfil;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.evolve.movil.EvolveApp;
import com.evolve.movil.R;
import com.evolve.movil.databinding.FragmentPantallaBinding;
import com.evolve.movil.datos.api.modelo.Gestion;
import com.evolve.movil.ui.comun.ErroresCarga;
import com.evolve.movil.ui.comun.Ui;

/** Sección Evolve (RF-20): datos del taller, llamar, escribir y «Cómo llegar» (abre el mapa del móvil). */
public class EvolveFragment extends Fragment {

    private FragmentPantallaBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPantallaBinding.inflate(inflater, container, false);
        binding.refrescar.setOnRefreshListener(this::load);
        load();
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void load() {
        binding.refrescar.setRefreshing(true);
        Ui.call(((EvolveApp) requireActivity().getApplication()).getApi().workshop(), result -> {
            if (binding == null) {
                return;
            }
            binding.refrescar.setRefreshing(false);
            LinearLayout root = binding.contenido;
            root.removeAllViews();
            Ui.eyebrow(root, getString(R.string.taller_eyebrow));
            Ui.h1(root, getString(R.string.taller_titulo));
            if (!result.isOk()) {
                Ui.error(root, getString(ErroresCarga.message(result.getCode())));
                return;
            }
            Gestion.Taller workshop = result.getData();
            Ui.body(root, getString(R.string.taller_texto));
            LinearLayout card = Ui.card(root);
            Ui.h2(card, workshop.nombre);
            Ui.row(card, R.string.taller_direccion, workshop.direccion);
            Ui.row(card, R.string.taller_horario, workshop.horario);
            Ui.row(card, R.string.perfil_telefono, workshop.telefono);
            Ui.row(card, R.string.campo_email, workshop.email);
            Ui.button(root, R.string.taller_como_llegar, view ->
                    open(Uri.parse("geo:0,0?q=" + Uri.encode(workshop.direccion))));
            Ui.secondary(root, R.string.taller_llamar, view -> open(Uri.parse("tel:" + workshop.telefono)));
            Ui.secondary(root, R.string.taller_escribir, view -> open(Uri.parse("mailto:" + workshop.email)));
        });
    }

    private void open(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            // Sin app de mapas: se abre el mapa en el navegador.
            if ("geo".equals(uri.getScheme())) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.openstreetmap.org/search?query="
                        + Uri.encode(uri.getQueryParameter("q")))));
            }
        }
    }
}
