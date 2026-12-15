package com.evolve.movil.ui.pedido;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.evolve.movil.R;
import com.evolve.movil.databinding.ActivityExitoBinding;
import com.evolve.movil.ui.MainActivity;
import com.evolve.movil.ui.comun.Campana;

/**
 * Pantalla de éxito tras enviar el pedido (RF-10): sin botón volver ni barra inferior. «Ver mis reservas»
 * abre esa pestaña; el botón atrás del sistema vuelve a Inicio (el asistente ya no tiene sentido).
 */
public class ExitoActivity extends AppCompatActivity {

    private ActivityExitoBinding binding;

    public static Intent intent(Context context) {
        return new Intent(context, ExitoActivity.class);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityExitoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Campana.setUp(this, binding.botonCampana);
        binding.botonReservas.setOnClickListener(button -> open(R.id.nav_reservas));
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                open(R.id.nav_inicio);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        Campana.refresh(this, binding.botonCampana, binding.puntoNoLeidas);
    }

    private void open(int tab) {
        startActivity(MainActivity.intent(this, tab));
        finish();
    }
}
