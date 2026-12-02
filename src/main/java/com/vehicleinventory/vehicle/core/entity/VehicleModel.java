package com.vehicleinventory.vehicle.core.entity;

import java.util.Objects;
import java.util.UUID;

public record VehicleModel(UUID id, String brand, String model, int year) {
    public VehicleModel {
        Objects.requireNonNull(id, "Model id cannot be null.");
        brand = requireName(brand, "Brand");
        model = requireName(model, "Model");
        if (year < 1 || year > 9999) {
            throw new IllegalArgumentException("Year must be between 1 and 9999.");
        }
    }

    public static VehicleModel register(String brand, String model, int year) {
        return new VehicleModel(UUID.randomUUID(), brand, model, year);
    }

    private static String requireName(String value, String field) {
        if (value == null || value.isBlank() || value.strip().length() > 100) {
            throw new IllegalArgumentException(field + " must contain 1 to 100 characters.");
        }
        return value.strip();
    }
}
