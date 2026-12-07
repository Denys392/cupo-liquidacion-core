ALTER TABLE adjustment_requests
    ADD COLUMN approve_requested_by UUID,
    ADD COLUMN approve_reason       VARCHAR(500);
