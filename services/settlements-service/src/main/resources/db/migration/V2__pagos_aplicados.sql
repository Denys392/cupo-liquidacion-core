CREATE TABLE settlement_payments (
                                     payment_id    UUID PRIMARY KEY,
                                     settlement_id UUID          NOT NULL REFERENCES settlements (id),
                                     amount        NUMERIC(19,2) NOT NULL CHECK (amount > 0),
                                     applied_at    TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX ix_settlement_payments_settlement ON settlement_payments (settlement_id);
