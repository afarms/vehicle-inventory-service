package com.vehicleinventory.vehicle.infrastructure.persistence.repository;

import com.vehicleinventory.vehicle.infrastructure.persistence.entity.VehicleUnitJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.UUID;

public interface SpringVehicleUnitRepository extends JpaRepository<VehicleUnitJpaEntity, UUID>,
        JpaSpecificationExecutor<VehicleUnitJpaEntity> {}
