package com.vehicleinventory.vehicle.interfaceadapter.controller;

import com.vehicleinventory.vehicle.core.gateway.PageResult;
import com.vehicleinventory.vehicle.core.enums.VehicleStatus;
import com.vehicleinventory.vehicle.core.usecase.inputport.*;
import com.vehicleinventory.vehicle.interfaceadapter.dto.ModelData;
import com.vehicleinventory.vehicle.interfaceadapter.dto.UnitData;
import com.vehicleinventory.vehicle.presenter.VehiclePresenter;
import java.math.BigDecimal;
import java.util.UUID;

public final class VehicleController {
    private final RegisterVehicleModelInputPort registerModel;
    private final RegisterVehicleUnitInputPort registerUnit;
    private final ConsultVehicleModelsInputPort consultModels;
    private final ConsultVehicleUnitsInputPort consultUnits;
    private final EditVehicleUnitInputPort editUnit;
    private final VehiclePresenter presenter;

    public VehicleController(RegisterVehicleModelInputPort registerModel, RegisterVehicleUnitInputPort registerUnit,
                             ConsultVehicleModelsInputPort consultModels, ConsultVehicleUnitsInputPort consultUnits,
                             EditVehicleUnitInputPort editUnit, VehiclePresenter presenter) {
        this.registerModel = registerModel;
        this.registerUnit = registerUnit;
        this.consultModels = consultModels;
        this.consultUnits = consultUnits;
        this.editUnit = editUnit;
        this.presenter = presenter;
    }

    public ModelData register(CreateModel input) {
        return presenter.present(registerModel.execute(
                new RegisterVehicleModelInputPort.Command(input.brand(), input.model(), input.year())));
    }

    public UnitData register(CreateUnit input) {
        return presenter.present(registerUnit.execute(new RegisterVehicleUnitInputPort.Command(
                input.modelId(), input.licensePlate(), input.color(), input.price())));
    }

    public ModelData model(UUID id) {
        return presenter.present(consultModels.findById(id));
    }

    public UnitData unit(UUID id) {
        return presenter.present(consultUnits.findById(id));
    }

    public PageResult<ModelData> models(int page, int size) {
        return consultModels.list(page, size).map(presenter::present);
    }

    public UnitData edit(EditVehicleUnitInputPort.Command command) {
        return presenter.present(editUnit.execute(command));
    }

    public PageResult<UnitData> units(int page, int size, UUID modelId, String plate, VehicleStatus status) {
        return consultUnits.list(page, size, modelId, plate, status).map(presenter::present);
    }

    public record CreateModel(String brand, String model, int year) {}
    public record CreateUnit(UUID modelId, String licensePlate, String color, BigDecimal price) {}
}
