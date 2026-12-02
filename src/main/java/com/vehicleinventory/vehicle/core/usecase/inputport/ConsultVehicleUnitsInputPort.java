package com.vehicleinventory.vehicle.core.usecase.inputport;

import com.vehicleinventory.vehicle.core.entity.VehicleUnit;
import com.vehicleinventory.vehicle.core.gateway.PageResult;
import java.util.UUID;

public interface ConsultVehicleUnitsInputPort {
    VehicleUnit findById(UUID id);
    PageResult<VehicleUnit> list(int page, int size, UUID modelId, String plate);
}

