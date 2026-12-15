package com.evolve.movil.ui.estudio;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.MotionEvent;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.evolve.movil.EvolveApp;
import com.evolve.movil.R;
import com.evolve.movil.databinding.ActivityPantallaBinding;
import com.evolve.movil.datos.api.EvolveApi;
import com.evolve.movil.datos.api.modelo.Gestion;
import com.evolve.movil.ui.comun.CampoTexto;
import com.evolve.movil.ui.comun.ErroresCarga;
import com.evolve.movil.ui.comun.Ui;
import com.google.android.material.slider.Slider;
import com.google.android.material.snackbar.Snackbar;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Estudio IA (RF-21 a RF-25): pedir un diseño, ver cómo se genera, girarlo en el visor 360º (8 fotogramas,
 * arrastrando o con el deslizador), volver a una versión anterior y usar una versión en el pedido.
 */
public class EstudioIaActivity extends AppCompatActivity {

    private static final String EXTRA_ORDER = "pedido";
    private static final long POLL_MS = 2000;

    private ActivityPantallaBinding binding;
    private EvolveApi api;
    private int orderId;
    private final Handler handler = new Handler(Looper.getMainLooper());
    /** Versión que se ve; null = la actual. */
    private Integer shown;
    private Integer runningJob;

    private static final String PREFS = "estudio_ia";
    private static final String KEY_APPROVED = "aprobada_";

    /** Versión elegida para el pedido con «Usar en el pedido», o null. */
    @Nullable
    public static Integer approved(Context context, int orderId) {
        int version = context.getSharedPreferences(PREFS, MODE_PRIVATE).getInt(KEY_APPROVED + orderId, 0);
        return version == 0 ? null : version;
    }

