package com.evolve.movil.ui.pedido;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.evolve.movil.EvolveApp;
import com.evolve.movil.R;
import com.evolve.movil.datos.ArchivoUri;
import com.evolve.movil.datos.CatalogoRepository;
import com.evolve.movil.datos.PedidoRepository;
import com.evolve.movil.datos.Resultado;
import com.evolve.movil.datos.api.modelo.Franjas;
import com.evolve.movil.datos.api.modelo.PedidoEnviado;
import com.evolve.movil.datos.api.modelo.TipoModificacion;
import com.evolve.movil.dominio.FechasEntrada;
import com.evolve.movil.dominio.FotosVehiculo;
import com.evolve.movil.dominio.FranjaEntrada;
import com.evolve.movil.dominio.SeleccionModificaciones;
import com.evolve.movil.ui.comun.ErroresCarga;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pasos 3 y 4 del nuevo pedido y el envío (RF-08 a RF-10): modificaciones, referencias, día y hora de
 * entrada. Sobrevive a girar la pantalla. El borrador lo crea el paso 1 ({@link NuevoPedidoViewModel}).
 */
public class DisenoPedidoViewModel extends AndroidViewModel {

    private final CatalogoRepository catalog;
    private final PedidoRepository orders;

    /** Mensaje (texto) para el paso que se ve; el fragmento lo enseña y lo borra. */
    private final MutableLiveData<Integer> notice = new MutableLiveData<>();
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);

    // Paso 3
    /** null mientras carga. */
    private final MutableLiveData<Resultado<List<TipoModificacion>>> types = new MutableLiveData<>();
    private final SeleccionModificaciones selection = new SeleccionModificaciones();
    private final MutableLiveData<Map<String, ReferenciaUi>> references = new MutableLiveData<>(new HashMap<>());
    private boolean typesRequested;
    private String description = "";
    /** Tipo para el que se ha abierto el selector de fotos. */
    private String referenceFor;

    // Paso 4
    /** null mientras carga. */
    private final MutableLiveData<Resultado<Set<LocalDate>>> days = new MutableLiveData<>();
    /** null mientras carga o sin día elegido. */
    private final MutableLiveData<Resultado<List<Franjas.Franja>>> slots = new MutableLiveData<>();
    private final MutableLiveData<FranjaEntrada> chosenSlot = new MutableLiveData<>();
    private LocalDate today;
    private LocalDate chosenDay;
    private boolean daysRequested;

    // Envío
    private final MutableLiveData<Boolean> sending = new MutableLiveData<>(false);
    /** Error que el diálogo enseña sin cerrarse (LC-02). */
    private final MutableLiveData<Integer> sendError = new MutableLiveData<>();
    /** La franja se ocupó: el diálogo se cierra y se vuelve a elegir hora. */
    private final MutableLiveData<Boolean> slotTaken = new MutableLiveData<>(false);
    private final MutableLiveData<PedidoEnviado> sent = new MutableLiveData<>();

    public DisenoPedidoViewModel(@NonNull Application application) {
        super(application);
        EvolveApp app = (EvolveApp) application;
        catalog = app.getCatalog();
        orders = app.getOrders();
    }

    LiveData<Integer> getNotice() {
        return notice;
    }

    void noticeShown() {
        notice.setValue(null);
    }

    LiveData<Boolean> isBusy() {
        return busy;
    }

    // --- Paso 3 (RF-08) ---

    LiveData<Resultado<List<TipoModificacion>>> getTypes() {
        return types;
    }

    LiveData<Map<String, ReferenciaUi>> getReferences() {
        return references;
    }

    SeleccionModificaciones getSelection() {
        return selection;
    }

    String getDescription() {
        return description;
    }

    void setDescription(String text) {
        description = text == null ? "" : text;
    }

    void loadTypes(boolean again) {
        if (typesRequested && !again) {
            return;
        }
        typesRequested = true;
        types.setValue(null);
        catalog.modificationTypes(types::setValue);
    }

    /** Marca o desmarca un tipo. Al desmarcarlo se quita también su foto de referencia. */
    void toggle(int orderId, String code) {
        if (!selection.toggle(code)) {
            removeReference(orderId, code);
        }
    }

    void pickReferenceFor(String code) {
        referenceFor = code;
    }

    /** Foto de referencia elegida: si no vale se enseña el motivo; si vale, se sube tal cual. */
    void referencePicked(int orderId, Uri uri) {
        String code = referenceFor;
        referenceFor = null;
        if (code == null || !selection.isSelected(code)) {
            return;
        }
        ArchivoUri file = new ArchivoUri(getApplication().getContentResolver(), uri);
        FotosVehiculo.Fallo fallo = FotosVehiculo.check(file.size(), file.mime());
        if (fallo != null) {
            putReference(code, ReferenciaUi.failed(uri, ErroresPedido.photo(fallo)));
            return;
        }
        putReference(code, ReferenciaUi.uploading(uri));
        orders.addReference(orderId, code, file, result -> {
            if (!uri.equals(localOf(code))) {
                // El cliente la quitó o la cambió mientras se subía.
                if (result.isOk()) {
                    orders.deleteReference(orderId, result.getData().id, ignored -> { });
                }
                return;
            }
            putReference(code, result.isOk() ? ReferenciaUi.uploaded(uri, result.getData())
                    : ReferenciaUi.failed(uri, ErroresPedido.photoApi(result.getCode())));
        });
    }

    void removeReference(int orderId, String code) {
        ReferenciaUi reference = current().get(code);
        if (reference == null) {
            return;
        }
        if (reference.remote != null) {
            orders.deleteReference(orderId, reference.remote.id, ignored -> { });
        }
        putReference(code, null);
    }

    /** Continuar del paso 3: al menos una modificación (RF-08, LC-01) y se guarda en el borrador. */
    void saveModifications(int orderId, Runnable onSaved) {
        if (!selection.hasAny()) {
            notice.setValue(R.string.error_sin_modificaciones);
            return;
        }
        busy.setValue(true);
        orders.updateDraft(orderId, selection.request(), description.trim(), result -> {
            busy.setValue(false);
            if (result.isOk()) {
                onSaved.run();
            } else {
                notice.setValue(ErroresCarga.message(result.getCode()));
            }
        });
    }

    @Nullable
    private Uri localOf(String code) {
        ReferenciaUi reference = current().get(code);
        return reference == null ? null : reference.local;
    }

    private Map<String, ReferenciaUi> current() {
        Map<String, ReferenciaUi> map = references.getValue();
        return map == null ? new HashMap<>() : map;
    }

    private void putReference(String code, @Nullable ReferenciaUi value) {
        Map<String, ReferenciaUi> map = new HashMap<>(current());
        if (value == null) {
            map.remove(code);
        } else {
            map.put(code, value);
        }
        references.setValue(map);
    }

    // --- Paso 4 (RF-09) ---

    LiveData<Resultado<Set<LocalDate>>> getDays() {
        return days;
    }

    LiveData<Resultado<List<Franjas.Franja>>> getSlots() {
        return slots;
    }

    LiveData<FranjaEntrada> getChosenSlot() {
        return chosenSlot;
    }

    @Nullable
    LocalDate getChosenDay() {
        return chosenDay;
    }

    LocalDate firstDay() {
        return FechasEntrada.from(today);
    }

    LocalDate lastDay() {
        return FechasEntrada.to(today);
    }

    void loadDays(boolean again) {
        if (daysRequested && !again) {
            return;
        }
        daysRequested = true;
        today = LocalDate.now();
        days.setValue(null);
        orders.availableDays(firstDay(), lastDay(), result -> days.setValue(result.isOk()
                ? Resultado.ok(FechasEntrada.selectable(result.getData()))
                : Resultado.error(result.getError())));
    }

    void chooseDay(LocalDate day) {
        if (!day.equals(chosenDay)) {
            chosenSlot.setValue(null);
        }
        chosenDay = day;
        loadSlots();
    }

    void loadSlots() {
        LocalDate day = chosenDay;
        if (day == null) {
            return;
        }
        slots.setValue(null);
        orders.slots(day, result -> {
            if (!day.equals(chosenDay)) {
                return;
            }
            slots.setValue(result.isOk() ? Resultado.ok(result.getData().franjas) : Resultado.error(result.getError()));
        });
    }

    void chooseSlot(Franjas.Franja slot) {
        if (chosenDay != null && slot.libre) {
            chosenSlot.setValue(FranjaEntrada.of(chosenDay, slot.inicio, slot.fin));
        }
    }

    /** «Solicitar presupuesto»: hace falta día y hora; entonces se abre la confirmación. */
    boolean readyToSend() {
        if (chosenSlot.getValue() == null) {
            notice.setValue(R.string.error_sin_franja);
            return false;
        }
        return true;
    }

    // --- Envío (RF-10) ---

    LiveData<Boolean> isSending() {
        return sending;
    }

    LiveData<Integer> getSendError() {
        return sendError;
    }

    LiveData<Boolean> getSlotTaken() {
        return slotTaken;
    }

    void slotTakenShown() {
        slotTaken.setValue(false);
    }

    LiveData<PedidoEnviado> getSent() {
        return sent;
    }

    /** Envía el pedido: el botón se deshabilita mientras tanto y un fallo deja el diálogo abierto. */
    void send(int orderId) {
        FranjaEntrada slot = chosenSlot.getValue();
        if (slot == null || Boolean.TRUE.equals(sending.getValue())) {
            return;
        }
        sending.setValue(true);
        sendError.setValue(null);
        orders.submit(orderId, slot, com.evolve.movil.ui.estudio.EstudioIaActivity.approved(getApplication(), orderId),
                result -> {
            sending.setValue(false);
            if (result.isOk()) {
                sent.setValue(result.getData());
                return;
            }
            if (ErroresPedido.isSlotTaken(result.getCode())) {
                chosenSlot.setValue(null);
                slotTaken.setValue(true);
                notice.setValue(ErroresPedido.submitMessage(result.getCode()));
                loadSlots();
                return;
            }
            sendError.setValue(ErroresPedido.submitMessage(result.getCode()));
        });
    }
}
