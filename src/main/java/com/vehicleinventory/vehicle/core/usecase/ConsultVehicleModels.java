package com.vehicleinventory.vehicle.core.usecase;

import com.vehicleinventory.vehicle.core.usecase.inputport.ConsultVehicleModelsInputPort;

import com.vehicleinventory.vehicle.core.entity.VehicleModel;
import com.vehicleinventory.vehicle.core.exception.ResourceNotFoundException;
import com.vehicleinventory.vehicle.core.gateway.*;
import java.util.UUID;

public final class ConsultVehicleModels implements ConsultVehicleModelsInputPort {
    private final VehicleModelGateway gateway;

    public ConsultVehicleModels(VehicleModelGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public VehicleModel findById(UUID id) {
        return gateway.findById(id).orElseThrow(() -> new ResourceNotFoundException("Vehicle model not found."));
    }

    @Override
    public PageResult<VehicleModel> list(int page, int size) {
        return gateway.findAll(new PageQuery(page, size));
    }
}
