package com.vehicleinventory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vehicleinventory.vehicle.infrastructure.messaging.InventoryCommandHandler;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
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
import org.springframework.test.context.ActiveProfiles;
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
@ActiveProfiles("local")
@Testcontainers
class VehicleInventoryIT {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine")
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
    @Autowired InventoryCommandHandler commands;

    @BeforeEach
    void cleanData() {
        //arrange
        jdbc.update("DELETE FROM processed_saga_commands");
        jdbc.update("DELETE FROM inventory_saga");
        jdbc.update("DELETE FROM vehicle_unit");
        jdbc.update("DELETE FROM vehicle_model");
    }

    @Test
    void migrationsRunOnceAndHibernateValidatesTheSchema() {
        //arrange
        var query = "SELECT count(*) FROM databasechangelog";

        //act
        var appliedChanges = jdbc.queryForObject(query, Long.class);

        //assert
        assertThat(appliedChanges).isEqualTo(4L);
    }

    @Test
    void registersRetrievesFiltersAndRejectsDuplicates() throws Exception {
        //arrange
        String modelId = createModel();
        String unitId = createUnit(modelId);

        //act
        var duplicateModel = api.perform(post("/api/v1/vehicle-models").with(admin()).contentType(APPLICATION_JSON)
                .content(modelBody()));
        var model = api.perform(get("/api/v1/vehicle-models/" + modelId).with(admin()));
        var unit = api.perform(get("/api/v1/vehicle-units/" + unitId).with(admin()));
        var filtered = api.perform(get("/api/v1/vehicle-units").with(admin())
                .param("licensePlate", "abc-1234").param("modelId", modelId));
        var absentModel = api.perform(get("/api/v1/vehicle-units").with(admin())
                .param("modelId", UUID.randomUUID().toString()));
        var duplicatePlate = api.perform(post("/api/v1/vehicle-units").with(admin()).contentType(APPLICATION_JSON)
                .content(unitBody(modelId, "ABC1234")));
        var anotherUnit = api.perform(post("/api/v1/vehicle-units").with(admin()).contentType(APPLICATION_JSON)
                .content(unitBody(modelId, "ABC1D23")));
        var secondPage = api.perform(get("/api/v1/vehicle-units?size=1&page=1").with(admin()));

        //assert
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
        var request = post("/api/v1/vehicle-units").with(admin()).contentType(APPLICATION_JSON)
                .content(unitBody(missingModelId.toString(), "ABC1234"));

        //act
        var response = api.perform(request);
        var invalidPrice = catchThrowable(() -> jdbc.update(insert,
                UUID.randomUUID(), modelId, "ABC1234", "Prata", 0));
        var orphanedUnit = catchThrowable(() -> jdbc.update(insert,
                UUID.randomUUID(), missingModelId, "ABC1234", "Prata", 10));

        //assert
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

        //assert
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

        //assert
        docs.andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/vehicle-models']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/vehicle-units']").exists());
        ui.andExpect(status().isOk());
    }

    @Test
    void reassignsOneUnitAndPreservesSharedModel() throws Exception {
        //arrange
        var original = createModel();
        var first = seedUnit(original, 1, 90);
        var second = seedUnit(original, 2, 80);
        var untouched = seedUnit(original, 3, 70);
        var body = """
                {"brand":"Honda","model":"Civic","year":2024,"color":"Azul","price":42.50}
                """;

        //act
        var replies = concurrently(() -> edit(first, body), () -> edit(second, body));

        //assert
        for (var reply : replies) {
            reply.andExpect(status().isOk()).andExpect(jsonPath("$.color").value("Azul"))
                    .andExpect(jsonPath("$.price").value(42.5));
        }
        var newModel = units.findById(first).orElseThrow().getModelId();
        assertThat(newModel).isNotEqualTo(UUID.fromString(original));
        assertThat(units.findById(second).orElseThrow().getModelId()).isEqualTo(newModel);
        assertThat(units.findById(untouched).orElseThrow().getModelId()).isEqualTo(UUID.fromString(original));
        assertThat(jdbc.queryForObject("SELECT brand FROM vehicle_model WHERE id = ?", String.class,
                UUID.fromString(original))).isEqualTo("Toyota");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM vehicle_model WHERE brand = 'Honda'", Long.class)).isEqualTo(1);
    }

    @Test
    void listsAvailableAndSoldByPriceThenIdAndRejectsEditsToReservedOrSold() throws Exception {
        //arrange
        var model = createModel();
        var expensive = seedUnit(model, 1, 80);
        var tieSecond = seedUnit(model, 3, 15);
        var tieFirst = seedUnit(model, 2, 15);
        var soldExpensive = seedUnit(model, 4, 50);
        var soldCheap = seedUnit(model, 5, 20);
        var reserved = seedUnit(model, 6, 10);
        sell(soldExpensive);
        sell(soldCheap);
        commands.handle(saga(reserved).command("ReserveVehicle", 1, false).body());

        //act
        var available = api.perform(get("/api/v1/vehicle-units?status=AVAILABLE").with(admin()));
        var sold = api.perform(get("/api/v1/vehicle-units?status=SOLD&size=1").with(admin()));
        var soldSecondPage = api.perform(get("/api/v1/vehicle-units?status=SOLD&size=1&page=1").with(admin()));
        var reservedEdit = edit(reserved, "{\"color\":\"Azul\"}");
        var soldEdit = edit(soldCheap, "{\"color\":\"Azul\"}");

        //assert
        available.andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.items[0].id").value(tieFirst.toString()))
                .andExpect(jsonPath("$.items[1].id").value(tieSecond.toString()))
                .andExpect(jsonPath("$.items[2].id").value(expensive.toString()))
                .andExpect(jsonPath("$.items[0].brand").value("Toyota"))
                .andExpect(jsonPath("$.items[0].model").value("Corolla"))
                .andExpect(jsonPath("$.items[0].year").value(2025))
                .andExpect(jsonPath("$.items[0].licensePlate").value("XYZ0002"));
        sold.andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items[0].id").value(soldCheap.toString()))
                .andExpect(jsonPath("$.items[0].status").value("SOLD"));
        soldSecondPage.andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value(soldExpensive.toString()));
        reservedEdit.andExpect(status().isConflict());
        soldEdit.andExpect(status().isConflict());
    }

    @Test
    void concurrentReservationsCommitOneWinnerAndOneUnavailable() throws Exception {
        //arrange
        var unit = seedUnit(createModel(), 1, 125);
        var first = saga(unit).command("ReserveVehicle", 1, false);
        var second = saga(unit).command("ReserveVehicle", 1, false);

        //act
        var responses = concurrently(() -> handle(first), () -> handle(second));

        //assert
        assertThat(responses).extracting(event -> event.path("commandType").asText())
                .containsExactlyInAnyOrder("VehicleReserved", "VehicleUnavailable");
        var winner = responses.stream().filter(event -> event.has("payload") && event.at("/payload/amount").isTextual())
                .findFirst().orElseThrow();
        var loser = responses.stream().filter(event -> event.at("/payload/reason").isTextual())
                .findFirst().orElseThrow();
        assertThat(winner.at("/payload/amount").asText()).isEqualTo("125.00");
        assertThat(winner.at("/payload/currency").asText()).isEqualTo("BRL");
        assertThat(loser.at("/payload/reason").asText()).isEqualTo("ALREADY_RESERVED");
        assertThat(units.findById(unit).orElseThrow().getReservationSagaId().toString())
                .isEqualTo(winner.path("sagaId").asText());
        assertThat(units.findById(unit).orElseThrow().getVersion()).isEqualTo(1);
    }

    @Test
    void duplicateReserveConfirmAndReleaseApplyOnceAndKeepTheirOriginalResponses() throws Exception {
        //arrange
        var unit = seedUnit(createModel(), 1, 125);
        var owner = saga(unit);
        var nextOwner = saga(unit);
        var reserve = owner.command("ReserveVehicle", 1, false);
        var confirm = owner.command("ConfirmSale", 2, false);
        var release = owner.command("ReleaseReservation", 3, true);

        //act
        var repeatedReserve = concurrently(() -> handle(reserve), () -> handle(reserve));
        var confirmed = handle(confirm);
        var repeatedConfirm = handle(confirm);
        var released = handle(release);
        var repeatedRelease = handle(release);
        handle(nextOwner.command("ReserveVehicle", 1, false));
        handle(release);
        var lateConfirm = handle(owner.command("ConfirmSale", 2, false));

        //assert
        assertThat(repeatedReserve.get(0)).isEqualTo(repeatedReserve.get(1));
        assertThat(confirmed).isEqualTo(repeatedConfirm);
        assertThat(released).isEqualTo(repeatedRelease);
        assertThat(confirmed.path("commandType").asText()).isEqualTo("SagaActionApplied");
        assertThat(confirmed.path("sagaVersion").asLong()).isEqualTo(2);
        assertThat(confirmed.at("/payload/appliedMessageId").asText()).isEqualTo(confirm.id().toString());
        assertThat(released.at("/payload/result").asText()).isEqualTo("APPLIED");
        assertThat(lateConfirm).isNull();
        assertThat(units.findById(unit).orElseThrow().getVersion()).isEqualTo(4);
        assertThat(units.findById(unit).orElseThrow().getReservationSagaId()).isEqualTo(nextOwner.id());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM processed_saga_commands", Long.class)).isEqualTo(5);
    }

    @Test
    void earlyCompensationBlocksLateReserveAndLeavesAnotherOwnerIntact() throws Exception {
        //arrange
        var unit = seedUnit(createModel(), 1, 125);
        var owner = saga(unit);
        var canceled = saga(unit);
        handle(owner.command("ReserveVehicle", 1, false));

        //act
        var release = handle(canceled.command("ReleaseReservation", 3, false));
        var lateReserve = handle(canceled.command("ReserveVehicle", 1, false));
        var foreignSale = handle(saga(unit).command("ConfirmSale", 2, false));

        //assert
        assertThat(release.at("/payload/result").asText()).isEqualTo("ALREADY_APPLIED");
        assertThat(lateReserve).isNull();
        assertThat(foreignSale).isNull();
        assertThat(units.findById(unit).orElseThrow().getReservationSagaId()).isEqualTo(owner.id());
        assertThat(units.findById(unit).orElseThrow().getVersion()).isEqualTo(1);
    }

    @Test
    void refusesToReleaseSoldUnitWithoutCompensationAuthorization() throws Exception {
        //arrange
        var unit = seedUnit(createModel(), 1, 125);
        var owner = saga(unit);
        handle(owner.command("ReserveVehicle", 1, false));
        handle(owner.command("ConfirmSale", 2, false));
        var release = owner.command("ReleaseReservation", 3, false);
        var foreignRelease = new TestSaga(owner.id(), UUID.randomUUID(), unit)
                .command("ReleaseReservation", 4, true);

        //act
        var response = handle(release);
        var invalid = catchThrowable(() -> handle(foreignRelease));
        var persisted = units.findById(unit).orElseThrow();
        var invalidInbox = jdbc.queryForObject("SELECT count(*) FROM processed_saga_commands WHERE message_id = ?",
                Long.class, foreignRelease.id());

        //assert
        assertThat(response).isNull();
        assertThat(invalid).isInstanceOf(IllegalArgumentException.class);
        assertThat(invalidInbox).isZero();
        assertThat(persisted.getStatus()).isEqualTo(com.vehicleinventory.vehicle.core.enums.VehicleStatus.SOLD);
        assertThat(persisted.getReservationOrderId()).isEqualTo(owner.order());
        assertThat(persisted.getVersion()).isEqualTo(2);
    }

    private org.springframework.test.web.servlet.ResultActions edit(UUID unit, String body) throws Exception {
        return api.perform(patch("/api/v1/vehicle-units/" + unit).with(admin()).contentType(APPLICATION_JSON)
                .content(body));
    }

    private UUID seedUnit(String model, int number, int price) {
        var unit = new UUID(0, number);
        jdbc.update("INSERT INTO vehicle_unit (id, model_id, license_plate, color, price) VALUES (?,?,?,?,?)",
                unit, UUID.fromString(model), "XYZ%04d".formatted(number), "Prata", price);
        return unit;
    }

    private void sell(UUID unit) {
        var owner = saga(unit);
        commands.handle(owner.command("ReserveVehicle", 1, false).body());
        commands.handle(owner.command("ConfirmSale", 2, false).body());
    }

    private JsonNode handle(TestCommand command) throws Exception {
        commands.handle(command.body());
        var body = jdbc.queryForObject("SELECT response_body FROM processed_saga_commands WHERE message_id = ?",
                String.class, command.id());
        return body == null ? null : json.readTree(body);
    }

    private TestSaga saga(UUID unit) {
        return new TestSaga(UUID.randomUUID(), UUID.randomUUID(), unit);
    }

    private record TestSaga(UUID id, UUID order, UUID unit) {
        TestCommand command(String type, long version, boolean releaseSold) {
            var messageId = UUID.randomUUID();
            var message = new ObjectMapper().createObjectNode()
                    .put("schemaVersion", 1).put("messageId", messageId.toString())
                    .put("sagaId", id.toString()).put("correlationId", order.toString())
                    .put("commandType", type).put("source", "ourcar-shop-orchestrator")
                    .put("timestamp", "2026-12-09T15:00:00Z").put("sagaVersion", version);
            var payload = message.putObject("payload").put("orderId", order.toString())
                    .put("vehicleUnitId", unit.toString());
            if ("ReleaseReservation".equals(type)) {
                payload.put("reason", "CUSTOMER_CANCELED").put("releaseSoldUnit", releaseSold);
            }
            return new TestCommand(messageId, message.toString());
        }
    }

    private <T> List<T> concurrently(Callable<T> first, Callable<T> second) throws Exception {
        var start = new CyclicBarrier(2);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var one = executor.submit(() -> {
                start.await(10, TimeUnit.SECONDS);
                return first.call();
            });
            var two = executor.submit(() -> {
                start.await(10, TimeUnit.SECONDS);
                return second.call();
            });
            return List.of(one.get(15, TimeUnit.SECONDS), two.get(15, TimeUnit.SECONDS));
        }
    }

    private record TestCommand(UUID id, String body) {}

    private RequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private String createModel() throws Exception {
        var body = api.perform(post("/api/v1/vehicle-models").with(admin()).contentType(APPLICATION_JSON)
                        .content(modelBody())).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asText();
    }

    private String createUnit(String modelId) throws Exception {
        var body = api.perform(post("/api/v1/vehicle-units").with(admin()).contentType(APPLICATION_JSON)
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
