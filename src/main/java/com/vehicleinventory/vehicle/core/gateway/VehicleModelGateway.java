package com.vehicleinventory.vehicle.core.gateway;

import com.vehicleinventory.vehicle.core.entity.VehicleModel;
import java.util.Optional;
import java.util.UUID;

public interface VehicleModelGateway {
    VehicleModel create(VehicleModel model);
    VehicleModel findOrCreate(VehicleModel model);
    Optional<VehicleModel> findById(UUID id);
    PageResult<VehicleModel> findAll(PageQuery query);
}
