package com.vehicleinventory.vehicle.core.usecase;

import com.vehicleinventory.vehicle.core.usecase.inputport.RegisterVehicleModelInputPort;

import com.vehicleinventory.vehicle.core.entity.VehicleModel;
import com.vehicleinventory.vehicle.core.gateway.VehicleModelGateway;

public final class RegisterVehicleModel implements RegisterVehicleModelInputPort {
    private final VehicleModelGateway gateway;

    public RegisterVehicleModel(VehicleModelGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public VehicleModel execute(Command command) {
        return gateway.create(VehicleModel.register(command.brand(), command.model(), command.year()));
    }

}
