package com.vehicleinventory.vehicle.core.usecase;

import com.vehicleinventory.vehicle.core.entity.VehicleModel;
import com.vehicleinventory.vehicle.core.entity.VehicleUnit;
import com.vehicleinventory.vehicle.core.exception.ResourceNotFoundException;
import com.vehicleinventory.vehicle.core.gateway.VehicleModelGateway;
import com.vehicleinventory.vehicle.core.gateway.VehicleUnitGateway;
import com.vehicleinventory.vehicle.core.usecase.inputport.EditVehicleUnitInputPort;
import com.vehicleinventory.vehicle.core.valueobject.Price;

public final class EditVehicleUnit implements EditVehicleUnitInputPort {
    private final VehicleModelGateway models;
    private final VehicleUnitGateway units;

    public EditVehicleUnit(VehicleModelGateway models, VehicleUnitGateway units) {
        this.models = models;
        this.units = units;
    }

    @Override
    public VehicleUnit execute(Command command) {
        boolean changesModel = command.brand() != null || command.model() != null || command.year() != null;
        if (!changesModel && command.color() == null && command.price() == null) {
            throw new IllegalArgumentException("Provide at least one field to edit.");
        }
        if (changesModel && (command.brand() == null || command.model() == null || command.year() == null)) {
            throw new IllegalArgumentException("Provide brand, model and year together.");
        }
        var unit = units.findByIdForUpdate(command.id())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle unit not found."));
        unit.requireAvailable();

        var price = command.price() == null ? unit.price() : new Price(command.price());
        var color = command.color() == null ? unit.color() : command.color();
        var modelId = changesModel
                ? models.findOrCreate(VehicleModel.register(command.brand(), command.model(), command.year())).id()
                : unit.modelId();
        return units.update(unit.edit(modelId, color, price));
    }
}
