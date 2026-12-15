package com.evolve.movil.ui.auth;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import com.evolve.movil.R;
import com.evolve.movil.databinding.ActivityRecuperarBinding;
import com.evolve.movil.datos.Resultado;
import com.evolve.movil.dominio.ValidadorCuenta;

/**
 * Pedir el enlace para cambiar la contraseña (RF-03). Se muestra siempre el mismo mensaje,
 * exista o no el email, para no revelar qué cuentas hay.
 */
public class RecuperarActivity extends PantallaAcceso {

    private static final String EXTRA_EMAIL = "email";
    private static final String STATE_SENT = "enviado";

    private ActivityRecuperarBinding binding;
    private boolean sent;

    public static Intent intent(Context context, String email) {
        return new Intent(context, RecuperarActivity.class).putExtra(EXTRA_EMAIL, email);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRecuperarBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setUpForm(binding.avisoError, binding.botonEnviar, binding.campoEmail, this::submit);
        binding.enlaceVolver.setOnClickListener(view -> finish());
        if (savedInstanceState == null) {
            String email = getIntent().getStringExtra(EXTRA_EMAIL);
            if (email != null) {
                binding.campoEmail.setText(email);
            }
        } else if (savedInstanceState.getBoolean(STATE_SENT)) {
            showSent();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_SENT, sent);
    }

    private void submit() {
        String email = binding.campoEmail.getText();
        if (!ErroresFormulario.check(binding.campoEmail, ValidadorCuenta.email(email))) {
            return;
        }
        setBusy(true);
        auth().forgotPassword(email, result -> {
            if (isGone()) {
                return;
            }
            setBusy(false);
            if (result.isOk()) {
                showSent();
            } else if (Resultado.SIN_CONEXION.equals(result.getCode())) {
                showFormError(R.string.error_red);
            } else {
                showFormError(ErroresFormulario.general(result.getCode()));
            }
        });
    }

    private void showSent() {
        sent = true;
        binding.textoExplicacion.setText(R.string.recuperar_enviado);
        binding.textoExplicacion.setTextColor(getColor(R.color.color_text_default));
        binding.campoEmail.setVisibility(View.GONE);
        binding.botonEnviar.setVisibility(View.GONE);
        hideFormError();
    }
}
