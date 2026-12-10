package com.evolve.movil.datos;

import com.evolve.movil.datos.api.EvolveApi;
import com.evolve.movil.datos.api.modelo.Pagina;
import com.evolve.movil.datos.api.modelo.PeticionVehiculo;
import com.evolve.movil.datos.api.modelo.Vehiculo;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;

/** Vehículos del cliente y sus fotos (RF-06, RF-07). Las reglas (matrícula única, tamaño) las decide la API. */
public class VehiculoRepository {

    private final EvolveApi api;

    public VehiculoRepository(EvolveApi api) {
        this.api = api;
    }

    public void list(Resultado.Callback<Pagina<Vehiculo>> callback) {
        api.listVehicles().enqueue(new RetrofitCallback<>(callback));
    }

    /** Crea el vehículo. Si la matrícula ya existe, el resultado trae el código PLATE_EXISTS. */
    public void create(String marca, String modelo, Integer anio, String matricula,
                       Resultado.Callback<Vehiculo> callback) {
        api.createVehicle(new PeticionVehiculo(marca, modelo, anio, matricula))
                .enqueue(new RetrofitCallback<>(callback));
    }

    /** Fotos activas del vehículo, ordenadas por ángulo. */
    public void photos(int vehicleId, Resultado.Callback<List<Vehiculo.Foto>> callback) {
        api.getVehicle(vehicleId).enqueue(new RetrofitCallback<Vehiculo>(result -> {
            if (!result.isOk()) {
                callback.onResult(Resultado.error(result.getError()));
                return;
            }
            List<Vehiculo.Foto> photos = result.getData().fotos;
            callback.onResult(Resultado.ok(photos == null ? new ArrayList<>() : photos));
        }));
    }

    /** Sube la foto sin comprimir con su ángulo. Si no vale, el resultado trae INVALID_FILE o FILE_TOO_LARGE. */
    public void uploadPhoto(int vehicleId, String angle, ArchivoLocal file, Resultado.Callback<Vehiculo.Foto> callback) {
        RequestBody angleBody = RequestBody.create(angle, null);
        MultipartBody.Part filePart = MultipartBody.Part.createFormData("archivo", file.name(),
                new ArchivoRequestBody(file));
        api.uploadVehiclePhoto(vehicleId, angleBody, filePart).enqueue(new RetrofitCallback<>(callback));
    }

    public void deletePhoto(int vehicleId, int photoId, Resultado.Callback<Void> callback) {
        api.deleteVehiclePhoto(vehicleId, photoId).enqueue(new RetrofitCallback<>(callback));
    }
}
