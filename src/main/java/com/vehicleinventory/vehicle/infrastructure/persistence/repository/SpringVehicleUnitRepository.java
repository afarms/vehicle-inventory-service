package com.vehicleinventory.vehicle.infrastructure.persistence.repository;

import com.vehicleinventory.vehicle.infrastructure.persistence.entity.VehicleUnitJpaEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.UUID;

public interface SpringVehicleUnitRepository extends JpaRepository<VehicleUnitJpaEntity, UUID>,
        JpaSpecificationExecutor<VehicleUnitJpaEntity> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select unit from VehicleUnitJpaEntity unit where unit.id = :id")
    Optional<VehicleUnitJpaEntity> findByIdForUpdate(@Param("id") UUID id);
}
