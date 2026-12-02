package com.vehicleinventory.vehicle.infrastructure.web.dto;

import com.vehicleinventory.vehicle.interfaceadapter.dto.UnitData;
import java.math.BigDecimal;
import java.util.UUID;

public record UnitResponse(UUID id, UUID modelId, String licensePlate, String formattedLicensePlate,
                           String color, BigDecimal price, String status, long version) {
    public static UnitResponse from(UnitData data) {
        return new UnitResponse(data.id(), data.modelId(), data.licensePlate(), data.formattedLicensePlate(),
                data.color(), data.price(), data.status(), data.version());
    }
}
