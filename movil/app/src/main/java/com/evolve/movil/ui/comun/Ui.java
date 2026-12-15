package com.evolve.movil.ui.comun;

import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.StringRes;
import androidx.annotation.StyleRes;

import com.evolve.movil.R;
import com.evolve.movil.datos.Resultado;
import com.evolve.movil.datos.RetrofitCallback;
import com.google.android.material.button.MaterialButton;

import java.time.LocalDate;
import java.util.Locale;

import retrofit2.Call;

/**
 * Piezas de interfaz que se repiten en las pantallas de T10–T13 (textos, tarjetas, filas, botones, campos,
 * etiquetas de estado y avisos), con los estilos del diseño. Así cada pantalla se monta en pocas líneas.
 */
public final class Ui {

    private Ui() {
    }

    public static <T> void call(Call<T> call, Resultado.Callback<T> callback) {
        call.enqueue(new RetrofitCallback<>(callback));
    }

    public static TextView text(ViewGroup parent, @StyleRes int style, CharSequence value, int marginTopDp) {
        TextView view = new TextView(parent.getContext());
        view.setTextAppearance(style);
        view.setText(value);
        parent.addView(view, params(parent, marginTopDp));
        return view;
    }

    public static TextView eyebrow(ViewGroup parent, CharSequence value) {
        return text(parent, R.style.TextAppearance_Evolve_Label_Eyebrow, value, 0);
    }

    public static TextView h1(ViewGroup parent, CharSequence value) {
        TextView view = text(parent, R.style.TextAppearance_Evolve_Display_H1, value, 7);
        androidx.core.view.ViewCompat.setAccessibilityHeading(view, true);
        return view;
    }

    public static TextView h2(ViewGroup parent, CharSequence value) {
        TextView view = text(parent, R.style.TextAppearance_Evolve_Display_H2Card, value, 0);
        androidx.core.view.ViewCompat.setAccessibilityHeading(view, true);
        return view;
    }

    public static TextView body(ViewGroup parent, CharSequence value) {
        return text(parent, R.style.TextAppearance_Evolve_Body_Regular, value, 8);
    }

    public static TextView strong(ViewGroup parent, CharSequence value) {
        TextView view = text(parent, R.style.TextAppearance_Evolve_Body_Strong, value, 8);
        view.setTextColor(parent.getContext().getColor(R.color.color_text_default));
        return view;
    }

    public static LinearLayout card(ViewGroup parent) {
        LinearLayout card = new LinearLayout(parent.getContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        int padding = parent.getResources().getDimensionPixelSize(R.dimen.card_padding);
        card.setPadding(padding, padding, padding, padding);
        parent.addView(card, params(parent, 16));
        return card;
    }

    public static void row(ViewGroup parent, @StringRes int label, CharSequence value) {
        row(parent, parent.getContext().getString(label), value);
    }

    public static void row(ViewGroup parent, CharSequence label, CharSequence value) {
        View row = LayoutInflater.from(parent.getContext()).inflate(R.layout.view_fila_resumen, parent, false);
        ((TextView) row.findViewById(R.id.etiqueta)).setText(label);
        ((TextView) row.findViewById(R.id.valor)).setText(value);
        parent.addView(row);
    }

    public static MaterialButton button(ViewGroup parent, @StringRes int text, View.OnClickListener listener) {
        return addButton(parent, R.layout.view_boton, text, listener);
    }

    public static MaterialButton secondary(ViewGroup parent, @StringRes int text, View.OnClickListener listener) {
        return addButton(parent, R.layout.view_boton_secundario, text, listener);
    }

    private static MaterialButton addButton(ViewGroup parent, int layout, @StringRes int text,
                                            View.OnClickListener listener) {
        MaterialButton button = (MaterialButton) LayoutInflater.from(parent.getContext())
                .inflate(layout, parent, false);
        button.setText(text);
        button.setOnClickListener(listener);
        parent.addView(button);
        return button;
    }

    public static CampoTexto field(ViewGroup parent, @StringRes int label, int inputType, String value) {
        CampoTexto field = new CampoTexto(parent.getContext());
        field.setSaveEnabled(false);
        field.setLabel(parent.getContext().getString(label));
        field.getInput().setInputType(inputType == 0 ? InputType.TYPE_CLASS_TEXT : inputType);
        field.setText(value == null ? "" : value);
        parent.addView(field, params(parent, 12));
        return field;
    }

    public static TextView tag(ViewGroup parent, String state) {
        TextView tag = (TextView) LayoutInflater.from(parent.getContext())
                .inflate(R.layout.view_status_tag, parent, false);
        StatusTag.show(tag, state);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(parent, 8);
        parent.addView(tag, params);
        return tag;
    }

    /** Aviso de error (icono + texto, RNF-05). */
    public static View error(ViewGroup parent, CharSequence message) {
        View notice = LayoutInflater.from(parent.getContext()).inflate(R.layout.view_aviso_error, parent, false);
        ((TextView) notice.findViewById(R.id.aviso_error_texto)).setText(message);
        notice.setVisibility(View.VISIBLE);
        parent.addView(notice);
        return notice;
    }

    /** Chip de filtro o de selección (mismo aspecto que las horas del paso 4). */
    public static TextView chip(ViewGroup parent, CharSequence text, boolean selected, View.OnClickListener listener) {
        TextView chip = (TextView) LayoutInflater.from(parent.getContext()).inflate(R.layout.item_franja, parent, false);
        chip.setText(text);
        chip.setSelected(selected);
        chip.setOnClickListener(listener);
        int pad = dp(parent, 14);
        chip.setPadding(pad, 0, pad, 0);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                parent.getResources().getDimensionPixelSize(R.dimen.button_min_height));
        params.setMarginEnd(dp(parent, 8));
        parent.addView(chip, params);
        return chip;
    }

    public static LinearLayout horizontal(ViewGroup parent, int marginTopDp) {
        LinearLayout row = new LinearLayout(parent.getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        parent.addView(row, params(parent, marginTopDp));
        return row;
    }

    public static String money(double amount) {
        return String.format(Locale.getDefault(), "%.2f €", amount);
    }

    /** Fecha de la API (yyyy-MM-dd o ISO con hora) como la escribe el idioma del móvil; con hora si la trae. */
    public static String date(ViewGroup parent, String iso) {
        if (iso == null || iso.length() < 10) {
            return "—";
        }
        Locale locale = parent.getResources().getConfiguration().getLocales().get(0);
        String day = FormatoFecha.date(LocalDate.parse(iso.substring(0, 10)), locale);
        return iso.length() >= 16 ? day + " · " + iso.substring(11, 16) : day;
    }

    public static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }

    private static LinearLayout.LayoutParams params(ViewGroup parent, int marginTopDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(parent, marginTopDp);
        return params;
    }
}
