package com.evolve.movil.ui.pedido;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.evolve.movil.EvolveApp;
import com.evolve.movil.datos.ArchivoUri;
import com.evolve.movil.datos.PedidoRepository;
import com.evolve.movil.datos.Resultado;
import com.evolve.movil.datos.VehiculoRepository;
import com.evolve.movil.datos.api.modelo.ErrorApi;
import com.evolve.movil.datos.api.modelo.Vehiculo;
import com.evolve.movil.dominio.BorradorPedido;
import com.evolve.movil.dominio.FotosVehiculo;
import com.evolve.movil.dominio.TextoPedido;

import java.util.ArrayList;
import java.util.List;

/**
 * Estado del nuevo pedido que sobrevive a girar la pantalla: paso actual, vehículo elegido, borrador y
 * fotos. Las llamadas a la API siguen aunque la pantalla se recree.
 */
public class NuevoPedidoViewModel extends AndroidViewModel {

    private final VehiculoRepository vehicleRepository;
    private final PedidoRepository orderRepository;
    private final BorradorPedido draft = new BorradorPedido();

    private final MutableLiveData<Integer> step = new MutableLiveData<>(1);

    // Paso 1
    /** null mientras carga. */
    private final MutableLiveData<Resultado<List<Vehiculo>>> vehicles = new MutableLiveData<>();
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    private final MutableLiveData<ErrorApi> error = new MutableLiveData<>();
    /** Vehículo elegido, o null para «Añadir otro vehículo». */
    private Integer selected;
    private boolean vehiclesRequested;

    // Paso 2
    private final MutableLiveData<List<FotoUi>> photos = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> loadingPhotos = new MutableLiveData<>(false);
    private final MutableLiveData<String> photosError = new MutableLiveData<>();
    /** Foto elegida que espera a que el cliente diga su ángulo. */
    private final MutableLiveData<Uri> pending = new MutableLiveData<>();
    private Integer photosOf;
    private long nextKey;

    public NuevoPedidoViewModel(@NonNull Application application) {
        super(application);
        EvolveApp app = (EvolveApp) application;
        vehicleRepository = app.getVehicles();
        orderRepository = app.getOrders();
    }

    public LiveData<Integer> getStep() {
        return step;
    }

    /** Siguiente paso (del 2 al 3, del 3 al 4). */
    void next() {
        Integer current = step.getValue();
        step.setValue(current == null ? 1 : current + 1);
    }

    /** Borrador del pedido creado en el paso 1. */
    @Nullable
    Integer getOrderId() {
        return draft.getOrderId();
    }

    /** Nombre del coche elegido, para el resumen del paso 4 y la confirmación. */
    String vehicleName() {
        Resultado<List<Vehiculo>> current = vehicles.getValue();
        Integer vehicleId = draft.getVehicleId();
        if (current != null && current.isOk() && vehicleId != null) {
            for (Vehiculo vehicle : current.getData()) {
                if (vehicle.id == vehicleId) {
                    return TextoPedido.vehicle(vehicle);
                }
            }
        }
        return "";
    }

    /** Atrás: al paso anterior. Devuelve false si ya está en el 1 (entonces se cierra la pantalla). */
    public boolean back() {
        Integer current = step.getValue();
        if (current != null && current > 1) {
            step.setValue(current - 1);
            return true;
        }
        return false;
    }

    // --- Paso 1 (RF-06) ---

    LiveData<Resultado<List<Vehiculo>>> getVehicles() {
        return vehicles;
    }

    LiveData<Boolean> isBusy() {
        return busy;
    }

    LiveData<ErrorApi> getError() {
        return error;
    }

    void errorShown() {
        error.setValue(null);
    }

    @Nullable
    Integer getSelected() {
        return selected;
    }

    void select(@Nullable Integer vehicleId) {
        selected = vehicleId;
    }

    /** Retoma un borrador existente: se salta el paso 1. */
    void resume(int orderId, int vehicleId) {
        draft.created(orderId, vehicleId);
        loadVehicles(false);
        step.setValue(2);
    }

    void loadVehicles(boolean again) {
        if (vehiclesRequested && !again) {
            return;
        }
        vehiclesRequested = true;
        vehicles.setValue(null);
        vehicleRepository.list(result -> {
            if (result.isOk()) {
                List<Vehiculo> list = result.getData().data == null ? new ArrayList<>() : result.getData().data;
                // Por defecto, el último coche del cliente: un paso menos (constitución, principio 9).
                selected = list.isEmpty() ? null : list.get(0).id;
                vehicles.setValue(Resultado.ok(list));
            } else {
                selected = null;
                vehicles.setValue(Resultado.error(result.getError()));
            }
        });
    }

    /** Continuar con un vehículo guardado. */
    void continueWith(int vehicleId) {
        ensureDraft(vehicleId);
    }

    /** Continuar con un vehículo nuevo (ya validado): primero se crea y luego el borrador. */
    void createVehicle(String marca, String modelo, @Nullable Integer anio, String matricula) {
        busy.setValue(true);
        vehicleRepository.create(marca, modelo, anio, matricula, result -> {
            if (!result.isOk()) {
                busy.setValue(false);
                error.setValue(result.getError());
                return;
            }
            Vehiculo created = result.getData();
            addToList(created);
            ensureDraft(created.id);
        });
    }

