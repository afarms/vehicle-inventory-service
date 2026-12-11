package com.vehicleinventory.vehicle.infrastructure.persistence.repository;

import com.vehicleinventory.vehicle.infrastructure.persistence.entity.VehicleModelJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

public interface SpringVehicleModelRepository extends JpaRepository<VehicleModelJpaEntity, UUID> {
    Optional<VehicleModelJpaEntity> findByBrandAndModelAndYear(String brand, String model, int year);

    @Modifying
    @Query(value = """
            INSERT INTO vehicle_model (id, brand, model, year) VALUES (:id, :brand, :model, :year)
            ON CONFLICT (brand, model, year) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("id") UUID id, @Param("brand") String brand,
                       @Param("model") String model, @Param("year") int year);
}
