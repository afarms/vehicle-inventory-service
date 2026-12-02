package com.vehicleinventory.vehicle.core.gateway;

public record PageQuery(int page, int size) {
    public PageQuery {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Page must be nonnegative and size between 1 and 100, within supported offset.");
        }
    }
}