    /** El coche nuevo pasa a la lista de arriba, elegido, por si el cliente vuelve al paso 1. */
    private void addToList(Vehiculo created) {
        Resultado<List<Vehiculo>> current = vehicles.getValue();
        List<Vehiculo> list = new ArrayList<>();
        list.add(created);
        if (current != null && current.isOk()) {
            list.addAll(current.getData());
        }
        selected = created.id;
        vehicles.setValue(Resultado.ok(list));
    }

    /** RF-06: al continuar se crea el borrador, solo si aún no hay uno para este coche. */
    private void ensureDraft(int vehicleId) {
        if (!draft.needsNewDraft(vehicleId)) {
            busy.setValue(false);
            step.setValue(2);
            return;
        }
        busy.setValue(true);
        orderRepository.createDraft(vehicleId, result -> {
            busy.setValue(false);
            if (!result.isOk()) {
                error.setValue(result.getError());
                return;
            }
            draft.created(result.getData().id, vehicleId);
            step.setValue(2);
        });
    }

    // --- Paso 2 (RF-07) ---

    LiveData<List<FotoUi>> getPhotos() {
        return photos;
    }

    LiveData<Boolean> isLoadingPhotos() {
        return loadingPhotos;
    }

    LiveData<String> getPhotosError() {
        return photosError;
    }

    LiveData<Uri> getPending() {
        return pending;
    }

    /** Las fotos son del vehículo: si ya tenía, se enseñan y cuentan para el máximo. */
    void loadPhotos(boolean again) {
        Integer vehicleId = draft.getVehicleId();
        if (vehicleId == null || (vehicleId.equals(photosOf) && !again)) {
            return;
        }
        photosOf = vehicleId;
        photos.setValue(new ArrayList<>());
        photosError.setValue(null);
        loadingPhotos.setValue(true);
        vehicleRepository.photos(vehicleId, result -> {
            if (!vehicleId.equals(photosOf)) {
                return;
            }
            loadingPhotos.setValue(false);
            if (!result.isOk()) {
                photosError.setValue(result.getCode());
                return;
            }
            List<FotoUi> list = new ArrayList<>();
            for (Vehiculo.Foto photo : result.getData()) {
                list.add(FotoUi.uploaded(nextKey++, photo));
            }
            photos.setValue(list);
        });
    }

    int countedPhotos() {
        int count = 0;
        for (FotoUi photo : current()) {
            if (photo.counts()) {
                count++;
            }
        }
        return count;
    }

    /** Ángulos ya usados por fotos subidas o subiéndose. */
    List<String> takenAngles() {
        List<String> taken = new ArrayList<>();
        for (FotoUi photo : current()) {
            if (photo.counts() && photo.angle != null) {
                taken.add(photo.angle);
            }
        }
        return taken;
    }

    /** Foto elegida: si no vale (tamaño o tipo) se enseña ya con su motivo; si vale, se pide el ángulo. */
    void photoPicked(Uri uri) {
        ArchivoUri file = new ArchivoUri(getApplication().getContentResolver(), uri);
        FotosVehiculo.Fallo fallo = FotosVehiculo.check(file.size(), file.mime());
        if (fallo != null) {
            List<FotoUi> list = new ArrayList<>(current());
            list.add(FotoUi.failed(nextKey++, null, uri, ErroresPedido.photo(fallo)));
            photos.setValue(list);
            return;
        }
        pending.setValue(uri);
    }

    void cancelPending() {
        pending.setValue(null);
    }

    /** Sube la foto pendiente, tal cual, con el ángulo elegido. */
    void upload(String angle) {
        Uri uri = pending.getValue();
        Integer vehicleId = draft.getVehicleId();
        pending.setValue(null);
        if (uri == null || vehicleId == null) {
            return;
        }
        long key = nextKey++;
        List<FotoUi> list = new ArrayList<>(current());
        list.add(FotoUi.uploading(key, angle, uri));
        photos.setValue(list);
        ArchivoUri file = new ArchivoUri(getApplication().getContentResolver(), uri);
        vehicleRepository.uploadPhoto(vehicleId, angle, file, result -> replace(key, result.isOk()
                ? FotoUi.uploaded(key, result.getData())
                : FotoUi.failed(key, angle, uri, ErroresPedido.photoApi(result.getCode()))));
    }

    /** Quitar: la rechazada solo se borra de la pantalla; la subida, también de la API. */
    void remove(long key) {
        FotoUi photo = find(key);
        Integer vehicleId = draft.getVehicleId();
        if (photo == null || photo.busy) {
            return;
        }
        if (photo.remote == null || vehicleId == null) {
            replace(key, null);
            return;
        }
        replace(key, photo.deleting());
        vehicleRepository.deletePhoto(vehicleId, photo.remote.id, result -> {
            if (result.isOk()) {
                replace(key, null);
            } else {
                replace(key, photo.idle());
                photosError.setValue(result.getCode());
            }
        });
    }

    void photosErrorShown() {
        photosError.setValue(null);
    }

    private List<FotoUi> current() {
        List<FotoUi> list = photos.getValue();
        return list == null ? new ArrayList<>() : list;
    }

    @Nullable
    private FotoUi find(long key) {
        for (FotoUi photo : current()) {
            if (photo.key == key) {
                return photo;
            }
        }
        return null;
    }

    /** Cambia (o quita, con null) la foto con esa clave. */
    private void replace(long key, @Nullable FotoUi value) {
        List<FotoUi> list = new ArrayList<>();
        for (FotoUi photo : current()) {
            if (photo.key != key) {
                list.add(photo);
            } else if (value != null) {
                list.add(value);
            }
        }
        photos.setValue(list);
    }
}
