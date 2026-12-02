package com.vehicleinventory.vehicle.presenter;

import com.vehicleinventory.vehicle.core.entity.VehicleModel;
import com.vehicleinventory.vehicle.core.entity.VehicleUnit;
import com.vehicleinventory.vehicle.interfaceadapter.dto.ModelData;
import com.vehicleinventory.vehicle.interfaceadapter.dto.UnitData;

public final class VehiclePresenter {
    public ModelData present(VehicleModel model) {
        return new ModelData(model.id(), model.brand(), model.model(), model.year());
    }

    public UnitData present(VehicleUnit unit) {
        return new UnitData(unit.id(), unit.modelId(), unit.licensePlate().value(),
                unit.licensePlate().getFormatted(), unit.color(), unit.price().value(),
                unit.status().name(), unit.version());
    }
}
