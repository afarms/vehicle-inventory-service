package com.vehicleinventory.vehicle.infrastructure.configuration;

import com.vehicleinventory.vehicle.core.gateway.VehicleModelGateway;
import com.vehicleinventory.vehicle.core.gateway.VehicleUnitGateway;
import com.vehicleinventory.vehicle.core.usecase.*;
import com.vehicleinventory.vehicle.core.usecase.inputport.*;
import com.vehicleinventory.vehicle.interfaceadapter.controller.VehicleController;
import com.vehicleinventory.vehicle.presenter.VehiclePresenter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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
    VehiclePresenter vehiclePresenter() {
        return new VehiclePresenter();
    }

    @Bean
    VehicleController vehicleController(RegisterVehicleModelInputPort registerModel, RegisterVehicleUnitInputPort registerUnit,
                                        ConsultVehicleModelsInputPort models, ConsultVehicleUnitsInputPort units,
                                        VehiclePresenter presenter) {
        return new VehicleController(registerModel, registerUnit, models, units, presenter);
    }
}
