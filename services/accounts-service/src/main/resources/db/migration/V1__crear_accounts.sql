CREATE TABLE customer_accounts (
                                   id               UUID PRIMARY KEY,
                                   customer_name    VARCHAR(150)  NOT NULL,
                                   document_number  VARCHAR(20)   NOT NULL UNIQUE,
                                   credit_limit     DECIMAL(19,2) NOT NULL CHECK (credit_limit >= 0),
                                   outstanding_debt DECIMAL(19,2) NOT NULL DEFAULT 0 CHECK (outstanding_debt >= 0),
                                   status           VARCHAR(30)   NOT NULL,
                                   version          BIGINT        NOT NULL DEFAULT 0
);

CREATE TABLE ledger_entries (
                                id                   UUID PRIMARY KEY,
                                account_id           UUID          NOT NULL REFERENCES customer_accounts (id),
                                movement_type        VARCHAR(40)   NOT NULL,
                                direction            VARCHAR(10)   NOT NULL,
                                amount               DECIMAL(19,2) NOT NULL CHECK (amount > 0),
                                source_service       VARCHAR(80)   NOT NULL,
                                source_entity_type   VARCHAR(60)   NOT NULL,
                                source_entity_id     UUID          NOT NULL,
                                idempotency_key      VARCHAR(150)  NOT NULL UNIQUE,
                                original_movement_id UUID          REFERENCES ledger_entries (id),
                                occurred_at          TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_ledger_account_date ON ledger_entries (account_id, occurred_at);
CREATE INDEX idx_ledger_source
    ON ledger_entries (source_service, source_entity_type, source_entity_id);
