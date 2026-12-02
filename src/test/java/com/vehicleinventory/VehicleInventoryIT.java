package com.vehicleinventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vehicleinventory.vehicle.infrastructure.persistence.entity.VehicleUnitJpaEntity;
import com.vehicleinventory.vehicle.infrastructure.persistence.repository.SpringVehicleUnitRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class VehicleInventoryIT {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17")
            .withDatabaseName("vehicle_inventory");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired MockMvc api;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired SpringVehicleUnitRepository units;

    @BeforeEach
    void cleanData() {
        //arrange
        jdbc.update("DELETE FROM vehicle_unit");
        jdbc.update("DELETE FROM vehicle_model");
    }

    @Test
    void migrationsRunOnceAndHibernateValidatesTheSchema() {
        //arrange
        var query = "SELECT count(*) FROM databasechangelog";

        //act
        var appliedChanges = jdbc.queryForObject(query, Long.class);

        // assert
        assertThat(appliedChanges).isEqualTo(2L);
    }

    @Test
    void registersRetrievesFiltersAndRejectsDuplicates() throws Exception {
        //arrange
        String modelId = createModel();
        String unitId = createUnit(modelId);

        //act
        var duplicateModel = api.perform(post("/api/v1/vehicle-models").contentType(APPLICATION_JSON)
                .content(modelBody()));
        var model = api.perform(get("/api/v1/vehicle-models/" + modelId));
        var unit = api.perform(get("/api/v1/vehicle-units/" + unitId));
        var filtered = api.perform(get("/api/v1/vehicle-units")
                .param("licensePlate", "abc-1234").param("modelId", modelId));
        var absentModel = api.perform(get("/api/v1/vehicle-units")
                .param("modelId", UUID.randomUUID().toString()));
        var duplicatePlate = api.perform(post("/api/v1/vehicle-units").contentType(APPLICATION_JSON)
                .content(unitBody(modelId, "ABC1234")));
        var anotherUnit = api.perform(post("/api/v1/vehicle-units").contentType(APPLICATION_JSON)
                .content(unitBody(modelId, "ABC1D23")));
        var secondPage = api.perform(get("/api/v1/vehicle-units?size=1&page=1"));

        // assert
        duplicateModel.andExpect(status().isConflict());
        model.andExpect(status().isOk()).andExpect(jsonPath("$.brand").value("Toyota"));
        unit.andExpect(status().isOk()).andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.version").value(0));
        filtered.andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].id").value(unitId));
        absentModel.andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());
        duplicatePlate.andExpect(status().isConflict());
        anotherUnit.andExpect(status().isCreated());
        secondPage.andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2)).andExpect(jsonPath("$.items.length()").value(1));
    }

    @Test
    void preventsOrphanedUnitsAndNonPositivePriceAtDatabaseLevel() throws Exception {
        //arrange
        var modelId = UUID.fromString(createModel());
        var missingModelId = UUID.randomUUID();
        var insert = "INSERT INTO vehicle_unit (id,model_id,license_plate,color,price) VALUES (?,?,?,?,?)";
        var request = post("/api/v1/vehicle-units").contentType(APPLICATION_JSON)
                .content(unitBody(missingModelId.toString(), "ABC1234"));

        //act
        var response = api.perform(request);
        var invalidPrice = catchThrowable(() -> jdbc.update(insert,
                UUID.randomUUID(), modelId, "ABC1234", "Prata", 0));
        var orphanedUnit = catchThrowable(() -> jdbc.update(insert,
                UUID.randomUUID(), missingModelId, "ABC1234", "Prata", 10));

        // assert
        response.andExpect(status().isNotFound());
        assertThat(invalidPrice).isInstanceOf(DataIntegrityViolationException.class);
        assertThat(orphanedUnit).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void jpaVersionRejectsAStaleUpdate() throws Exception {
        //arrange
        var id = UUID.fromString(createUnit(createModel()));
        var original = units.findById(id).orElseThrow();
        var first = new VehicleUnitJpaEntity(original.getId(), original.getModelId(), original.getLicensePlate(),
                "Azul", original.getPrice(), original.getStatus(), original.getVersion());
        var second = new VehicleUnitJpaEntity(original.getId(), original.getModelId(), original.getLicensePlate(),
                "Preto", original.getPrice(), original.getStatus(), original.getVersion());

        //act
        var updated = units.saveAndFlush(first);
        var error = catchThrowable(() -> units.saveAndFlush(second));

        // assert
        assertThat(updated.getVersion()).isEqualTo(original.getVersion() + 1);
        assertThat(error).isInstanceOf(OptimisticLockingFailureException.class);
    }

    @Test
    void servesSwaggerUiAndOpenApi() throws Exception {
        //arrange
        var docsRequest = get("/v3/api-docs");
        var uiRequest = get("/swagger-ui/index.html");

        //act
        var docs = api.perform(docsRequest);
        var ui = api.perform(uiRequest);

        // assert
        docs.andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/vehicle-models']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/vehicle-units']").exists());
        ui.andExpect(status().isOk());
    }

    private String createModel() throws Exception {
        var body = api.perform(post("/api/v1/vehicle-models").contentType(APPLICATION_JSON)
                        .content(modelBody())).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asText();
    }

    private String createUnit(String modelId) throws Exception {
        var body = api.perform(post("/api/v1/vehicle-units").contentType(APPLICATION_JSON)
                        .content(unitBody(modelId, "abc-1234"))).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asText();
    }

    private String modelBody() {
        return """
                {"brand":"Toyota","model":"Corolla","year":2025}
                """;
    }

    private String unitBody(String modelId, String plate) {
        return """
                {"modelId":"%s","licensePlate":"%s","color":"Prata","price":125000.00}
                """.formatted(modelId, plate);
    }
}
