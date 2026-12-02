package com.vehicleinventory.vehicle.infrastructure.web;

import com.vehicleinventory.vehicle.infrastructure.web.dto.CreateModelRequest;
import com.vehicleinventory.vehicle.infrastructure.web.dto.ModelResponse;
import com.vehicleinventory.vehicle.infrastructure.web.dto.PageResponse;
import com.vehicleinventory.vehicle.interfaceadapter.controller.VehicleController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/vehicle-models")
@Tag(name = "Modelos")
public class VehicleModelRestController {
    private final VehicleController controller;

    public VehicleModelRestController(VehicleController controller) {
        this.controller = controller;
    }

    @PostMapping
    @Operation(summary = "Cadastrar um modelo", description = "Marca, modelo e ano devem formar uma combinação única.")
    public ResponseEntity<ModelResponse> create(@Valid @RequestBody CreateModelRequest request) {
        var model = new VehicleController.CreateModel(
                request.brand(), request.model(), request.year());

        var result = ModelResponse.from(controller.register(model));
        return ResponseEntity.created(URI.create("/api/v1/vehicle-models/" + result.id())).body(result);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar modelo por identificador")
    public ModelResponse get(@PathVariable UUID id) {
        return ModelResponse.from(controller.model(id));
    }

    @GetMapping
    @Operation(summary = "Listar modelos", description = "Página inicial 0; tamanho entre 1 e 100; ordenação por UUID.")
    public PageResponse<ModelResponse> list(@RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return PageResponse.from(controller.models(page, size), ModelResponse::from);
    }
}
