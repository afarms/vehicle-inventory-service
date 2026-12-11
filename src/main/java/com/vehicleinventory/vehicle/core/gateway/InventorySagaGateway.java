package com.vehicleinventory.vehicle.core.gateway;

import com.vehicleinventory.vehicle.core.usecase.inputport.InventoryCommand;

import java.util.UUID;

public interface InventorySagaGateway {
    Progress lock(InventoryCommand command);

    void advance(InventoryCommand command, boolean released);

    record Progress(UUID orderId, UUID unitId, long version, boolean released) {}
}
