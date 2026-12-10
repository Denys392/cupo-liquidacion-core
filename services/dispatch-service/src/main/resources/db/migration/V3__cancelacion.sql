ALTER TABLE dispatches
    ADD COLUMN cancel_requested_at      TIMESTAMPTZ,
    ADD COLUMN cancel_requested_by      UUID,
    ADD COLUMN cancel_reason            VARCHAR(500),
    ADD COLUMN cancelled_at             TIMESTAMPTZ,
    ADD COLUMN cancellation_movement_id UUID;
