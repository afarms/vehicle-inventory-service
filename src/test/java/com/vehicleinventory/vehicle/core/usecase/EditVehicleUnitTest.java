package com.vehicleinventory.vehicle.core.usecase;

import com.vehicleinventory.vehicle.core.entity.VehicleModel;
import com.vehicleinventory.vehicle.core.entity.VehicleUnit;
import com.vehicleinventory.vehicle.core.exception.VehicleStateConflict;
import com.vehicleinventory.vehicle.core.gateway.VehicleModelGateway;
import com.vehicleinventory.vehicle.core.gateway.VehicleUnitGateway;
import com.vehicleinventory.vehicle.core.usecase.inputport.EditVehicleUnitInputPort.Command;
import com.vehicleinventory.vehicle.core.valueobject.LicensePlate;
import com.vehicleinventory.vehicle.core.valueobject.Price;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class EditVehicleUnitTest {
    private final VehicleModelGateway models = mock(VehicleModelGateway.class);
    private final VehicleUnitGateway units = mock(VehicleUnitGateway.class);
    private final EditVehicleUnit edit = new EditVehicleUnit(models, units);
    private final VehicleModel originalModel = VehicleModel.register("Toyota", "Corolla", 2025);
    private final VehicleUnit original = VehicleUnit.register(originalModel.id(), new LicensePlate("ABC1234"),
            "Prata", new Price(BigDecimal.TEN));

    @Test
    void changesOnlyTheSelectedUnitAndReusesTheResolvedModel() {
        //arrange
        var target = VehicleModel.register("Honda", "Civic", 2024);
        when(units.findByIdForUpdate(original.id())).thenReturn(Optional.of(original));
        when(models.findOrCreate(any())).thenReturn(target);
        when(units.update(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var command = new Command(original.id(), " Azul ", new BigDecimal("34.50"), "Honda", "Civic", 2024);

        //act
        var updated = edit.execute(command);

        //assert
        assertThat(updated.id()).isEqualTo(original.id());
        assertThat(updated.modelId()).isEqualTo(target.id());
        assertThat(updated.licensePlate()).isEqualTo(original.licensePlate());
        assertThat(updated.color()).isEqualTo("Azul");
        assertThat(updated.price().value()).isEqualByComparingTo("34.50");
        assertThat(original.modelId()).isEqualTo(originalModel.id());

        //verify
        verify(units).update(updated);
        verify(models, never()).create(any());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void refusesToEditReservedAndSoldUnits(boolean sold) {
        //arrange
        var owner = new VehicleUnit.Reservation(UUID.randomUUID(), UUID.randomUUID());
        var reserved = original.reserve(owner);
        var unit = sold ? reserved.confirmSale(owner) : reserved;
        when(units.findByIdForUpdate(unit.id())).thenReturn(Optional.of(unit));
        var command = new Command(unit.id(), "Azul", null, "Honda", "Civic", 2024);

        //act
        var error = catchThrowable(() -> edit.execute(command));

        //assert
        assertThat(error).isInstanceOf(VehicleStateConflict.class);

        //verify
        verifyNoInteractions(models);
        verify(units, never()).update(any());
    }
}
