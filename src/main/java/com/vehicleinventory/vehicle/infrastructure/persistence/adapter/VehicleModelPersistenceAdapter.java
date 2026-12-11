package com.vehicleinventory.vehicle.infrastructure.persistence.adapter;

import com.vehicleinventory.vehicle.core.entity.VehicleModel;
import com.vehicleinventory.vehicle.core.gateway.*;
import com.vehicleinventory.vehicle.infrastructure.persistence.mapper.VehiclePersistenceMapper;
import com.vehicleinventory.vehicle.infrastructure.persistence.repository.SpringVehicleModelRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public class VehicleModelPersistenceAdapter implements VehicleModelGateway {
    private final SpringVehicleModelRepository repository;

    public VehicleModelPersistenceAdapter(SpringVehicleModelRepository repository) {
        this.repository = repository;
    }

    @Override
    public VehicleModel create(VehicleModel model) {
        return VehiclePersistenceMapper.toDomain(
                repository.saveAndFlush(VehiclePersistenceMapper.toNewEntity(model)));
    }

    @Override
    public VehicleModel findOrCreate(VehicleModel model) {
        if (repository.insertIfAbsent(model.id(), model.brand(), model.model(), model.year()) == 1) {
            return model;
        }
        // READ COMMITTED gives this SELECT a fresh snapshot after waiting on the unique key.
        return repository.findByBrandAndModelAndYear(model.brand(), model.model(), model.year())
                .map(VehiclePersistenceMapper::toDomain).orElseThrow();
    }

    @Override
    public Optional<VehicleModel> findById(UUID id) {
        return repository.findById(id).map(VehiclePersistenceMapper::toDomain);
    }

    @Override
    public PageResult<VehicleModel> findAll(PageQuery query) {
        var page = repository.findAll(PageRequest.of(query.page(), query.size(), Sort.by("id")));
        return new PageResult<>(page.getContent().stream().map(VehiclePersistenceMapper::toDomain).toList(),
                query.page(), query.size(), page.getTotalElements());
    }
}
