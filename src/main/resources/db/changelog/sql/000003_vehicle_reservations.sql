--liquibase formatted sql

--changeset vehicle-inventory:000003
ALTER TABLE vehicle_unit DROP CONSTRAINT ck_vehicle_unit_status;
ALTER TABLE vehicle_unit ADD COLUMN reservation_saga_id UUID, ADD COLUMN reservation_order_id UUID;
ALTER TABLE vehicle_unit ADD CONSTRAINT ck_vehicle_unit_status CHECK (
    (status = 'AVAILABLE' AND reservation_saga_id IS NULL AND reservation_order_id IS NULL)
    OR (status IN ('RESERVED', 'SOLD') AND reservation_saga_id IS NOT NULL AND reservation_order_id IS NOT NULL)
);
CREATE INDEX ix_vehicle_unit_status_price_id ON vehicle_unit (status, price, id);
