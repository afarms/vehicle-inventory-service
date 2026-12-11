package com.vehicleinventory.vehicle.core.usecase;

import com.vehicleinventory.vehicle.core.entity.VehicleUnit;
import com.vehicleinventory.vehicle.core.enums.VehicleStatus;
import com.vehicleinventory.vehicle.core.gateway.InventorySagaGateway;
import com.vehicleinventory.vehicle.core.gateway.VehicleUnitGateway;
import com.vehicleinventory.vehicle.core.usecase.inputport.InventoryCommand;
import com.vehicleinventory.vehicle.core.usecase.inputport.InventoryEvent;
import com.vehicleinventory.vehicle.core.usecase.inputport.InventoryEvent.Applied;
import com.vehicleinventory.vehicle.core.usecase.inputport.InventoryEvent.Unavailable;
import com.vehicleinventory.vehicle.core.usecase.inputport.ProcessInventoryCommandInputPort;

import java.util.Optional;

public final class ProcessInventoryCommand implements ProcessInventoryCommandInputPort {
    private final VehicleUnitGateway units;
    private final InventorySagaGateway sagas;

    public ProcessInventoryCommand(VehicleUnitGateway units, InventorySagaGateway sagas) {
        this.units = units;
        this.sagas = sagas;
    }

    @Override
    public Optional<InventoryEvent> execute(InventoryCommand command) {
        var progress = sagas.lock(command);
        if (!progress.orderId().equals(command.owner().orderId()) || !progress.unitId().equals(command.unitId())) {
            throw new IllegalArgumentException("SAGA references do not match.");
        }
        if (command.version() < progress.version()) {
            return Optional.empty();
        }
        if (progress.released()) {
            if (command.action() == InventoryCommand.Action.ReleaseReservation) {
                return applied(command, true, Applied.Result.ALREADY_APPLIED);
            }
            return Optional.empty();
        }

        var unit = units.findByIdForUpdate(command.unitId()).orElse(null);
        return switch (command.action()) {
            case ReserveVehicle -> Optional.of(reserve(command, unit));
            case ConfirmSale -> confirm(command, unit);
            case ReleaseReservation -> release(command, unit);
        };
    }

    private InventoryEvent reserve(InventoryCommand command, VehicleUnit unit) {
        sagas.advance(command, false);
        if (unit == null) {
            return new Unavailable(Unavailable.Reason.NOT_FOUND);
        }
        return switch (unit.status()) {
            case AVAILABLE -> new InventoryEvent.Reserved(units.update(unit.reserve(command.owner())).price());
            case RESERVED -> command.owner().equals(unit.reservation())
                    ? new InventoryEvent.Reserved(unit.price()) : new Unavailable(Unavailable.Reason.ALREADY_RESERVED);
            case SOLD -> new Unavailable(Unavailable.Reason.ALREADY_SOLD);
        };
    }

    private Optional<InventoryEvent> confirm(InventoryCommand command, VehicleUnit unit) {
        if (unit == null || !command.owner().equals(unit.reservation())) {
            return Optional.empty();
        }
        if (unit.status() == VehicleStatus.SOLD) {
            return applied(command, false, Applied.Result.ALREADY_APPLIED);
        }
        units.update(unit.confirmSale(command.owner()));
        return applied(command, false, Applied.Result.APPLIED);
    }

    private Optional<InventoryEvent> release(InventoryCommand command, VehicleUnit unit) {
        if (unit == null || !command.owner().equals(unit.reservation())) {
            return applied(command, true, Applied.Result.ALREADY_APPLIED);
        }
        if (unit.status() == VehicleStatus.SOLD && !command.releaseSoldUnit()) {
            return Optional.empty();
        }
        units.update(unit.release(command.owner(), command.releaseSoldUnit()));
        return applied(command, true, Applied.Result.APPLIED);
    }

    private Optional<InventoryEvent> applied(InventoryCommand command, boolean released, Applied.Result result) {
        sagas.advance(command, released);
        return Optional.of(new Applied(result));
    }
}
