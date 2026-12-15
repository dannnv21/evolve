package com.evolve.movil.ui.pedido;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.evolve.movil.R;
import com.evolve.movil.databinding.FragmentPaso4FechaBinding;
import com.evolve.movil.databinding.ViewFilaResumenBinding;
import com.evolve.movil.datos.Resultado;
import com.evolve.movil.datos.api.modelo.Franjas;
import com.evolve.movil.dominio.FranjaEntrada;
import com.evolve.movil.ui.comun.ErroresCarga;
import com.evolve.movil.ui.comun.FormatoFecha;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Paso 4 (RF-09): día (calendario con solo los días libres) y hora de entrada (las ocupadas, deshabilitadas),
 * con el resumen de lo elegido. «Solicitar presupuesto» abre la confirmación.
 */
public class Paso4FechaFragment extends Fragment {

    private static final int COLUMNS = 4;
    private static final float DISABLED_ALPHA = 0.55f;
    private static final String TAG_CALENDAR = "calendario";
    static final String TAG_CONFIRM = "confirmar";

    private FragmentPaso4FechaBinding binding;
    private NuevoPedidoViewModel order;
    private DisenoPedidoViewModel model;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPaso4FechaBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        order = new ViewModelProvider(requireActivity()).get(NuevoPedidoViewModel.class);
        model = new ViewModelProvider(requireActivity()).get(DisenoPedidoViewModel.class);
        binding.eyebrow.setText(getString(R.string.nuevo_paso, 4, StepperView.STEPS));

        // El campo de fecha no se escribe: abre el calendario.
        binding.campoFecha.getInput().setFocusable(false);
        binding.campoFecha.getInput().setOnClickListener(field -> openCalendar());
        binding.campoFecha.setOnClickListener(field -> openCalendar());
        Fragment calendar = getChildFragmentManager().findFragmentByTag(TAG_CALENDAR);
        if (calendar instanceof MaterialDatePicker) {
            listen((MaterialDatePicker<Long>) calendar);
        }

        label(binding.filaVehiculo, R.string.paso4_resumen_vehiculo, order.vehicleName());
        int photos = order.countedPhotos();
        label(binding.filaFotos, R.string.paso4_resumen_fotos,
                getResources().getQuantityString(R.plurals.paso4_fotos, photos, photos));
        int modifications = model.getSelection().request().size();
        label(binding.filaModificaciones, R.string.paso4_resumen_modificaciones,
                getResources().getQuantityString(R.plurals.paso4_modificaciones, modifications, modifications));
        binding.botonSolicitar.setOnClickListener(button -> {
            binding.avisoError.getRoot().setVisibility(View.GONE);
            if (model.readyToSend() && getChildFragmentManager().findFragmentByTag(TAG_CONFIRM) == null) {
                new ConfirmarDialog().show(getChildFragmentManager(), TAG_CONFIRM);
            }
        });

