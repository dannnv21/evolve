package com.evolve.movil.ui.comun;

import android.content.Context;
import android.content.res.TypedArray;
import android.os.Bundle;
import android.os.Parcelable;
import android.text.InputType;
import android.util.AttributeSet;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.evolve.movil.R;

/**
 * Campo de formulario del Figma (componente Field): etiqueta en mayúsculas, valor y, si hay error,
 * borde rojo + icono + mensaje, para que el error nunca dependa solo del color (RNF-05).
 */
public class CampoTexto extends LinearLayout {

    private static final String STATE_SUPER = "super";
    private static final String STATE_TEXT = "texto";
    private static final String STATE_ERROR = "error";

    private final TextView label;
    private final EditText input;
    private final View errorRow;
    private final TextView errorText;
    private boolean hasError;

    public CampoTexto(Context context) {
        this(context, null);
    }

    public CampoTexto(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        int horizontal = getResources().getDimensionPixelSize(R.dimen.field_padding_x);
        int vertical = getResources().getDimensionPixelSize(R.dimen.field_padding_y);
        setPadding(horizontal, vertical, horizontal, vertical);
        LayoutInflater.from(context).inflate(R.layout.view_campo_texto, this, true);

        label = findViewById(R.id.campo_etiqueta);
        input = findViewById(R.id.campo_valor);
        errorRow = findViewById(R.id.campo_error);
        errorText = findViewById(R.id.campo_error_texto);
        // Todos los campos comparten los ids internos, así que el estado (texto y error) lo guarda
        // cada CampoTexto con su propio id (ver onSaveInstanceState).
        input.setSaveEnabled(false);

        TypedArray values = context.obtainStyledAttributes(attrs, R.styleable.CampoTexto);
        label.setText(values.getText(R.styleable.CampoTexto_etiqueta));
        input.setHint(values.getText(R.styleable.CampoTexto_android_hint));
        input.setInputType(values.getInt(R.styleable.CampoTexto_android_inputType, InputType.TYPE_CLASS_TEXT));
        input.setImeOptions(values.getInt(R.styleable.CampoTexto_android_imeOptions, EditorInfo.IME_ACTION_NEXT));
        String hints = values.getString(R.styleable.CampoTexto_android_autofillHints);
        if (hints != null) {
            input.setAutofillHints(hints);
        }
        values.recycle();

        input.setContentDescription(label.getText());
        input.setOnFocusChangeListener((view, focused) -> updateBackground());
        setOnClickListener(view -> input.requestFocus());
        updateBackground();
    }

    public String getText() {
        return input.getText().toString().trim();
    }

    /** La contraseña no se recorta: los espacios cuentan. */
    public String getRawText() {
        return input.getText().toString();
    }

    public void setText(String text) {
        input.setText(text);
    }

    /** Etiqueta puesta desde el código (campos que se crean al vuelo). También es la descripción accesible. */
    public void setLabel(CharSequence text) {
        label.setText(text);
        input.setContentDescription(text);
    }

    public EditText getInput() {
        return input;
    }

    public void showError(@StringRes int message) {
        showError(getContext().getString(message));
    }

    public void showError(String message) {
        hasError = true;
        errorText.setText(message);
        errorRow.setVisibility(VISIBLE);
        input.setContentDescription(label.getText() + ". " + message);
        updateBackground();
    }

    public void clearError() {
        hasError = false;
        errorRow.setVisibility(GONE);
        input.setContentDescription(label.getText());
        updateBackground();
    }

    /** Lleva el foco al campo (por ejemplo, al primer campo con error). */
    public void focus() {
        input.requestFocus();
    }

    @Override
    protected Parcelable onSaveInstanceState() {
        Bundle state = new Bundle();
        state.putParcelable(STATE_SUPER, super.onSaveInstanceState());
        state.putString(STATE_TEXT, input.getText().toString());
        state.putString(STATE_ERROR, hasError ? errorText.getText().toString() : null);
        return state;
    }

    @Override
    protected void onRestoreInstanceState(Parcelable saved) {
        if (!(saved instanceof Bundle)) {
            super.onRestoreInstanceState(saved);
            return;
        }
        Bundle state = (Bundle) saved;
        super.onRestoreInstanceState(state.getParcelable(STATE_SUPER));
        input.setText(state.getString(STATE_TEXT));
        String error = state.getString(STATE_ERROR);
        if (error != null) {
            showError(error);
        }
    }

    @Override
    protected void dispatchSaveInstanceState(SparseArray<Parcelable> container) {
        dispatchFreezeSelfOnly(container);
    }

    @Override
    protected void dispatchRestoreInstanceState(SparseArray<Parcelable> container) {
        dispatchThawSelfOnly(container);
    }

    private void updateBackground() {
        if (hasError) {
            setBackgroundResource(R.drawable.bg_field_error);
        } else if (input.hasFocus()) {
            setBackgroundResource(R.drawable.bg_field_focus);
        } else {
            setBackgroundResource(R.drawable.bg_field);
        }
    }
}
