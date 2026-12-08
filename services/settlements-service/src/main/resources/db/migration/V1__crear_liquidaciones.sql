CREATE TABLE settlements (
                             id                 UUID PRIMARY KEY,
                             account_id         UUID           NOT NULL,
                             period_start       DATE           NOT NULL,
                             period_end         DATE           NOT NULL,
                             generation_type    VARCHAR(20)    NOT NULL,
                             operational_status VARCHAR(20)    NOT NULL,
                             payment_status     VARCHAR(20)    NOT NULL,
                             gross_amount       NUMERIC(19,2)  NOT NULL,
                             adjustments_amount NUMERIC(19,2)  NOT NULL,
                             net_amount         NUMERIC(19,2)  NOT NULL,
                             paid_amount        NUMERIC(19,2)  NOT NULL DEFAULT 0,
                             outstanding_amount NUMERIC(19,2)  NOT NULL,
                             generated_by       UUID,
                             generated_at       TIMESTAMPTZ    NOT NULL DEFAULT now(),
                             closed_by          UUID,
                             closed_at          TIMESTAMPTZ,
                             cancel_reason      VARCHAR(500),
                             CONSTRAINT ck_period CHECK (period_end = period_start + 6),
                             CONSTRAINT ck_paid   CHECK (paid_amount >= 0)
);

CREATE UNIQUE INDEX uq_settlement_effective
    ON settlements (account_id, period_start, period_end)
    WHERE operational_status <> 'ANULADA';

CREATE TABLE settlement_items (
                                  id              UUID PRIMARY KEY,
                                  settlement_id   UUID          NOT NULL REFERENCES settlements (id),
                                  ledger_entry_id UUID          NOT NULL,
                                  source_type     VARCHAR(20)   NOT NULL,
                                  source_id       UUID,
                                  amount          NUMERIC(19,2) NOT NULL CHECK (amount > 0)
);
CREATE INDEX ix_settlement_items_entry ON settlement_items (ledger_entry_id);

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
