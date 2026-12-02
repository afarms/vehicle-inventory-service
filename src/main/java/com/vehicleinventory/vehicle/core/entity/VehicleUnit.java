package com.vehicleinventory.vehicle.core.entity;

import com.vehicleinventory.vehicle.core.enums.VehicleStatus;
import com.vehicleinventory.vehicle.core.valueobject.LicensePlate;
import com.vehicleinventory.vehicle.core.valueobject.Price;
import java.util.Objects;
import java.util.UUID;

public record VehicleUnit(UUID id, UUID modelId, LicensePlate licensePlate, String color,
                          Price price, VehicleStatus status, long version) {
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
        if (version < 0) {
            throw new IllegalArgumentException("Version cannot be negative.");
        }
    }

    public static VehicleUnit register(UUID modelId, LicensePlate plate, String color, Price price) {
        return new VehicleUnit(UUID.randomUUID(), modelId, plate, color, price, VehicleStatus.AVAILABLE, 0);
    }
}
