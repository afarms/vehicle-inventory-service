package com.vehicleinventory.vehicle.core.usecase;

import com.vehicleinventory.vehicle.core.usecase.inputport.ConsultVehicleUnitsInputPort;

import com.vehicleinventory.vehicle.core.entity.CatalogUnit;
import com.vehicleinventory.vehicle.core.entity.VehicleUnit;
import com.vehicleinventory.vehicle.core.enums.VehicleStatus;
import com.vehicleinventory.vehicle.core.exception.ResourceNotFoundException;
import com.vehicleinventory.vehicle.core.gateway.*;
import com.vehicleinventory.vehicle.core.valueobject.LicensePlate;
import java.util.UUID;

public final class ConsultVehicleUnits implements ConsultVehicleUnitsInputPort {
    private final VehicleUnitGateway gateway;

    public ConsultVehicleUnits(VehicleUnitGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public VehicleUnit findById(UUID id) {
        return gateway.findById(id).orElseThrow(() -> new ResourceNotFoundException("Vehicle unit not found."));
    }

    @Override
    public PageResult<CatalogUnit> list(int page, int size, UUID modelId, String plate, VehicleStatus status) {
        return gateway.findAll(new PageQuery(page, size), modelId,
                plate == null ? null : new LicensePlate(plate), status);
    }
}
