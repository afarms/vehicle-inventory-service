package com.vehicleinventory.vehicle.core.usecase.inputport;

import com.vehicleinventory.vehicle.core.valueobject.Price;

public sealed interface InventoryEvent {
    record Reserved(Price price) implements InventoryEvent {}

    record Unavailable(Reason reason) implements InventoryEvent {
        public enum Reason {
            ALREADY_RESERVED, ALREADY_SOLD, NOT_FOUND
        }
    }

    record Applied(Result result) implements InventoryEvent {
        public enum Result {
            APPLIED, ALREADY_APPLIED
        }
    }
}
