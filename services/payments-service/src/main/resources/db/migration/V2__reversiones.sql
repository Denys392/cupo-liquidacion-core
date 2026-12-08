ALTER TABLE payment_reversals ADD COLUMN requested_at TIMESTAMPTZ NOT NULL DEFAULT now();

CREATE UNIQUE INDEX uq_reversal_active ON payment_reversals (payment_id) WHERE status <> 'RECHAZADA';
