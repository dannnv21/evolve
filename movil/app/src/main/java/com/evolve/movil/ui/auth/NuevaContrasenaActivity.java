package com.evolve.movil.ui.auth;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import com.evolve.movil.R;
import com.evolve.movil.databinding.ActivityNuevaContrasenaBinding;
import com.evolve.movil.dominio.ValidadorCuenta;
import com.evolve.movil.ui.comun.CampoTexto;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fijar la contraseña nueva (RF-03). Se abre desde el enlace del correo:
 * evolve://reset-password?token=… (FRONTEND_RESET_URL en el .env de la API).
 */
public class NuevaContrasenaActivity extends PantallaAcceso {

    private ActivityNuevaContrasenaBinding binding;
    private String token;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNuevaContrasenaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setUpForm(binding.avisoError, binding.botonGuardar, binding.campoRepetir, this::submit);
        binding.botonPedirOtro.setOnClickListener(view -> {
            startActivity(RecuperarActivity.intent(this, null));
            finish();
        });

        Uri link = getIntent().getData();
        token = link == null ? null : link.getQueryParameter("token");
        if (token == null || token.trim().isEmpty()) {
            showExpired();
        }
    }

    private void submit() {
        String password = binding.campoContrasena.getRawText();
        String repeated = binding.campoRepetir.getRawText();
        boolean valid = ErroresFormulario.check(
                binding.campoContrasena, ValidadorCuenta.newPassword(password),
                binding.campoRepetir, ValidadorCuenta.repeatedPassword(password, repeated));
        if (!valid) {
            return;
        }
        setBusy(true);
        auth().resetPassword(token, password, repeated, result -> {
            if (isGone()) {
                return;
            }
            setBusy(false);
            if (result.isOk()) {
                startActivity(LoginActivity.intent(this, R.string.nueva_hecha));
                finish();
            } else if ("TOKEN_EXPIRED".equals(result.getCode())) {
                showExpired();
            } else if (!showFieldErrors(result.getError(), fieldsByApiName())) {
                showFormError(ErroresFormulario.general(result.getCode()));
            }
        });
    }

    /** Enlace caducado, ya usado o sin token: no se puede cambiar, se ofrece pedir otro. */
    private void showExpired() {
        showFormError(R.string.nueva_enlace_caducado);
        binding.campoContrasena.setVisibility(View.GONE);
        binding.campoRepetir.setVisibility(View.GONE);
        binding.botonGuardar.setVisibility(View.GONE);
        binding.botonPedirOtro.setVisibility(View.VISIBLE);
    }

    private Map<String, CampoTexto> fieldsByApiName() {
        Map<String, CampoTexto> fields = new LinkedHashMap<>();
        fields.put("password", binding.campoContrasena);
        fields.put("password_repetida", binding.campoRepetir);
        return fields;
    }
}
