package com.vehicleinventory.vehicle.infrastructure.web;

import com.vehicleinventory.vehicle.infrastructure.web.dto.CreateUnitRequest;
import com.vehicleinventory.vehicle.infrastructure.web.dto.PageResponse;
import com.vehicleinventory.vehicle.infrastructure.web.dto.UnitResponse;
import com.vehicleinventory.vehicle.interfaceadapter.controller.VehicleController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/vehicle-units")
@Tag(name = "Unidades")
public class VehicleUnitRestController {
    private final VehicleController controller;

    public VehicleUnitRestController(VehicleController controller) {
        this.controller = controller;
    }

    @PostMapping
    @Operation(summary = "Cadastrar unidade", description = "Modelo existente, placa única e preço positivo. Status inicial AVAILABLE.")
    public ResponseEntity<UnitResponse> create(@Valid @RequestBody CreateUnitRequest request) {
        var result = UnitResponse.from(controller.register(new VehicleController.CreateUnit(
                request.modelId(), request.licensePlate(), request.color(), request.price())));
        return ResponseEntity.created(URI.create("/api/v1/vehicle-units/" + result.id())).body(result);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar unidade por identificador")
    public UnitResponse get(@PathVariable UUID id) {
        return UnitResponse.from(controller.unit(id));
    }

    @GetMapping
    @Operation(summary = "Listar unidades", description = "Filtros opcionais por modelo e placa normalizada. Página 0; tamanho de 1 a 100.")
    public PageResponse<UnitResponse> list(@RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size,
                                           @RequestParam(required = false) UUID modelId,
                                           @RequestParam(required = false) String licensePlate) {
        return PageResponse.from(controller.units(page, size, modelId, licensePlate), UnitResponse::from);
    }
}
