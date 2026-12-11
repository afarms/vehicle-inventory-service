package com.vehicleinventory.vehicle.core.usecase.inputport;

import com.vehicleinventory.vehicle.core.entity.CatalogUnit;
import com.vehicleinventory.vehicle.core.entity.VehicleUnit;
import com.vehicleinventory.vehicle.core.enums.VehicleStatus;
import com.vehicleinventory.vehicle.core.gateway.PageResult;
import java.util.UUID;

public interface ConsultVehicleUnitsInputPort {
    VehicleUnit findById(UUID id);
    PageResult<CatalogUnit> list(int page, int size, UUID modelId, String plate, VehicleStatus status);
}

