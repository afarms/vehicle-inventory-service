package com.vehicleinventory.vehicle.infrastructure.web.dto;

import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;

public record CreateModelRequest(
        @NotBlank @Size(max = 100) @Schema(example = "Toyota") String brand,
        @NotBlank @Size(max = 100) @Schema(example = "Corolla") String model,
        @NotNull @Min(1) @Max(9999) @Schema(example = "2025") Integer year) {}
