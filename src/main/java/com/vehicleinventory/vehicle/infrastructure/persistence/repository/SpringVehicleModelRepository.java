package com.vehicleinventory.vehicle.infrastructure.persistence.repository;

import com.vehicleinventory.vehicle.infrastructure.persistence.entity.VehicleModelJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface SpringVehicleModelRepository extends JpaRepository<VehicleModelJpaEntity, UUID> {}
