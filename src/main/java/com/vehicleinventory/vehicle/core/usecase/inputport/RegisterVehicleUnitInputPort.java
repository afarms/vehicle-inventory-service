package com.vehicleinventory.vehicle.core.usecase.inputport;

import com.vehicleinventory.vehicle.core.entity.VehicleUnit;
import java.math.BigDecimal;
import java.util.UUID;

public interface RegisterVehicleUnitInputPort {
    VehicleUnit execute(Command command);

    record Command(UUID modelId, String licensePlate, String color, BigDecimal price) {}
}

