package com.vehicleinventory.vehicle.core.usecase.inputport;

import com.vehicleinventory.vehicle.core.entity.VehicleModel;
import com.vehicleinventory.vehicle.core.gateway.PageResult;
import java.util.UUID;

public interface ConsultVehicleModelsInputPort {
    VehicleModel findById(UUID id);
    PageResult<VehicleModel> list(int page, int size);
}

