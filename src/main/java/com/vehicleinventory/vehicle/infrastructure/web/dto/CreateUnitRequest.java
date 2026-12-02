package com.vehicleinventory.vehicle.infrastructure.web.dto;

import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.UUID;

public record CreateUnitRequest(
        @NotNull UUID modelId,
        @NotBlank @Schema(example = "ABC1D23") String licensePlate,
        @NotBlank @Size(max = 50) @Schema(example = "Prata") String color,
        @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 17, fraction = 2)
        @Schema(example = "125000.00") BigDecimal price) {}
