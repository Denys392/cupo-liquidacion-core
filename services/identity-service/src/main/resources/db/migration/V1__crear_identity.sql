CREATE TABLE users (
    id            UUID PRIMARY KEY,
    username      VARCHAR(80)  NOT NULL UNIQUE,
    email         VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE roles (
    id          UUID PRIMARY KEY,
    name        VARCHAR(40)  NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE user_roles (
    user_id     UUID        NOT NULL REFERENCES users (id),
    role_id     UUID        NOT NULL REFERENCES roles (id),
    assigned_by UUID        NOT NULL,
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, role_id)
);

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

INSERT INTO roles (id, name) VALUES
    (gen_random_uuid(), 'ADMIN'),
    (gen_random_uuid(), 'SUPERVISOR'),
    (gen_random_uuid(), 'OPERADOR'),
    (gen_random_uuid(), 'LECTURA');