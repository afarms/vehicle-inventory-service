package com.vehicleinventory.vehicle.core.usecase;

import com.vehicleinventory.vehicle.core.usecase.inputport.RegisterVehicleUnitInputPort;

import com.vehicleinventory.vehicle.core.entity.VehicleUnit;
import com.vehicleinventory.vehicle.core.exception.ResourceNotFoundException;
import com.vehicleinventory.vehicle.core.gateway.VehicleModelGateway;
import com.vehicleinventory.vehicle.core.gateway.VehicleUnitGateway;
import com.vehicleinventory.vehicle.core.valueobject.LicensePlate;
import com.vehicleinventory.vehicle.core.valueobject.Price;

public final class RegisterVehicleUnit implements RegisterVehicleUnitInputPort {
    private final VehicleModelGateway models;
    private final VehicleUnitGateway units;

    public RegisterVehicleUnit(VehicleModelGateway models, VehicleUnitGateway units) {
        this.models = models;
        this.units = units;
    }

    @Override
    public VehicleUnit execute(Command command) {
        var unit = VehicleUnit.register(command.modelId(), new LicensePlate(command.licensePlate()),
                command.color(), new Price(command.price()));
        models.findById(command.modelId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle model not found."));
        return units.create(unit);
    }

}
