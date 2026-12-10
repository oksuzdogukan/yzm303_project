-- V2: organizations and users (owner: auth / organization module)

CREATE TABLE organizations (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(200) NOT NULL,
    type            VARCHAR(20)  NOT NULL,   -- SUPPLIER or BUYER
    sector          VARCHAR(100),
    city            VARCHAR(100),
    founded_year    INTEGER,
    employee_count  INTEGER,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE users (
    id               BIGSERIAL PRIMARY KEY,
    email            VARCHAR(255) NOT NULL UNIQUE,
    password_hash    VARCHAR(100) NOT NULL,  -- BCrypt hash, never the plain password
    full_name        VARCHAR(150) NOT NULL,
    role             VARCHAR(20)  NOT NULL,  -- SUPPLIER, BUYER, REVIEWER, ADMIN
    organization_id  BIGINT REFERENCES organizations(id),
    enabled          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_users_organization ON users(organization_id);