    public static Intent intent(Context context, int orderId) {
        return new Intent(context, EstudioIaActivity.class).putExtra(EXTRA_ORDER, orderId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPantallaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        api = ((EvolveApp) getApplication()).getApi();
        orderId = getIntent().getIntExtra(EXTRA_ORDER, 0);
        if (savedInstanceState != null && savedInstanceState.containsKey("version")) {
            shown = savedInstanceState.getInt("version");
        }
        binding.titulo.setText(R.string.estudio_titulo);
        binding.botonVolver.setOnClickListener(view -> finish());
        binding.pantalla.refrescar.setOnRefreshListener(this::load);
        load();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (shown != null) {
            outState.putInt("version", shown);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }

    private void load() {
        binding.pantalla.refrescar.setRefreshing(true);
        if (runningJob == null) {
            binding.titulo.setText(R.string.estudio_titulo);
        }
        Ui.call(api.designs(orderId), result -> {
            binding.pantalla.refrescar.setRefreshing(false);
            LinearLayout root = binding.pantalla.contenido;
            root.removeAllViews();
            Ui.eyebrow(root, getString(R.string.estudio_eyebrow));
            Ui.h1(root, getString(R.string.estudio_h1));
            if (!result.isOk()) {
                Ui.error(root, getString(ErroresCarga.message(result.getCode())));
                return;
            }
            Gestion.ListaVersiones list = result.getData();
            Integer current = list.versionActualId;
            List<Gestion.Version> versions = list.data;
            if (shown == null && !versions.isEmpty()) {
                shown = current != null ? current : versions.get(versions.size() - 1).id;
            }
            if (versions.isEmpty()) {
                Ui.body(root, getString(R.string.estudio_vacio));
            } else {
                LinearLayout chips = Ui.horizontal(root, 16);
                for (Gestion.Version version : versions) {
                    Ui.chip(chips, getString(R.string.estudio_version, version.numero), version.id == shown,
                            view -> {
                                shown = version.id;
                                load();
                            });
                }
                LinearLayout viewer = Ui.card(root);
                showVersion(viewer, shown, current);
            }
            showRequest(root);
        });
    }

    private void showVersion(LinearLayout card, int versionId, @Nullable Integer current) {
        Ui.call(api.design(versionId), result -> {
            if (!result.isOk()) {
                Ui.body(card, getString(ErroresCarga.message(result.getCode())));
                return;
            }
            Gestion.Version version = result.getData();
            Ui.h2(card, getString(R.string.estudio_version, version.numero));
            if (version.peticion != null) {
                Ui.body(card, version.peticion);
            }
            boolean ready = "listo".equals(version.estado);
            if (!ready) {
                Ui.strong(card, getString("error".equals(version.estado) ? R.string.estudio_error
                        : R.string.estudio_generando));
            } else if (version.fotogramas != null && !version.fotogramas.isEmpty()) {
                showViewer(card, version.fotogramas);
            }
            if (ready && current != null && versionId != current) {
                Ui.secondary(card, R.string.estudio_restaurar, view -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put("version_id", versionId);
                    act(api.restoreDesign(orderId, body), R.string.estudio_restaurada);
                });
            }
            if (ready) {
                if (Integer.valueOf(versionId).equals(approved(this, orderId))) {
                    Ui.strong(card, getString(R.string.estudio_usada));
                } else {
                    Ui.button(card, R.string.estudio_usar, view -> {
                        // La API guarda la versión aprobada al enviar la solicitud (POST /submit).
                        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                                .putInt(KEY_APPROVED + orderId, versionId).apply();
                        Snackbar.make(binding.getRoot(), R.string.estudio_usada, Snackbar.LENGTH_LONG).show();
                        load();
                    });
                }
            }
        });
    }

    /** Visor 360º: 8 fotogramas; se gira arrastrando el dedo sobre la imagen o con el deslizador. */
    @SuppressLint("ClickableViewAccessibility")
    private void showViewer(LinearLayout card, List<Gestion.Fotograma> frames) {
        ImageView image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setContentDescription(getString(R.string.estudio_visor));
        int height = Ui.dp(card, 220);
        card.addView(image, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height));
        for (Gestion.Fotograma frame : frames) {
            Glide.with(this).load(frame.url).preload();
        }
        Slider slider = new Slider(this);
        slider.setValueFrom(0);
        slider.setValueTo(frames.size() - 1);
        slider.setStepSize(1);
        slider.setContentDescription(getString(R.string.estudio_girar));
        slider.setLabelFormatter(value -> frames.get((int) value).angulo);
        slider.addOnChangeListener((s, value, fromUser) ->
                Glide.with(this).load(frames.get((int) value).url).centerCrop().into(image));
        card.addView(slider);
        Glide.with(this).load(frames.get(0).url).centerCrop().into(image);
        float[] startX = new float[1];
        image.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                startX[0] = event.getX();
            } else if (event.getAction() == MotionEvent.ACTION_MOVE) {
                int step = Ui.dp(view, 40);
                float moved = event.getX() - startX[0];
                if (Math.abs(moved) >= step) {
                    int size = frames.size();
                    int next = ((int) slider.getValue() + (moved > 0 ? 1 : -1) + size) % size;
                    slider.setValue(next);
                    startX[0] = event.getX();
                }
            }
            return true;
        });
        Ui.body(card, getString(R.string.estudio_ayuda_visor));
    }

    private void showRequest(LinearLayout root) {
        LinearLayout card = Ui.card(root);
        Ui.h2(card, getString(shown == null ? R.string.estudio_pedir : R.string.estudio_cambiar));
        CampoTexto request = Ui.field(card, R.string.estudio_peticion,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
                "");
        request.getInput().setHint(R.string.paso3_descripcion_ejemplo);
        if (runningJob != null) {
            Ui.strong(card, getString(R.string.estudio_generando));
            return;
        }
        Ui.button(card, R.string.estudio_generar, view -> {
            String text = request.getText().trim();
            if (text.length() < 3) {
                request.showError(R.string.estudio_peticion_corta);
                return;
            }
            Map<String, Object> body = new HashMap<>();
            body.put("peticion", text);
            if (shown != null) {
                body.put("version_padre_id", shown);
            }
            view.setEnabled(false);
            Ui.call(api.requestDesign(orderId, body), result -> {
                if (!result.isOk()) {
                    view.setEnabled(true);
                    request.showError(designError(result.getCode(), result.getError() == null ? null
                            : result.getError().message));
                    return;
                }
                runningJob = result.getData().jobId;
                shown = result.getData().versionId;
                load();
                poll();
            });
        });
    }

    private String designError(String code, @Nullable String message) {
        if ("NO_VEHICLE_PHOTOS".equals(code)) {
            return getString(R.string.estudio_sin_fotos);
        }
        if ("DAILY_LIMIT".equals(code) && message != null) {
            return message;
        }
        return getString(ErroresCarga.message(code));
    }

    /** Pregunta cada 2 s por el trabajo hasta que termina (estados generando / error). */
    private void poll() {
        handler.postDelayed(() -> {
            if (runningJob == null) {
                return;
            }
            Ui.call(api.job(runningJob), result -> {
                if (result.isOk()) {
                    Gestion.Trabajo job = result.getData();
                    if ("completado".equals(job.estado) || "error".equals(job.estado)
                            || "cancelado".equals(job.estado)) {
                        runningJob = null;
                        if (!"completado".equals(job.estado)) {
                            Snackbar.make(binding.getRoot(), job.error != null ? job.error
                                    : getString(R.string.estudio_error), Snackbar.LENGTH_LONG).show();
                        }
                        load();
                        return;
                    }
                    binding.titulo.setText(getString(R.string.estudio_progreso, job.progreso));
                }
                poll();
            });
        }, POLL_MS);
    }

    private void act(retrofit2.Call<Object> call, int done) {
        Ui.call(call, result -> {
            String message = result.isOk() ? getString(done) : result.getError() != null
                    && result.getError().message != null ? result.getError().message
                    : getString(ErroresCarga.message(result.getCode()));
            Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            load();
        });
    }
}
