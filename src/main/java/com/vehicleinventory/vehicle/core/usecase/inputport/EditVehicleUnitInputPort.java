package com.vehicleinventory.vehicle.core.usecase.inputport;

import com.vehicleinventory.vehicle.core.entity.VehicleUnit;
import java.math.BigDecimal;
import java.util.UUID;

public interface EditVehicleUnitInputPort {
    VehicleUnit execute(Command command);

    record Command(UUID id, String color, BigDecimal price, String brand, String model, Integer year) {}
}
