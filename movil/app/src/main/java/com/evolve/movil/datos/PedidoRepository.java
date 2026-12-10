package com.evolve.movil.datos;

import androidx.annotation.Nullable;

import com.evolve.movil.datos.api.EvolveApi;
import com.evolve.movil.datos.api.modelo.DiaDisponible;
import com.evolve.movil.datos.api.modelo.Franjas;
import com.evolve.movil.datos.api.modelo.Pagina;
import com.evolve.movil.datos.api.modelo.Pedido;
import com.evolve.movil.datos.api.modelo.PedidoCreado;
import com.evolve.movil.datos.api.modelo.PedidoEnviado;
import com.evolve.movil.datos.api.modelo.PeticionBorrador;
import com.evolve.movil.datos.api.modelo.PeticionEnvio;
import com.evolve.movil.datos.api.modelo.PeticionPedido;
import com.evolve.movil.datos.api.modelo.Referencia;
import com.evolve.movil.datos.api.modelo.Vehiculo;
import com.evolve.movil.dominio.FranjaEntrada;

import java.time.LocalDate;
import java.util.List;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;

/** Pedidos del cliente. Cada tarea añade lo suyo (T8 crear, T9 enviar, T11 detalle, T12 presupuesto y pago). */
public class PedidoRepository {

    /** Ángulo que se usa como portada del coche, si existe. */
    static final String COVER_ANGLE = "frontal";

    private final EvolveApi api;

    public PedidoRepository(EvolveApi api) {
        this.api = api;
    }

    /** RF-05: el último pedido (data, como mucho uno) y cuántos tiene el cliente (total). */
    public void latest(Resultado.Callback<Pagina<Pedido>> callback) {
        api.listOrders(1).enqueue(new RetrofitCallback<>(callback));
    }

    /** RF-06: crea el pedido en estado borrador con el vehículo elegido en el paso 1. */
    public void createDraft(int vehicleId, Resultado.Callback<PedidoCreado> callback) {
        api.createOrder(new PeticionPedido(vehicleId)).enqueue(new RetrofitCallback<>(callback));
    }

    /** RF-08: guarda en el borrador las modificaciones del paso 3 y la descripción libre (puede ir vacía). */
    public void updateDraft(int orderId, List<PeticionBorrador.Modificacion> modifications, String description,
                            Resultado.Callback<Void> callback) {
        api.updateOrder(orderId, new PeticionBorrador(modifications, description))
                .enqueue(new RetrofitCallback<>(ignoreBody(callback)));
    }

    /** RF-08: foto de referencia propia para un tipo de modificación, sin comprimir. */
    public void addReference(int orderId, String type, ArchivoLocal file, Resultado.Callback<Referencia> callback) {
        api.addReference(orderId, RequestBody.create(type, null),
                        MultipartBody.Part.createFormData("archivo", file.name(), new ArchivoRequestBody(file)))
                .enqueue(new RetrofitCallback<>(callback));
    }

    public void deleteReference(int orderId, int referenceId, Resultado.Callback<Void> callback) {
        api.deleteReference(orderId, referenceId).enqueue(new RetrofitCallback<>(callback));
    }

    /** RF-09: días entre from y to, cada uno con si queda alguna franja libre. */
    public void availableDays(LocalDate from, LocalDate to, Resultado.Callback<List<DiaDisponible>> callback) {
        api.availableDays(from.toString(), to.toString())
                .enqueue(new RetrofitCallback<>(CatalogoRepository.unwrap(callback)));
    }

    public void slots(LocalDate day, Resultado.Callback<Franjas> callback) {
        api.availableSlots(day.toString()).enqueue(new RetrofitCallback<>(callback));
    }

    /** RF-10: pasa el pedido a `solicitado` y reserva la entrada. Si la franja se ocupó, llega SLOT_TAKEN. */
    public void submit(int orderId, FranjaEntrada slot, Resultado.Callback<PedidoEnviado> callback) {
        submit(orderId, slot, null, callback);
    }

    public void submit(int orderId, FranjaEntrada slot, Integer approvedVersion,
                       Resultado.Callback<PedidoEnviado> callback) {
        api.submitOrder(orderId, new PeticionEnvio(slot, approvedVersion)).enqueue(new RetrofitCallback<>(callback));
    }

    /** La respuesta del PATCH no hace falta: basta con saber que fue bien. */
    private static <T> Resultado.Callback<T> ignoreBody(Resultado.Callback<Void> callback) {
        return result -> callback.onResult(result.isOk() ? Resultado.ok(null) : Resultado.error(result.getError()));
    }

    /** URL de la foto de portada del vehículo, o null si no tiene fotos. */
    public void coverPhoto(int vehicleId, Resultado.Callback<String> callback) {
        api.getVehicle(vehicleId).enqueue(new RetrofitCallback<Vehiculo>(result -> {
            if (result.isOk()) {
                callback.onResult(Resultado.ok(coverUrl(result.getData().fotos)));
            } else {
                callback.onResult(Resultado.error(result.getError()));
            }
        }));
    }

    /** La foto frontal; si no hay, la primera. La API ya las devuelve ordenadas por ángulo. */
    @Nullable
    static String coverUrl(@Nullable List<Vehiculo.Foto> photos) {
        if (photos == null || photos.isEmpty()) {
            return null;
        }
        for (Vehiculo.Foto photo : photos) {
            if (COVER_ANGLE.equals(photo.angulo)) {
                return photo.url;
            }
        }
        return photos.get(0).url;
    }
}
