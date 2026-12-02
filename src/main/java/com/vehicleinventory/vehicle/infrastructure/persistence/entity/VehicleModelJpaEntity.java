package com.vehicleinventory.vehicle.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "vehicle_model")
public class VehicleModelJpaEntity {
    @Id
    private UUID id;
    @Column(nullable = false, length = 100)
    private String brand;
    @Column(nullable = false, length = 100)
    private String model;
    @Column(nullable = false)
    private int year;

    protected VehicleModelJpaEntity() {}

    public VehicleModelJpaEntity(UUID id, String brand, String model, int year) {
        this.id = id;
        this.brand = brand;
        this.model = model;
        this.year = year;
    }

    public UUID getId() { return id; }
    public String getBrand() { return brand; }
    public String getModel() { return model; }
    public int getYear() { return year; }
}
