package com.vehicleinventory.vehicle.core.valueobject;

import java.util.Locale;
import java.util.Objects;

public record LicensePlate(String value) {
    public LicensePlate {
        Objects.requireNonNull(value, "License plate cannot be null.");
        String sanitized = value.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        if (!isValid(sanitized)) {
            throw new IllegalArgumentException("Invalid license plate format: " + value);
        }
        value = sanitized;
    }

    private static boolean isValid(String plate) {
        return plate.matches("[A-Z]{3}[0-9]{4}") || plate.matches("[A-Z]{3}[0-9][A-Z][0-9]{2}");
    }

    public String getFormatted() {
        if (value.matches("[A-Z]{3}[0-9]{4}")) {
            return value.substring(0, 3) + "-" + value.substring(3);
        }
        return value;
    }
}
