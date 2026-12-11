package com.vehicleinventory.vehicle.core.entity;

import com.vehicleinventory.vehicle.core.enums.VehicleStatus;
import com.vehicleinventory.vehicle.core.exception.VehicleStateConflict;
import com.vehicleinventory.vehicle.core.valueobject.LicensePlate;
import com.vehicleinventory.vehicle.core.valueobject.Price;
import java.util.Objects;
import java.util.UUID;

public record VehicleUnit(UUID id, UUID modelId, LicensePlate licensePlate, String color,
                          Price price, VehicleStatus status, long version, Reservation reservation) {
    public VehicleUnit(UUID id, UUID modelId, LicensePlate licensePlate, String color,
                       Price price, VehicleStatus status, long version) {
        this(id, modelId, licensePlate, color, price, status, version, null);
    }

    public VehicleUnit {
        Objects.requireNonNull(id, "Unit id cannot be null.");
        Objects.requireNonNull(modelId, "Model id cannot be null.");
        Objects.requireNonNull(licensePlate, "License plate cannot be null.");
        Objects.requireNonNull(price, "Price cannot be null.");
        Objects.requireNonNull(status, "Status cannot be null.");
        if (color == null || color.isBlank() || color.strip().length() > 50) {
            throw new IllegalArgumentException("Color must contain 1 to 50 characters.");
        }
        color = color.strip();
        if ((status == VehicleStatus.AVAILABLE) != (reservation == null)) {
            throw new IllegalArgumentException("Reservation must match unit status.");
        }
        if (version < 0) {
            throw new IllegalArgumentException("Version cannot be negative.");
        }
    }

    public void requireAvailable() {
        if (status != VehicleStatus.AVAILABLE) {
            throw new VehicleStateConflict();
        }
    }

    public VehicleUnit edit(UUID newModelId, String newColor, Price newPrice) {
        requireAvailable();
        return new VehicleUnit(id, newModelId, licensePlate, newColor, newPrice, status, version);
    }

    public VehicleUnit reserve(Reservation owner) {
        requireAvailable();
        return new VehicleUnit(id, modelId, licensePlate, color, price, VehicleStatus.RESERVED, version, owner);
    }

    public VehicleUnit confirmSale(Reservation owner) {
        if (status != VehicleStatus.RESERVED || !owner.equals(reservation)) {
            throw new VehicleStateConflict();
        }
        return new VehicleUnit(id, modelId, licensePlate, color, price, VehicleStatus.SOLD, version, owner);
    }

    public VehicleUnit release(Reservation owner, boolean releaseSoldUnit) {
        if (!owner.equals(reservation) || (status == VehicleStatus.SOLD && !releaseSoldUnit)) {
            throw new VehicleStateConflict();
        }
        return new VehicleUnit(id, modelId, licensePlate, color, price, VehicleStatus.AVAILABLE, version);
    }

    public record Reservation(UUID sagaId, UUID orderId) {
        public Reservation {
            Objects.requireNonNull(sagaId);
            Objects.requireNonNull(orderId);
        }
    }

    public static VehicleUnit register(UUID modelId, LicensePlate plate, String color, Price price) {
        return new VehicleUnit(UUID.randomUUID(), modelId, plate, color, price, VehicleStatus.AVAILABLE, 0);
    }
}
