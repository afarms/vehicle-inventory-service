package com.vehicleinventory.vehicle.core.valueobject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record Price(BigDecimal value) {
    public Price {
        Objects.requireNonNull(value, "Price cannot be null.");
        if (value.signum() <= 0) {
            throw new IllegalArgumentException("Price must be greater than zero.");
        }
        try {
            value = value.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("Price must have at most two decimal places.", exception);
        }
        if (value.precision() > 19) {
            throw new IllegalArgumentException("Price exceeds the supported precision.");
        }
    }
}
