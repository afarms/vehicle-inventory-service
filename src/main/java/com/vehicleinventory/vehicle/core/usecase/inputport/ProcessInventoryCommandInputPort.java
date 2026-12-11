package com.vehicleinventory.vehicle.core.usecase.inputport;

import java.util.Optional;

public interface ProcessInventoryCommandInputPort {
    Optional<InventoryEvent> execute(InventoryCommand command);
}
