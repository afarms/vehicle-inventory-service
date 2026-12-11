package com.vehicleinventory.vehicle.infrastructure.persistence.adapter;

import com.vehicleinventory.vehicle.core.entity.CatalogUnit;
import com.vehicleinventory.vehicle.core.entity.VehicleUnit;
import com.vehicleinventory.vehicle.core.enums.VehicleStatus;
import com.vehicleinventory.vehicle.core.gateway.*;
import com.vehicleinventory.vehicle.core.valueobject.LicensePlate;
import com.vehicleinventory.vehicle.infrastructure.persistence.entity.VehicleModelJpaEntity;
import com.vehicleinventory.vehicle.infrastructure.persistence.entity.VehicleUnitJpaEntity;
import com.vehicleinventory.vehicle.infrastructure.persistence.mapper.VehiclePersistenceMapper;
import com.vehicleinventory.vehicle.infrastructure.persistence.repository.SpringVehicleModelRepository;
import com.vehicleinventory.vehicle.infrastructure.persistence.repository.SpringVehicleUnitRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class VehicleUnitPersistenceAdapter implements VehicleUnitGateway {
    private final SpringVehicleUnitRepository repository;
    private final SpringVehicleModelRepository models;

    public VehicleUnitPersistenceAdapter(SpringVehicleUnitRepository repository, SpringVehicleModelRepository models) {
        this.repository = repository;
        this.models = models;
    }

    @Override
    public VehicleUnit create(VehicleUnit unit) {
        return VehiclePersistenceMapper.toDomain(
                repository.saveAndFlush(VehiclePersistenceMapper.toNewEntity(unit)));
    }

    @Override
    public Optional<VehicleUnit> findById(UUID id) {
        return repository.findById(id).map(VehiclePersistenceMapper::toDomain);
    }

    @Override
    public Optional<VehicleUnit> findByIdForUpdate(UUID id) {
        return repository.findByIdForUpdate(id).map(VehiclePersistenceMapper::toDomain);
    }

    @Override
    public VehicleUnit update(VehicleUnit unit) {
        var entity = repository.findById(unit.id()).orElseThrow();
        entity.apply(unit);
        return VehiclePersistenceMapper.toDomain(repository.saveAndFlush(entity));
    }

    @Override
    public PageResult<CatalogUnit> findAll(PageQuery query, UUID modelId, LicensePlate plate, VehicleStatus status) {
        Specification<VehicleUnitJpaEntity> filter = (root, criteria, builder) -> {
            var predicates = new ArrayList<Predicate>();
            if (status != null) predicates.add(builder.equal(root.get("status"), status));
            if (modelId != null) predicates.add(builder.equal(root.get("modelId"), modelId));
            if (plate != null) predicates.add(builder.equal(root.get("licensePlate"), plate.value()));
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        var sort = status == null ? Sort.by("id") : Sort.by("price", "id");
        var page = repository.findAll(filter, PageRequest.of(query.page(), query.size(), sort));
        var modelIds = page.getContent().stream().map(VehicleUnitJpaEntity::getModelId).distinct().toList();
        var modelsById = models.findAllById(modelIds).stream().collect(
                Collectors.toMap(VehicleModelJpaEntity::getId, Function.identity()));
        var items = page.getContent().stream().map(unit -> new CatalogUnit(VehiclePersistenceMapper.toDomain(unit),
                VehiclePersistenceMapper.toDomain(modelsById.get(unit.getModelId())))).toList();
        return new PageResult<>(items,
                query.page(), query.size(), page.getTotalElements());
    }
}
