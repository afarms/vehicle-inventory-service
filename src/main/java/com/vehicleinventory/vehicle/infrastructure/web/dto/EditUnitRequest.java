package com.vehicleinventory.vehicle.infrastructure.web.dto;

import java.math.BigDecimal;

public record EditUnitRequest(String color, BigDecimal price, String brand, String model, Integer year) {}
