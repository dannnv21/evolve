package com.evolve.movil.ui.pedido;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.evolve.movil.R;
import com.evolve.movil.databinding.ActivityNuevoPedidoBinding;
import com.evolve.movil.ui.comun.Campana;

/** Nuevo pedido (RF-06 a RF-10): cabecera, stepper y un fragmento por paso (T8 y T9). */
public class NuevoPedidoActivity extends AppCompatActivity {

    private ActivityNuevoPedidoBinding binding;
    private NuevoPedidoViewModel model;

    public static Intent intent(Context context) {
        return new Intent(context, NuevoPedidoActivity.class);
    }

    /** RF-40: edita un borrador que ya existe (un pedido rechazado y reabierto) desde el paso 2. */
    public static Intent intent(Context context, int orderId, int vehicleId) {
        return intent(context).putExtra("pedido", orderId).putExtra("vehiculo", vehicleId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNuevoPedidoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        model = new ViewModelProvider(this).get(NuevoPedidoViewModel.class);
        if (savedInstanceState == null && getIntent().hasExtra("pedido")) {
            model.resume(getIntent().getIntExtra("pedido", 0), getIntent().getIntExtra("vehiculo", 0));
        }

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!model.back()) {
                    finish();
                }
            }
        });
        binding.botonVolver.setOnClickListener(view -> getOnBackPressedDispatcher().onBackPressed());
        Campana.setUp(this, binding.botonCampana);
        model.getStep().observe(this, this::showStep);
        // RF-10: enviado, se pasa a la pantalla de éxito y el asistente se cierra.
        new ViewModelProvider(this).get(DisenoPedidoViewModel.class).getSent().observe(this, sent -> {
            if (sent != null) {
                startActivity(ExitoActivity.intent(this));
                finish();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        Campana.refresh(this, binding.botonCampana, binding.puntoNoLeidas);
    }

    private void showStep(int step) {
        binding.stepper.setStep(step);
        String tag = "paso_" + step;
        if (getSupportFragmentManager().findFragmentByTag(tag) != null) {
            return;
        }
        Fragment fragment = createStep(step);
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.contenedor_paso, fragment, tag)
                .commit();
    }

    private static Fragment createStep(int step) {
        switch (step) {
            case 2:
                return new Paso2FotosFragment();
            case 3:
                return new Paso3ModificacionesFragment();
            case 4:
                return new Paso4FechaFragment();
            default:
                return new Paso1VehiculoFragment();
        }
    }
}
