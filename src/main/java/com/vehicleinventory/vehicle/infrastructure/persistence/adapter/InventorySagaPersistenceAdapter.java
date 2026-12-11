package com.vehicleinventory.vehicle.infrastructure.persistence.adapter;

import com.vehicleinventory.vehicle.core.gateway.InventorySagaGateway;
import com.vehicleinventory.vehicle.core.usecase.inputport.InventoryCommand;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public class InventorySagaPersistenceAdapter implements InventorySagaGateway {
    private final JdbcTemplate jdbc;

    public InventorySagaPersistenceAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Progress lock(InventoryCommand command) {
        jdbc.update("""
                INSERT INTO inventory_saga (saga_id, order_id, vehicle_unit_id) VALUES (?, ?, ?)
                ON CONFLICT (saga_id) DO NOTHING
                """, command.owner().sagaId(), command.owner().orderId(), command.unitId());
        return jdbc.queryForObject("""
                SELECT order_id, vehicle_unit_id, decision_version, released
                FROM inventory_saga WHERE saga_id = ? FOR UPDATE
                """, (row, number) -> new Progress(row.getObject("order_id", UUID.class),
                row.getObject("vehicle_unit_id", UUID.class), row.getLong("decision_version"),
                row.getBoolean("released")), command.owner().sagaId());
    }

    @Override
    public void advance(InventoryCommand command, boolean released) {
        jdbc.update("UPDATE inventory_saga SET decision_version = ?, released = ? WHERE saga_id = ?",
                command.version(), released, command.owner().sagaId());
    }
}
