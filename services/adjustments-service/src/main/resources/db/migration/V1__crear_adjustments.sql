CREATE TABLE adjustment_requests (
                                     id                    UUID PRIMARY KEY,
                                     dispatch_id           UUID         NOT NULL,
                                     account_id            UUID         NOT NULL,
                                     adjustment_type       VARCHAR(30)  NOT NULL CHECK (adjustment_type IN ('MERMA','DEVOLUCION')),
                                     reason                VARCHAR(500) NOT NULL,
                                     status                VARCHAR(30)  NOT NULL,
                                     requested_by          UUID         NOT NULL,
                                     requested_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
                                     processed_at          TIMESTAMPTZ,
                                     financial_movement_id UUID,
                                     approve_requested_at  TIMESTAMPTZ
);

CREATE TABLE adjustment_items (
                                  id                    UUID PRIMARY KEY,
                                  adjustment_request_id UUID          NOT NULL REFERENCES adjustment_requests (id),
                                  dispatch_item_id      UUID          NOT NULL,
                                  product_id            UUID          NOT NULL,
                                  quantity              DECIMAL(19,4) NOT NULL CHECK (quantity > 0),
                                  unit_amount           DECIMAL(19,2) NOT NULL CHECK (unit_amount > 0),
                                  total_amount          DECIMAL(19,2) NOT NULL
);

CREATE TABLE adjustment_decisions (
                                      id                    UUID PRIMARY KEY,
                                      adjustment_request_id UUID         NOT NULL REFERENCES adjustment_requests (id),
                                      decision              VARCHAR(30)  NOT NULL,
                                      decided_by            UUID         NOT NULL,
                                      reason                VARCHAR(500) NOT NULL,
                                      decided_at            TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_adjustments_dispatch_status ON adjustment_requests (dispatch_id, status);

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
