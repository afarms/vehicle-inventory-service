package com.vehicleinventory.vehicle.infrastructure.persistence.adapter;

import com.vehicleinventory.vehicle.core.entity.VehicleUnit;
import com.vehicleinventory.vehicle.core.gateway.*;
import com.vehicleinventory.vehicle.core.valueobject.LicensePlate;
import com.vehicleinventory.vehicle.infrastructure.persistence.entity.VehicleUnitJpaEntity;
import com.vehicleinventory.vehicle.infrastructure.persistence.mapper.VehiclePersistenceMapper;
import com.vehicleinventory.vehicle.infrastructure.persistence.repository.SpringVehicleUnitRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;

@Repository
public class VehicleUnitPersistenceAdapter implements VehicleUnitGateway {
    private final SpringVehicleUnitRepository repository;

    public VehicleUnitPersistenceAdapter(SpringVehicleUnitRepository repository) {
        this.repository = repository;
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
    public PageResult<VehicleUnit> findAll(PageQuery query, UUID modelId, LicensePlate plate) {
        Specification<VehicleUnitJpaEntity> filter = (root, criteria, builder) -> {
            var predicates = new ArrayList<Predicate>();
            if (modelId != null) predicates.add(builder.equal(root.get("modelId"), modelId));
            if (plate != null) predicates.add(builder.equal(root.get("licensePlate"), plate.value()));
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        var page = repository.findAll(filter, PageRequest.of(query.page(), query.size(), Sort.by("id")));
        return new PageResult<>(page.getContent().stream().map(VehiclePersistenceMapper::toDomain).toList(),
                query.page(), query.size(), page.getTotalElements());
    }
}
