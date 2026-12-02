package com.vehicleinventory.vehicle.infrastructure.web.dto;

import com.vehicleinventory.vehicle.interfaceadapter.dto.ModelData;
import java.util.UUID;

public record ModelResponse(UUID id, String brand, String model, int year) {
    public static ModelResponse from(ModelData data) {
        return new ModelResponse(data.id(), data.brand(), data.model(), data.year());
    }
}
