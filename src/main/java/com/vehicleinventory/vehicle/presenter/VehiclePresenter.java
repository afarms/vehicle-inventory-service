package com.vehicleinventory.vehicle.presenter;

import com.vehicleinventory.vehicle.core.entity.CatalogUnit;
import com.vehicleinventory.vehicle.core.entity.VehicleModel;
import com.vehicleinventory.vehicle.core.entity.VehicleUnit;
import com.vehicleinventory.vehicle.interfaceadapter.dto.ModelData;
import com.vehicleinventory.vehicle.interfaceadapter.dto.UnitData;

public final class VehiclePresenter {
    public ModelData present(VehicleModel model) {
        return new ModelData(model.id(), model.brand(), model.model(), model.year());
    }

    public UnitData present(VehicleUnit unit) {
        return present(unit, null);
    }

    public UnitData present(CatalogUnit item) {
        return present(item.unit(), item.model());
    }

    private UnitData present(VehicleUnit unit, VehicleModel model) {
        return new UnitData(unit.id(), unit.modelId(), unit.licensePlate().value(),
                unit.licensePlate().getFormatted(), unit.color(), unit.price().value(), unit.status().name(),
                unit.version(), model == null ? null : model.brand(), model == null ? null : model.model(),
                model == null ? null : model.year());
    }
}
