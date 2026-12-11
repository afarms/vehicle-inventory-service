package com.vehicleinventory.vehicle.infrastructure.persistence.mapper;

import com.vehicleinventory.vehicle.core.entity.VehicleModel;
import com.vehicleinventory.vehicle.core.entity.VehicleUnit;
import com.vehicleinventory.vehicle.core.valueobject.LicensePlate;
import com.vehicleinventory.vehicle.core.valueobject.Price;
import com.vehicleinventory.vehicle.infrastructure.persistence.entity.VehicleModelJpaEntity;
import com.vehicleinventory.vehicle.infrastructure.persistence.entity.VehicleUnitJpaEntity;

public final class VehiclePersistenceMapper {
    private VehiclePersistenceMapper() {}

    public static VehicleModel toDomain(VehicleModelJpaEntity model) {
        return new VehicleModel(model.getId(), model.getBrand(), model.getModel(), model.getYear());
    }

    public static VehicleModelJpaEntity toNewEntity(VehicleModel model) {
        return new VehicleModelJpaEntity(model.id(), model.brand(), model.model(), model.year());
    }

    public static VehicleUnit toDomain(VehicleUnitJpaEntity unit) {
        var reservation = unit.getReservationSagaId() == null ? null
                : new VehicleUnit.Reservation(unit.getReservationSagaId(), unit.getReservationOrderId());
        return new VehicleUnit(unit.getId(), unit.getModelId(), new LicensePlate(unit.getLicensePlate()),
                unit.getColor(), new Price(unit.getPrice()), unit.getStatus(), unit.getVersion(), reservation);
    }

    public static VehicleUnitJpaEntity toNewEntity(VehicleUnit unit) {
        // A nullable version tells JPA this is a new entity; Hibernate initializes it to zero.
        return new VehicleUnitJpaEntity(unit.id(), unit.modelId(), unit.licensePlate().value(),
                unit.color(), unit.price().value(), unit.status(), null);
    }
}
