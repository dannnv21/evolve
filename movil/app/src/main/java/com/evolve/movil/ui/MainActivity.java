package com.evolve.movil.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.evolve.movil.EvolveApp;
import com.evolve.movil.R;
import com.evolve.movil.databinding.ActivityMainBinding;
import com.evolve.movil.ui.auth.LoginActivity;
import com.evolve.movil.ui.comun.Campana;
import com.evolve.movil.ui.perfil.EvolveFragment;
import com.evolve.movil.ui.perfil.PerfilFragment;
import com.evolve.movil.ui.reservas.ReservasFragment;
import com.evolve.movil.ui.inicio.InicioFragment;

/**
 * Contenedor de la app con la sesión abierta (RF-05): cabecera con la campana de notificaciones,
 * la sección elegida y la barra inferior con Inicio, Reservas, Perfil y Evolve.
 */
public class MainActivity extends AppCompatActivity {

    private static final String EXTRA_TAB = "pestana";

    private ActivityMainBinding binding;

    /** Abre la app en una sección concreta (por ejemplo, Reservas desde una notificación). */
    public static Intent intent(Context context, @IdRes int tab) {
        return new Intent(context, MainActivity.class)
                .putExtra(EXTRA_TAB, tab)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!((EvolveApp) getApplication()).getSession().isLoggedIn()) {
            startActivity(LoginActivity.intent(this, 0));
            finish();
            return;
        }
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        Campana.setUp(this, binding.botonCampana);
        binding.barraInferior.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });
        binding.barraInferior.setOnItemReselectedListener(item -> { });

        if (savedInstanceState == null) {
            openTab(getIntent().getIntExtra(EXTRA_TAB, R.id.nav_inicio));
        } else {
            // Al girar la pantalla, el FragmentManager ya ha recuperado las secciones.
            showTitle(binding.barraInferior.getSelectedItemId());
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (binding != null && intent.hasExtra(EXTRA_TAB)) {
            openTab(intent.getIntExtra(EXTRA_TAB, R.id.nav_inicio));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (binding != null) {
            refreshUnread();
        }
    }

    /** Cambia de sección como si se pulsara su pestaña. */
    public void openTab(@IdRes int tab) {
        if (binding.barraInferior.getSelectedItemId() == tab) {
            showTab(tab);
        } else {
            binding.barraInferior.setSelectedItemId(tab);
        }
    }

    /** Punto rojo de la campana si hay notificaciones sin leer (RF-05, RF-18). */
    private void refreshUnread() {
        Campana.refresh(this, binding.botonCampana, binding.puntoNoLeidas);
    }

    /** Enseña la sección pedida y oculta las demás, sin perder su estado. */
    private void showTab(@IdRes int tab) {
        FragmentManager manager = getSupportFragmentManager();
        String tag = tagOf(tab);
        FragmentTransaction transaction = manager.beginTransaction().setReorderingAllowed(true);
        for (Fragment fragment : manager.getFragments()) {
            if (!tag.equals(fragment.getTag())) {
                transaction.hide(fragment);
            }
        }
        Fragment target = manager.findFragmentByTag(tag);
        if (target == null) {
            transaction.add(R.id.contenedor, createTab(tab), tag);
        } else {
            transaction.show(target);
        }
        transaction.commit();
        showTitle(tab);
    }

    private void showTitle(@IdRes int tab) {
        @StringRes int title = titleOf(tab);
        if (title == 0) {
            binding.tituloSeccion.setText(null);
        } else {
            binding.tituloSeccion.setText(title);
        }
    }

    @NonNull
    private static String tagOf(@IdRes int tab) {
        return "pestana_" + tab;
    }

    /** Inicio no lleva título en la cabecera (Figma); las demás, el nombre de la sección. */
    @StringRes
    private static int titleOf(@IdRes int tab) {
        if (tab == R.id.nav_reservas) {
            return R.string.reservas_titulo;
        } else if (tab == R.id.nav_perfil) {
            return R.string.perfil_titulo;
        } else if (tab == R.id.nav_evolve) {
            return R.string.taller_titulo;
        }
        return 0;
    }

    @NonNull
    private static Fragment createTab(@IdRes int tab) {
        // Reservas llega en la T11 y Perfil y Evolve en la T13.
        if (tab == R.id.nav_reservas) {
            return new ReservasFragment();
        } else if (tab == R.id.nav_perfil) {
            return new PerfilFragment();
        } else if (tab == R.id.nav_evolve) {
            return new EvolveFragment();
        }
        return new InicioFragment();
    }
}
