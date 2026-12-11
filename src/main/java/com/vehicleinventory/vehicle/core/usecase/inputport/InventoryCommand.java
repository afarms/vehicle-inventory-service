package com.vehicleinventory.vehicle.core.usecase.inputport;

import com.vehicleinventory.vehicle.core.entity.VehicleUnit.Reservation;

import java.util.UUID;

public record InventoryCommand(UUID messageId, UUID correlationId, Reservation owner, UUID unitId,
                               long version, Action action, boolean releaseSoldUnit) {
    public enum Action {
        ReserveVehicle, ConfirmSale, ReleaseReservation
    }
}
