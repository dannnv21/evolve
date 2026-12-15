package com.evolve.movil.ui.auth;

import android.content.Intent;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.evolve.movil.EvolveApp;
import com.evolve.movil.databinding.ViewAvisoErrorBinding;
import com.evolve.movil.datos.AuthRepository;
import com.evolve.movil.datos.api.modelo.ErrorApi;
import com.evolve.movil.ui.MainActivity;
import com.evolve.movil.ui.comun.CampoTexto;
import com.google.android.material.button.MaterialButton;

import java.util.Map;

/** Lo que comparten login, registro, recuperar y nueva contraseña. */
abstract class PantallaAcceso extends AppCompatActivity {

    private ViewAvisoErrorBinding aviso;
    private MaterialButton submitButton;

    protected AuthRepository auth() {
        return ((EvolveApp) getApplication()).getAuth();
    }

    /** Engancha el aviso de error, el botón principal y la tecla "Hecho" del último campo. */
    protected void setUpForm(ViewAvisoErrorBinding aviso, MaterialButton submitButton, CampoTexto lastField,
                             Runnable submit) {
        this.aviso = aviso;
        this.submitButton = submitButton;
        submitButton.setOnClickListener(view -> submit.run());
        lastField.getInput().setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit.run();
                return true;
            }
            return false;
        });
    }

    /** Mientras se envía, el botón se deshabilita para no mandar dos veces (RNF-01). */
    protected void setBusy(boolean busy) {
        submitButton.setEnabled(!busy);
        if (busy) {
            hideFormError();
        }
    }

    protected void showFormError(@StringRes int message) {
        aviso.avisoErrorTexto.setText(message);
        aviso.getRoot().setVisibility(View.VISIBLE);
    }

    protected void hideFormError() {
        aviso.getRoot().setVisibility(View.GONE);
    }

    /**
     * Error 400 con campos: marca cada campo que la API señala. El texto de la API aún no está
     * traducido (TI2), así que se muestra un mensaje propio. Devuelve true si marcó alguno.
     */
    protected boolean showFieldErrors(ErrorApi error, Map<String, CampoTexto> fieldsByName) {
        if (error.fields == null) {
            return false;
        }
        CampoTexto first = null;
        for (Map.Entry<String, CampoTexto> entry : fieldsByName.entrySet()) {
            if (error.fields.containsKey(entry.getKey())) {
                entry.getValue().showError(com.evolve.movil.R.string.error_revisa_campo);
                if (first == null) {
                    first = entry.getValue();
                }
            }
        }
        if (first != null) {
            first.focus();
            return true;
        }
        return false;
    }

    /** Abre Inicio y cierra las pantallas de acceso para que "atrás" no vuelva al login. */
    protected void openHome() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /** La respuesta puede llegar después de cerrar la pantalla: entonces no se toca nada. */
    protected boolean isGone() {
        return isFinishing() || isDestroyed();
    }
}