        showChosen(model.getChosenSlot().getValue());
        model.getDays().observe(getViewLifecycleOwner(), this::showDays);
        model.getSlots().observe(getViewLifecycleOwner(), slots -> showSlots(slots, model.getChosenSlot().getValue()));
        model.getChosenSlot().observe(getViewLifecycleOwner(), chosen -> {
            showSlots(model.getSlots().getValue(), chosen);
            showChosen(chosen);
        });
        model.getNotice().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                binding.avisoError.avisoErrorTexto.setText(message);
                binding.avisoError.getRoot().setVisibility(View.VISIBLE);
                model.noticeShown();
            }
        });
        model.loadDays(false);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private static void label(ViewFilaResumenBinding row, int label, String value) {
        row.etiqueta.setText(label);
        row.valor.setText(value);
    }

    private void showDays(@Nullable Resultado<Set<LocalDate>> days) {
        boolean loading = days == null;
        binding.cargando.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.campoFecha.setEnabled(!loading);
        if (loading) {
            return;
        }
        if (!days.isOk()) {
            binding.avisoError.avisoErrorTexto.setText(ErroresCarga.message(days.getCode()));
            binding.avisoError.getRoot().setVisibility(View.VISIBLE);
            return;
        }
        binding.sinDias.setVisibility(days.getData().isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void openCalendar() {
        Resultado<Set<LocalDate>> days = model.getDays().getValue();
        if (days == null || !days.isOk() || days.getData().isEmpty()
                || getChildFragmentManager().findFragmentByTag(TAG_CALENDAR) != null) {
            return;
        }
        LocalDate chosen = model.getChosenDay();
        LocalDate openAt = chosen != null ? chosen : days.getData().stream().min(LocalDate::compareTo).orElse(
                model.firstDay());
        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setStart(DiasLibres.toMillis(model.firstDay()))
                .setEnd(DiasLibres.toMillis(model.lastDay()))
                .setOpenAt(DiasLibres.toMillis(openAt))
                .setValidator(DiasLibres.of(days.getData()))
                .build();
        MaterialDatePicker.Builder<Long> builder = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.paso4_fecha)
                .setCalendarConstraints(constraints);
        if (chosen != null) {
            builder.setSelection(DiasLibres.toMillis(chosen));
        }
        MaterialDatePicker<Long> picker = builder.build();
        listen(picker);
        picker.show(getChildFragmentManager(), TAG_CALENDAR);
    }

    private void listen(MaterialDatePicker<Long> picker) {
        picker.addOnPositiveButtonClickListener(millis -> {
            binding.avisoError.getRoot().setVisibility(View.GONE);
            model.chooseDay(DiasLibres.toDate(millis));
            showChosen(model.getChosenSlot().getValue());
        });
    }

    /** Fecha elegida en el campo y fila «Entrada» del resumen. */
    private void showChosen(@Nullable FranjaEntrada slot) {
        LocalDate day = model.getChosenDay();
        Locale locale = getResources().getConfiguration().getLocales().get(0);
        binding.campoFecha.setText(day == null ? "" : FormatoFecha.date(day, locale));
        binding.filaEntrada.getRoot().setVisibility(slot == null ? View.GONE : View.VISIBLE);
        if (slot != null) {
            label(binding.filaEntrada, R.string.paso4_resumen_entrada,
                    getString(R.string.fecha_y_hora, FormatoFecha.date(slot.date(), locale), slot.startTime()));
        }
    }

    /** null = cargando (o sin día). Las ocupadas, deshabilitadas al 55 % y anunciadas como ocupadas. */
    private void showSlots(@Nullable Resultado<List<Franjas.Franja>> slots, @Nullable FranjaEntrada chosen) {
        boolean hasDay = model.getChosenDay() != null;
        binding.etiquetaHora.setVisibility(hasDay ? View.VISIBLE : View.GONE);
        binding.franjas.setVisibility(hasDay ? View.VISIBLE : View.GONE);
        binding.franjas.removeAllViews();
        if (!hasDay) {
            return;
        }
        if (slots == null) {
            binding.cargando.setVisibility(View.VISIBLE);
            return;
        }
        binding.cargando.setVisibility(View.GONE);
        if (!slots.isOk()) {
            binding.avisoError.avisoErrorTexto.setText(ErroresCarga.message(slots.getCode()));
            binding.avisoError.getRoot().setVisibility(View.VISIBLE);
            return;
        }
        for (Franjas.Franja slot : slots.getData()) {
            TextView chip = (TextView) getLayoutInflater().inflate(R.layout.item_franja, binding.franjas, false);
            chip.setText(slot.inicio);
            chip.setEnabled(slot.libre);
            chip.setAlpha(slot.libre ? 1f : DISABLED_ALPHA);
            if (!slot.libre) {
                chip.setContentDescription(getString(R.string.paso4_hora_ocupada, slot.inicio));
            }
            chip.setSelected(chosen != null && slot.inicio.equals(chosen.startTime()));
            chip.setOnClickListener(view -> {
                binding.avisoError.getRoot().setVisibility(View.GONE);
                model.chooseSlot(slot);
            });
            place(chip);
        }
    }

    /** Cuatro columnas iguales. */
    private void place(View chip) {
        int gap = getResources().getDimensionPixelSize(R.dimen.space_4);
        int page = getResources().getDimensionPixelSize(R.dimen.space_page_x);
        GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED));
        // La rejilla tiene márgenes de -gap: mide el ancho de página más 2·gap.
        params.width = (getResources().getDisplayMetrics().widthPixels - 2 * page + 2 * gap) / COLUMNS - 2 * gap;
        params.height = getResources().getDimensionPixelSize(R.dimen.button_min_height);
        params.setMargins(gap, gap, gap, gap);
        chip.setLayoutParams(params);
        binding.franjas.addView(chip);
    }
}
