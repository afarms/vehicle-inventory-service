--liquibase formatted sql

--changeset vehicle-inventory:000002
CREATE TABLE vehicle_unit (
    id UUID PRIMARY KEY,
    model_id UUID NOT NULL,
    license_plate VARCHAR(7) NOT NULL,
    color VARCHAR(50) NOT NULL CHECK (length(trim(color)) > 0),
    price NUMERIC(19, 2) NOT NULL CHECK (price > 0),
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    version BIGINT NOT NULL DEFAULT 0 CHECK (version >= 0),
    CONSTRAINT fk_vehicle_unit_model FOREIGN KEY (model_id) REFERENCES vehicle_model (id),
    CONSTRAINT uk_vehicle_unit_license_plate UNIQUE (license_plate),
    CONSTRAINT ck_vehicle_unit_license_plate CHECK (
        license_plate ~ '^[A-Z]{3}([0-9]{4}|[0-9][A-Z][0-9]{2})$'
    ),
    CONSTRAINT ck_vehicle_unit_status CHECK (status = 'AVAILABLE')
);
CREATE INDEX ix_vehicle_unit_model_id ON vehicle_unit (model_id);
--rollback DROP TABLE vehicle_unit;
