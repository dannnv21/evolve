package com.evolve.movil.ui.perfil;

import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.evolve.movil.EvolveApp;
import com.evolve.movil.R;
import com.evolve.movil.databinding.FragmentPantallaBinding;
import com.evolve.movil.datos.ArchivoRequestBody;
import com.evolve.movil.datos.ArchivoUri;
import com.evolve.movil.datos.api.EvolveApi;
import com.evolve.movil.datos.api.modelo.ErrorApi;
import com.evolve.movil.datos.api.modelo.Gestion;
import com.evolve.movil.dominio.FotosVehiculo;
import com.evolve.movil.ui.auth.LoginActivity;
import com.evolve.movil.ui.comun.CampoTexto;
import com.evolve.movil.ui.comun.ErroresCarga;
import com.evolve.movil.ui.comun.Ui;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.HashMap;
import java.util.Map;

import okhttp3.MultipartBody;

/** Perfil (RF-19): datos personales, avatar, cambiar contraseña y cerrar sesión. */
public class PerfilFragment extends Fragment {

    private FragmentPantallaBinding binding;
    private EvolveApi api;
    private ActivityResultLauncher<PickVisualMediaRequest> picker;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        picker = registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::uploadAvatar);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPantallaBinding.inflate(inflater, container, false);
        api = ((EvolveApp) requireActivity().getApplication()).getApi();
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
        Ui.call(api.profile(), result -> {
            if (binding == null) {
                return;
            }
            binding.refrescar.setRefreshing(false);
            LinearLayout root = binding.contenido;
            root.removeAllViews();
            Ui.eyebrow(root, getString(R.string.perfil_eyebrow));
            Ui.h1(root, getString(R.string.perfil_titulo));
            if (!result.isOk()) {
                Ui.error(root, getString(ErroresCarga.message(result.getCode())));
                return;
            }
            show(root, result.getData());
        });
    }

    private void show(LinearLayout root, Gestion.Perfil profile) {
        ImageView avatar = new ImageView(requireContext());
        int size = Ui.dp(root, 88);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
        params.topMargin = Ui.dp(root, 16);
        avatar.setBackgroundResource(R.drawable.bg_vehicle_card);
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avatar.setContentDescription(getString(R.string.perfil_avatar));
        root.addView(avatar, params);
        if (profile.avatarUrl != null) {
            Glide.with(this).load(profile.avatarUrl).circleCrop().into(avatar);
        } else {
            avatar.setImageResource(R.drawable.ic_image_plus);
            avatar.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        }
        Ui.secondary(root, R.string.perfil_cambiar_avatar, view -> picker.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build()));

        LinearLayout data = Ui.card(root);
        Ui.h2(data, getString(R.string.perfil_datos));
        CampoTexto name = Ui.field(data, R.string.campo_nombre, InputType.TYPE_TEXT_FLAG_CAP_WORDS, profile.nombre);
        CampoTexto surname = Ui.field(data, R.string.campo_apellidos, InputType.TYPE_TEXT_FLAG_CAP_WORDS,
                profile.apellidos);
        CampoTexto email = Ui.field(data, R.string.campo_email,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, profile.email);
        CampoTexto phone = Ui.field(data, R.string.perfil_telefono, InputType.TYPE_CLASS_PHONE, profile.telefono);
        CampoTexto dni = Ui.field(data, R.string.perfil_dni, InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS, profile.dni);
        MaterialButton save = Ui.button(data, R.string.perfil_guardar, null);
        save.setOnClickListener(view -> {
            Map<String, Object> body = new HashMap<>();
            put(body, "nombre", name);
            put(body, "apellidos", surname);
            put(body, "email", email);
            put(body, "telefono", phone);
            put(body, "dni", dni);
            save.setEnabled(false);
            Ui.call(api.updateProfile(body), result -> {
                save.setEnabled(true);
                CampoTexto[] fields = {name, surname, email, phone, dni};
                String[] keys = {"nombre", "apellidos", "email", "telefono", "dni"};
                for (CampoTexto field : fields) {
                    field.clearError();
                }
                if (result.isOk()) {
                    message(getString(R.string.perfil_guardado));
                } else if (!showFieldErrors(result.getError(), keys, fields)) {
                    message(errorText(result.getError(), result.getCode()));
                }
            });
        });

        LinearLayout password = Ui.card(root);
        Ui.h2(password, getString(R.string.perfil_contrasena));
        int hidden = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD;
        CampoTexto current = Ui.field(password, R.string.perfil_contrasena_actual, hidden, "");
        CampoTexto fresh = Ui.field(password, R.string.perfil_contrasena_nueva, hidden, "");
        CampoTexto repeat = Ui.field(password, R.string.perfil_contrasena_repetir, hidden, "");
        Ui.button(password, R.string.perfil_cambiar_contrasena, view -> {
            current.clearError();
            fresh.clearError();
            repeat.clearError();
            Map<String, Object> body = new HashMap<>();
            body.put("password_actual", current.getRawText());
            body.put("password_nueva", fresh.getRawText());
            body.put("password_repetida", repeat.getRawText());
            Ui.call(api.changePassword(body), result -> {
                if (result.isOk()) {
                    current.setText("");
                    fresh.setText("");
                    repeat.setText("");
                    message(getString(R.string.perfil_contrasena_cambiada));
                } else if ("WRONG_PASSWORD".equals(result.getCode())) {
                    current.showError(R.string.perfil_contrasena_incorrecta);
                } else if (!showFieldErrors(result.getError(),
                        new String[]{"password_actual", "password_nueva", "password_repetida"},
                        new CampoTexto[]{current, fresh, repeat})) {
                    message(errorText(result.getError(), result.getCode()));
                }
            });
        });

        Ui.secondary(root, R.string.cerrar_sesion, view -> {
            view.setEnabled(false);
            ((EvolveApp) requireActivity().getApplication()).getAuth().logout(result -> {
                if (isAdded()) {
                    startActivity(LoginActivity.intent(requireContext(), 0));
                }
            });
        });
    }

    private static void put(Map<String, Object> body, String key, CampoTexto field) {
        String value = field.getText().trim();
        if (!value.isEmpty()) {
            body.put(key, value);
        }
    }

    /** Errores por campo de la API (400 con fields): cada mensaje en su campo. */
    private static boolean showFieldErrors(@Nullable ErrorApi error, String[] keys, CampoTexto[] fields) {
        if (error == null || error.fields == null || error.fields.isEmpty()) {
            return false;
        }
        boolean shown = false;
        for (int i = 0; i < keys.length; i++) {
            String message = error.fields.get(keys[i]);
            if (message != null) {
                fields[i].showError(message);
                shown = true;
            }
        }
        return shown;
    }

    private String errorText(@Nullable ErrorApi error, String code) {
        return error != null && error.message != null && !"NETWORK".equals(code) ? error.message
                : getString(ErroresCarga.message(code));
    }

    private void uploadAvatar(@Nullable Uri uri) {
        if (uri == null || binding == null) {
            return;
        }
        ArchivoUri file = new ArchivoUri(requireContext().getContentResolver(), uri);
        FotosVehiculo.Fallo fallo = FotosVehiculo.check(file.size(), file.mime());
        if (fallo != null) {
            message(getString(R.string.perfil_avatar_invalido));
            return;
        }
        Ui.call(api.uploadAvatar(MultipartBody.Part.createFormData("archivo", file.name(),
                new ArchivoRequestBody(file))), result -> {
            if (binding == null) {
                return;
            }
            message(result.isOk() ? getString(R.string.perfil_avatar_guardado)
                    : errorText(result.getError(), result.getCode()));
            load();
        });
    }

    private void message(String text) {
        if (binding != null) {
            Snackbar.make(binding.getRoot(), text, Snackbar.LENGTH_LONG).show();
        }
    }
}
