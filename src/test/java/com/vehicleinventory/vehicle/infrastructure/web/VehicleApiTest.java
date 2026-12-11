package com.vehicleinventory.vehicle.infrastructure.web;

import com.vehicleinventory.vehicle.core.entity.VehicleModel;
import com.vehicleinventory.vehicle.core.gateway.*;
import com.vehicleinventory.vehicle.core.usecase.*;
import com.vehicleinventory.vehicle.interfaceadapter.controller.VehicleController;
import com.vehicleinventory.vehicle.presenter.VehiclePresenter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.Optional;
import java.util.UUID;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class VehicleApiTest {
    private final VehicleModelGateway models = mock(VehicleModelGateway.class);
    private final VehicleUnitGateway units = mock(VehicleUnitGateway.class);
    private MockMvc api;

    @BeforeEach
    void setUp() {
        //arrange
        var controller = new VehicleController(new RegisterVehicleModel(models),
                new RegisterVehicleUnit(models, units), new ConsultVehicleModels(models),
                new ConsultVehicleUnits(units), new EditVehicleUnit(models, units), new VehiclePresenter());
        api = MockMvcBuilders.standaloneSetup(new VehicleModelRestController(controller),
                        new VehicleUnitRestController(controller))
                .setControllerAdvice(new ApiExceptionHandler()).build();
    }

    @Test
    void createsModelAndReturnsLocation() throws Exception {
        //arrange
        when(models.create(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var request = post("/api/v1/vehicle-models").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"brand":"Toyota","model":"Corolla","year":2025}
                        """);

        //act
        var result = api.perform(request);

        //assert
        result.andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.brand").value("Toyota"));
    }

    @Test
    void rejectsMissingRequiredFields() throws Exception {
        //arrange
        var request = post("/api/v1/vehicle-units").contentType(MediaType.APPLICATION_JSON).content("{}");

        //act
        var result = api.perform(request);

        //assert
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.price").exists());

        //verify
        verifyNoInteractions(units, models);
    }

    @Test
    void malformedUuidIsBadRequest() throws Exception {
        //arrange
        var request = get("/api/v1/vehicle-units/not-a-uuid");

        //act
        var result = api.perform(request);

        //assert
        result.andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidPagination() throws Exception {
        //arrange
        var request = get("/api/v1/vehicle-models?size=101");

        //act
        var result = api.perform(request);

        //assert
        result.andExpect(status().isBadRequest());
    }

    @Test
    void unknownModelIsNotFound() throws Exception {
        //arrange
        var id = UUID.randomUUID();
        when(models.findById(id)).thenReturn(Optional.empty());
        var request = get("/api/v1/vehicle-models/" + id);

        //act
        var result = api.perform(request);

        //assert
        result.andExpect(status().isNotFound());
    }

    @Test
    void databaseConflictDoesNotLeakDatabaseDetails() throws Exception {
        //arrange
        when(models.create(any())).thenThrow(new DataIntegrityViolationException("internal SQL secret"));
        var request = post("/api/v1/vehicle-models").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"brand":"Toyota","model":"Corolla","year":2025}
                        """);

        //act
        var result = api.perform(request);

        //assert
        result.andExpect(status().isConflict())
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("internal SQL secret"))));
    }

    @Test
    void registrationEnforcesStatusAndNormalizesPlate() throws Exception {
        //arrange
        var model = VehicleModel.register("Toyota", "Corolla", 2025);
        when(models.findById(model.id())).thenReturn(Optional.of(model));
        when(units.create(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var request = post("/api/v1/vehicle-units").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"modelId":"%s","licensePlate":"abc-1234","color":"Prata","price":10.50}
                        """.formatted(model.id()));

        //act
        var result = api.perform(request);

        //assert
        result.andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.licensePlate").value("ABC1234"))
                .andExpect(jsonPath("$.formattedLicensePlate").value("ABC-1234"));
    }

    @Test
    void invalidPlateAndPriceAreBadRequest() throws Exception {
        //arrange
        var id = UUID.randomUUID();
        var invalidPlate = post("/api/v1/vehicle-units").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"modelId":"%s","licensePlate":"invalid","color":"Prata","price":10}
                        """.formatted(id));
        var invalidPrice = post("/api/v1/vehicle-units").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"modelId":"%s","licensePlate":"ABC1234","color":"Prata","price":0}
                        """.formatted(id));

        //act
        var plateResult = api.perform(invalidPlate);
        var priceResult = api.perform(invalidPrice);

        //assert
        plateResult.andExpect(status().isBadRequest());
        priceResult.andExpect(status().isBadRequest());

        //verify
        verifyNoInteractions(models, units);
    }
}
