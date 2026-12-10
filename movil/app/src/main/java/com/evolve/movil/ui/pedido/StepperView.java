package com.evolve.movil.ui.pedido;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.evolve.movil.R;

/**
 * Stepper de Figma: 4 círculos de 28 dp unidos por líneas de 1 dp. Pendiente: oscuro con borde y número
 * gris; actual: rojo con el número en blanco; hecho: rojo con check. La línea se pone roja al pasar el paso.
 */
public class StepperView extends LinearLayout {

    public static final int STEPS = 4;

    private final FrameLayout[] circles = new FrameLayout[STEPS];
    private final TextView[] numbers = new TextView[STEPS];
    private final ImageView[] checks = new ImageView[STEPS];
    private final View[] lines = new View[STEPS - 1];

    public StepperView(Context context) {
        this(context, null);
    }

    public StepperView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setFocusable(true);
        int size = getResources().getDimensionPixelSize(R.dimen.step_size);
        int line = getResources().getDimensionPixelSize(R.dimen.border_width);
        for (int i = 0; i < STEPS; i++) {
            if (i > 0) {
                View joint = new View(context);
                addView(joint, new LayoutParams(0, line, 1f));
                lines[i - 1] = joint;
            }
            FrameLayout circle = new FrameLayout(context);
            TextView number = new TextView(context);
            number.setText(String.valueOf(i + 1));
            number.setTextAppearance(R.style.TextAppearance_Evolve_Label_Small);
            number.setGravity(Gravity.CENTER);
            circle.addView(number, new FrameLayout.LayoutParams(size, size));
            ImageView check = new ImageView(context);
            check.setImageResource(R.drawable.ic_check);
            int checkPadding = (size - getResources().getDimensionPixelSize(R.dimen.step_check_size)) / 2;
            check.setPadding(checkPadding, checkPadding, checkPadding, checkPadding);
            check.setColorFilter(ContextCompat.getColor(context, R.color.color_text_default));
            circle.addView(check, new FrameLayout.LayoutParams(size, size));
            addView(circle, new LayoutParams(size, size));
            circles[i] = circle;
            numbers[i] = number;
            checks[i] = check;
        }
        setStep(1);
    }

    /** Marca el paso actual (de 1 a 4): los anteriores salen hechos. */
    public void setStep(int step) {
        for (int i = 0; i < STEPS; i++) {
            boolean done = i + 1 < step;
            boolean pending = i + 1 > step;
            circles[i].setBackgroundResource(pending ? R.drawable.bg_step_pending : R.drawable.bg_step_active);
            numbers[i].setVisibility(done ? INVISIBLE : VISIBLE);
            numbers[i].setTextColor(ContextCompat.getColor(getContext(),
                    pending ? R.color.color_text_subtle : R.color.color_text_default));
            checks[i].setVisibility(done ? VISIBLE : INVISIBLE);
            if (i > 0) {
                lines[i - 1].setBackgroundColor(ContextCompat.getColor(getContext(),
                        i < step ? R.color.color_action_primary : R.color.color_border_strong));
            }
        }
        setContentDescription(getResources().getString(R.string.nuevo_paso, step, STEPS));
    }
}
