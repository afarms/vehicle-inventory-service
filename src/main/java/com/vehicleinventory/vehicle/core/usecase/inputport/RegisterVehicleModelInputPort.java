package com.vehicleinventory.vehicle.core.usecase.inputport;

import com.vehicleinventory.vehicle.core.entity.VehicleModel;

public interface RegisterVehicleModelInputPort {
    VehicleModel execute(Command command);

    record Command(String brand, String model, int year) {}
}

