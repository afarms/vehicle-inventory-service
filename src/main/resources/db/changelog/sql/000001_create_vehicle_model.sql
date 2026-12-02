--liquibase formatted sql

--changeset vehicle-inventory:000001
CREATE TABLE vehicle_model (
    id UUID PRIMARY KEY,
    brand VARCHAR(100) NOT NULL CHECK (length(trim(brand)) > 0),
    model VARCHAR(100) NOT NULL CHECK (length(trim(model)) > 0),
    year INTEGER NOT NULL CHECK (year BETWEEN 1 AND 9999),
    CONSTRAINT uk_vehicle_model_brand_model_year UNIQUE (brand, model, year)
);
--rollback DROP TABLE vehicle_model;
