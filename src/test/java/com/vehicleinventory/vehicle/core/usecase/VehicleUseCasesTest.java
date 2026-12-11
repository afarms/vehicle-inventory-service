package com.vehicleinventory.vehicle.core.usecase;

import com.vehicleinventory.vehicle.core.entity.*;
import com.vehicleinventory.vehicle.core.usecase.inputport.RegisterVehicleModelInputPort;
import com.vehicleinventory.vehicle.core.usecase.inputport.RegisterVehicleUnitInputPort;
import com.vehicleinventory.vehicle.core.enums.VehicleStatus;
import com.vehicleinventory.vehicle.core.exception.ResourceNotFoundException;
import com.vehicleinventory.vehicle.core.gateway.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class VehicleUseCasesTest {
    private final VehicleModelGateway models = mock(VehicleModelGateway.class);
    private final VehicleUnitGateway units = mock(VehicleUnitGateway.class);

    @Test
    void registersAvailableUnitWithNormalizedPlateAndZeroVersion() {
        //arrange
        var model = VehicleModel.register("Toyota", "Corolla", 2025);
        when(models.findById(model.id())).thenReturn(Optional.of(model));
        when(units.create(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var useCase = new RegisterVehicleUnit(models, units);
        var command = new RegisterVehicleUnitInputPort.Command(
                model.id(), "abc-1234", " Prata ", new BigDecimal("125000.00"));

        //act
        var result = useCase.execute(command);

        //assert
        assertThat(result.id()).isNotNull();
        assertThat(result.modelId()).isEqualTo(model.id());
        assertThat(result.licensePlate().value()).isEqualTo("ABC1234");
        assertThat(result.color()).isEqualTo("Prata");
        assertThat(result.status()).isEqualTo(VehicleStatus.AVAILABLE);
        assertThat(result.version()).isZero();

        //verify
        verify(units).create(result);
    }

    @Test
    void doesNotPersistUnitWithoutExistingModel() {
        //arrange
        var id = UUID.randomUUID();
        when(models.findById(id)).thenReturn(Optional.empty());
        var useCase = new RegisterVehicleUnit(models, units);
        var command = new RegisterVehicleUnitInputPort.Command(id, "ABC1D23", "Preto", BigDecimal.TEN);

        //act
        var error = catchThrowable(() -> useCase.execute(command));

        //assert
        assertThat(error).isInstanceOf(ResourceNotFoundException.class);

        //verify
        verifyNoInteractions(units);
    }

    @Test
    void rejectsInvalidPriceBeforeAccessingPersistence() {
        //arrange
        var useCase = new RegisterVehicleUnit(models, units);
        var command = new RegisterVehicleUnitInputPort.Command(UUID.randomUUID(), "ABC1D23", "Preto", BigDecimal.ZERO);

        //act
        var error = catchThrowable(() -> useCase.execute(command));

        //assert
        assertThat(error).isInstanceOf(IllegalArgumentException.class);

        //verify
        verifyNoInteractions(models, units);
    }

    @Test
    void generatesModelIdAndTrimsNames() {
        //arrange
        when(models.create(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var useCase = new RegisterVehicleModel(models);
        var command = new RegisterVehicleModelInputPort.Command(" Toyota ", " Corolla ", 2025);

        //act
        var model = useCase.execute(command);

        //assert
        assertThat(model.id()).isNotNull();
        assertThat(model.brand()).isEqualTo("Toyota");
        assertThat(model.model()).isEqualTo("Corolla");
    }

    @Test
    void rejectsMissingModelNameAndInvalidYear() {
        //arrange
        var brand = "Toyota";
        var model = "Corolla";

        //act
        var blankBrand = catchThrowable(() -> VehicleModel.register(" ", model, 2025));
        var zeroYear = catchThrowable(() -> VehicleModel.register(brand, model, 0));
        var excessiveYear = catchThrowable(() -> VehicleModel.register(brand, model, 10000));

        //assert
        assertThat(blankBrand).isInstanceOf(IllegalArgumentException.class);
        assertThat(zeroYear).isInstanceOf(IllegalArgumentException.class);
        assertThat(excessiveYear).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void normalizesSearchPlateBeforeCallingGateway() {
        //arrange
        var expected = new PageResult<CatalogUnit>(
                java.util.List.of(), 0, 20, 0);
        when(units.findAll(any(), any(), any(), any())).thenReturn(expected);
        var useCase = new ConsultVehicleUnits(units);

        //act
        var result = useCase.list(0, 20, null, "abc-1234", VehicleStatus.AVAILABLE);

        //assert
        assertThat(result).isEqualTo(expected);

        //verify
        verify(units).findAll(new PageQuery(0, 20), null,
                new com.vehicleinventory.vehicle.core.valueobject.LicensePlate("ABC1234"), VehicleStatus.AVAILABLE);
    }

    @Test
    void rejectsUnboundedAndOverflowingPagination() {
        //arrange
        int negativePage = -1;
        int excessiveSize = 101;
        int overflowingPage = Integer.MAX_VALUE;

        //act
        var negativePageError = catchThrowable(() -> new PageQuery(negativePage, 20));
        var excessiveSizeError = catchThrowable(() -> new PageQuery(0, excessiveSize));
        var offsetOverflowError = catchThrowable(() -> new PageQuery(overflowingPage, 100));

        //assert
        assertThat(negativePageError).isInstanceOf(IllegalArgumentException.class);
        assertThat(excessiveSizeError).isInstanceOf(IllegalArgumentException.class);
        assertThat(offsetOverflowError).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void missingUnitRaisesNotFound() {
        //arrange
        var id = UUID.randomUUID();
        when(units.findById(id)).thenReturn(Optional.empty());
        var useCase = new ConsultVehicleUnits(units);

        //act
        var error = catchThrowable(() -> useCase.findById(id));

        //assert
        assertThat(error).isInstanceOf(ResourceNotFoundException.class);
    }
}
