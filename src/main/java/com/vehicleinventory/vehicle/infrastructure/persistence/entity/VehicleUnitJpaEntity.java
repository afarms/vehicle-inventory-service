package com.vehicleinventory.vehicle.infrastructure.persistence.entity;

import com.vehicleinventory.vehicle.core.enums.VehicleStatus;
import com.vehicleinventory.vehicle.core.entity.VehicleUnit;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "vehicle_unit")
public class VehicleUnitJpaEntity {
    @Id
    private UUID id;
    @Column(name = "model_id", nullable = false)
    private UUID modelId;
    @Column(name = "reservation_saga_id")
    private UUID reservationSagaId;
    @Column(name = "reservation_order_id")
    private UUID reservationOrderId;
    @Column(name = "license_plate", nullable = false, length = 7)
    private String licensePlate;
    @Column(nullable = false, length = 50)
    private String color;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal price;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VehicleStatus status;
    @Version
    @Column(nullable = false)
    private Long version;

    protected VehicleUnitJpaEntity() {}

    public VehicleUnitJpaEntity(UUID id, UUID modelId, String licensePlate, String color,
                                BigDecimal price, VehicleStatus status, Long version) {
        this.id = id;
        this.modelId = modelId;
        this.licensePlate = licensePlate;
        this.color = color;
        this.price = price;
        this.status = status;
        this.version = version;
    }

    public void apply(VehicleUnit unit) {
        modelId = unit.modelId();
        color = unit.color();
        price = unit.price().value();
        status = unit.status();
        var reservation = unit.reservation();
        reservationSagaId = reservation == null ? null : reservation.sagaId();
        reservationOrderId = reservation == null ? null : reservation.orderId();
    }

    public UUID getReservationSagaId() { return reservationSagaId; }
    public UUID getReservationOrderId() { return reservationOrderId; }
    public UUID getId() { return id; }
    public UUID getModelId() { return modelId; }
    public String getLicensePlate() { return licensePlate; }
    public String getColor() { return color; }
    public BigDecimal getPrice() { return price; }
    public VehicleStatus getStatus() { return status; }
    public Long getVersion() { return version; }
}
