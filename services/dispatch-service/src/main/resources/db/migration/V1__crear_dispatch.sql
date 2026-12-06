CREATE TABLE dispatches (
                            id                   UUID PRIMARY KEY,
                            code                 VARCHAR(60)   NOT NULL UNIQUE,
                            account_id           UUID          NOT NULL,
                            responsible_user_id  UUID          NOT NULL,
                            dispatch_date        DATE          NOT NULL,
                            status               VARCHAR(30)   NOT NULL,
                            total_amount         DECIMAL(19,2) NOT NULL CHECK (total_amount > 0),
                            financial_movement_id UUID,
                            confirmed_at         TIMESTAMPTZ
);

CREATE TABLE dispatch_items (
                                id                    UUID PRIMARY KEY,
                                dispatch_id           UUID          NOT NULL REFERENCES dispatches (id),
                                product_id            UUID          NOT NULL,
                                product_code_snapshot VARCHAR(60)   NOT NULL,
                                product_name_snapshot VARCHAR(150)  NOT NULL,
                                quantity              DECIMAL(19,4) NOT NULL CHECK (quantity > 0),
                                unit_price            DECIMAL(19,2) NOT NULL CHECK (unit_price > 0),
                                subtotal              DECIMAL(19,2) NOT NULL
);

CREATE INDEX idx_dispatches_account_date ON dispatches (account_id, dispatch_date);

CREATE TABLE audit_records (
                               audit_id       UUID PRIMARY KEY,
                               correlation_id VARCHAR(100) NOT NULL,
                               actor_id       UUID,
                               actor_type     VARCHAR(10)  NOT NULL CHECK (actor_type IN ('USER', 'SYSTEM')),
                               username       VARCHAR(80),
                               role_snapshot  VARCHAR(200),
                               service_name   VARCHAR(80)  NOT NULL,
                               action         VARCHAR(80)  NOT NULL,
                               entity_type    VARCHAR(60),
                               entity_id      UUID,
                               before_state   TEXT,
                               after_state    TEXT,
                               reason         VARCHAR(500),
                               result         VARCHAR(10)  NOT NULL CHECK (result IN ('SUCCESS', 'REJECTED', 'FAILED')),
                               occurred_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
                               source         VARCHAR(100)
);
