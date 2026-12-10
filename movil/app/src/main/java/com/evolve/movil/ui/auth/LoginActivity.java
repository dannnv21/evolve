package com.evolve.movil.ui.auth;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.StringRes;

import com.evolve.movil.databinding.ActivityLoginBinding;
import com.evolve.movil.dominio.ValidadorCuenta;
import com.google.android.material.snackbar.Snackbar;

import java.util.Collections;

/** Inicio de sesión (RF-02, Figma Login/Mobile). */
public class LoginActivity extends PantallaAcceso {

    private static final String EXTRA_MESSAGE = "mensaje";

    private ActivityLoginBinding binding;

    /** Abre el login borrando las demás pantallas y, si se pasa, muestra un mensaje (sesión caducada, contraseña cambiada). */
    public static Intent intent(Context context, @StringRes int message) {
        Intent intent = new Intent(context, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        if (message != 0) {
            intent.putExtra(EXTRA_MESSAGE, message);
        }
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setUpForm(binding.avisoError, binding.botonEntrar, binding.campoContrasena, this::submit);
        binding.enlaceRegistro.setOnClickListener(view -> startActivity(new Intent(this, RegistroActivity.class)));
        binding.enlaceOlvidada.setOnClickListener(view ->
                startActivity(RecuperarActivity.intent(this, binding.campoEmail.getText())));

        int message = getIntent().getIntExtra(EXTRA_MESSAGE, 0);
        if (message != 0 && savedInstanceState == null) {
            Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
        }
    }

    private void submit() {
        String email = binding.campoEmail.getText();
        String password = binding.campoContrasena.getRawText();
        boolean valid = ErroresFormulario.check(
                binding.campoEmail, ValidadorCuenta.email(email),
                binding.campoContrasena, ValidadorCuenta.required(password));
        if (!valid) {
            return;
        }
        setBusy(true);
        auth().login(email, password, result -> {
            if (isGone()) {
                return;
            }
            setBusy(false);
            if (result.isOk()) {
                openHome();
            } else if (!showFieldErrors(result.getError(),
                    Collections.singletonMap("email", binding.campoEmail))) {
                // Sin decir si falla el email o la contraseña (RF-02).
                showFormError(ErroresFormulario.general(result.getCode()));
            }
        });
    }
}
