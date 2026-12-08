CREATE TABLE payments (
                          id              UUID PRIMARY KEY,
                          settlement_id   UUID          NOT NULL,
                          account_id      UUID          NOT NULL,
                          amount          NUMERIC(19,2) NOT NULL CHECK (amount > 0),
                          payment_date    DATE          NOT NULL,
                          payment_method  VARCHAR(20)   NOT NULL,
                          reference       VARCHAR(100),
                          registered_by   UUID          NOT NULL,
                          status          VARCHAR(20)   NOT NULL,
                          ledger_entry_id UUID,
                          idempotency_key VARCHAR(100)  NOT NULL UNIQUE,
                          registered_at   TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX ix_payments_settlement ON payments (settlement_id, payment_date);

CREATE TABLE payment_reversals (
                                   id              UUID PRIMARY KEY,
                                   payment_id      UUID         NOT NULL REFERENCES payments (id),
                                   reason          VARCHAR(500) NOT NULL,
                                   requested_by    UUID         NOT NULL,
                                   status          VARCHAR(20)  NOT NULL,
                                   ledger_entry_id UUID,
                                   reversed_at     TIMESTAMPTZ
);

CREATE TABLE audit_records (
                               audit_id       UUID PRIMARY KEY,
                               correlation_id VARCHAR(64),
                               actor_id       UUID,
                               actor_type     VARCHAR(20)  NOT NULL,
                               username       VARCHAR(100),
                               role_snapshot  VARCHAR(100),
                               service_name   VARCHAR(60)  NOT NULL,
                               action         VARCHAR(60)  NOT NULL,
                               entity_type    VARCHAR(60)  NOT NULL,
                               entity_id      UUID,
                               before_state   TEXT,
                               after_state    TEXT,
                               reason         VARCHAR(500),
                               result         VARCHAR(20)  NOT NULL,
                               occurred_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
                               source         VARCHAR(30)  NOT NULL
);
