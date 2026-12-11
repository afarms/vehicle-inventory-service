package com.vehicleinventory.vehicle.interfaceadapter.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record UnitData(UUID id, UUID modelId, String licensePlate, String formattedLicensePlate,
                       String color, BigDecimal price, String status, long version,
                       String brand, String model, Integer year) {}
