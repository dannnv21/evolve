package com.evolve.movil.ui.auth;

import android.os.Bundle;

import com.evolve.movil.R;
import com.evolve.movil.databinding.ActivityRegistroBinding;
import com.evolve.movil.datos.AuthRepository;
import com.evolve.movil.dominio.ValidadorCuenta;
import com.evolve.movil.ui.comun.CampoTexto;

import java.util.LinkedHashMap;
import java.util.Map;

/** Registro de cliente (RF-01, Figma Register/Mobile). Al crear la cuenta se inicia la sesión y se abre Inicio. */
public class RegistroActivity extends PantallaAcceso {

    private ActivityRegistroBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegistroBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setUpForm(binding.avisoError, binding.botonCrear, binding.campoRepetir, this::submit);
        binding.enlaceLogin.setOnClickListener(view -> finish());
    }

    private void submit() {
        String nombre = binding.campoNombre.getText();
        String apellidos = binding.campoApellidos.getText();
        String email = binding.campoEmail.getText();
        String password = binding.campoContrasena.getRawText();
        String repeated = binding.campoRepetir.getRawText();
        boolean valid = ErroresFormulario.check(
                binding.campoNombre, ValidadorCuenta.required(nombre),
                binding.campoApellidos, ValidadorCuenta.required(apellidos),
                binding.campoEmail, ValidadorCuenta.email(email),
                binding.campoContrasena, ValidadorCuenta.newPassword(password),
                binding.campoRepetir, ValidadorCuenta.repeatedPassword(password, repeated));
        if (!valid) {
            return;
        }
        setBusy(true);
        auth().register(nombre, apellidos, email, password, repeated, result -> {
            if (isGone()) {
                return;
            }
            setBusy(false);
            if (result.isOk()) {
                openHome();
            } else if (AuthRepository.ACCOUNT_CREATED.equals(result.getCode())) {
                startActivity(LoginActivity.intent(this, R.string.registro_hecho_inicia));
                finish();
            } else if ("EMAIL_EXISTS".equals(result.getCode())) {
                binding.campoEmail.showError(R.string.error_email_existe);
                binding.campoEmail.focus();
            } else if (!showFieldErrors(result.getError(), fieldsByApiName())) {
                showFormError(ErroresFormulario.general(result.getCode()));
            }
        });
    }

    private Map<String, CampoTexto> fieldsByApiName() {
        Map<String, CampoTexto> fields = new LinkedHashMap<>();
        fields.put("nombre", binding.campoNombre);
        fields.put("apellidos", binding.campoApellidos);
        fields.put("email", binding.campoEmail);
        fields.put("password", binding.campoContrasena);
        fields.put("password_repetida", binding.campoRepetir);
        return fields;
    }
}
