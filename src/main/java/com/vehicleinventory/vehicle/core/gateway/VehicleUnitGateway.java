package com.vehicleinventory.vehicle.core.gateway;

import com.vehicleinventory.vehicle.core.entity.CatalogUnit;
import com.vehicleinventory.vehicle.core.entity.VehicleUnit;
import com.vehicleinventory.vehicle.core.enums.VehicleStatus;
import com.vehicleinventory.vehicle.core.valueobject.LicensePlate;
import java.util.Optional;
import java.util.UUID;

public interface VehicleUnitGateway {
    VehicleUnit create(VehicleUnit unit);
    Optional<VehicleUnit> findById(UUID id);
    Optional<VehicleUnit> findByIdForUpdate(UUID id);
    VehicleUnit update(VehicleUnit unit);
    PageResult<CatalogUnit> findAll(PageQuery query, UUID modelId, LicensePlate licensePlate, VehicleStatus status);
}
