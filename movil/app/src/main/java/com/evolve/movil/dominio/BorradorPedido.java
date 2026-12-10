package com.evolve.movil.dominio;

/**
 * Borrador del nuevo pedido (RF-06): se crea al continuar el paso 1 y se reutiliza mientras el vehículo
 * sea el mismo. Si el cliente vuelve y elige otro coche hace falta un borrador nuevo.
 */
public class BorradorPedido {

    private Integer orderId;
    private Integer vehicleId;

    public Integer getOrderId() {
        return orderId;
    }

    public Integer getVehicleId() {
        return vehicleId;
    }

    public boolean needsNewDraft(int vehicle) {
        return orderId == null || vehicleId == null || vehicleId != vehicle;
    }

    public void created(int order, int vehicle) {
        orderId = order;
        vehicleId = vehicle;
    }
}
