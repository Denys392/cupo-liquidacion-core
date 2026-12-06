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
