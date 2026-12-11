--liquibase formatted sql

--changeset vehicle-inventory:000004
CREATE TABLE inventory_saga (
    saga_id UUID PRIMARY KEY,
    order_id UUID NOT NULL,
    vehicle_unit_id UUID NOT NULL,
    decision_version BIGINT NOT NULL DEFAULT 0 CHECK (decision_version >= 0),
    released BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE processed_saga_commands (
    message_id UUID PRIMARY KEY,
    response_body TEXT,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMPTZ,
    CONSTRAINT ck_inventory_publish_has_response CHECK (published_at IS NULL OR response_body IS NOT NULL)
);
CREATE INDEX ix_inventory_outbox_pending ON processed_saga_commands (processed_at, message_id)
    WHERE response_body IS NOT NULL AND published_at IS NULL;
