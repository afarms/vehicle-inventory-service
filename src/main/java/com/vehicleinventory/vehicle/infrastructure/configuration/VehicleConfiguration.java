package com.vehicleinventory.vehicle.infrastructure.configuration;

import com.vehicleinventory.vehicle.core.gateway.InventorySagaGateway;
import com.vehicleinventory.vehicle.core.gateway.VehicleModelGateway;
import com.vehicleinventory.vehicle.core.gateway.VehicleUnitGateway;
import com.vehicleinventory.vehicle.core.usecase.*;
import com.vehicleinventory.vehicle.core.usecase.inputport.*;
import com.vehicleinventory.vehicle.interfaceadapter.controller.VehicleController;
import com.vehicleinventory.vehicle.presenter.VehiclePresenter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class VehicleConfiguration {
    @Bean
    RegisterVehicleModelInputPort registerVehicleModel(VehicleModelGateway models) {
        return new RegisterVehicleModel(models);
    }

    @Bean
    RegisterVehicleUnitInputPort registerVehicleUnit(VehicleModelGateway models, VehicleUnitGateway units) {
        return new RegisterVehicleUnit(models, units);
    }

    @Bean
    ConsultVehicleModelsInputPort consultVehicleModels(VehicleModelGateway models) {
        return new ConsultVehicleModels(models);
    }

    @Bean
    ConsultVehicleUnitsInputPort consultVehicleUnits(VehicleUnitGateway units) {
        return new ConsultVehicleUnits(units);
    }

    @Bean
    EditVehicleUnitInputPort editVehicleUnit(VehicleModelGateway models, VehicleUnitGateway units,
                                            TransactionTemplate transactions) {
        var edit = new EditVehicleUnit(models, units);
        return command -> transactions.execute(status -> edit.execute(command));
    }

    @Bean
    ProcessInventoryCommandInputPort processInventoryCommand(VehicleUnitGateway units, InventorySagaGateway sagas) {
        return new ProcessInventoryCommand(units, sagas);
    }

    @Bean
    VehiclePresenter vehiclePresenter() {
        return new VehiclePresenter();
    }

    @Bean
    VehicleController vehicleController(RegisterVehicleModelInputPort registerModel, RegisterVehicleUnitInputPort registerUnit,
                                        ConsultVehicleModelsInputPort models, ConsultVehicleUnitsInputPort units,
                                        EditVehicleUnitInputPort edit, VehiclePresenter presenter) {
        return new VehicleController(registerModel, registerUnit, models, units, edit, presenter);
    }
}
