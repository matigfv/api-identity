--liquibase formatted sql
--changeset matigfv:18

CREATE TABLE oidc_config (
    id          BIGINT PRIMARY KEY,
    issuer_url  VARCHAR(512) NOT NULL,
    jwks_url    VARCHAR(512),
    roles_claim VARCHAR(255),
    scope       VARCHAR(255)
);

CREATE TABLE oidc_clients (
    config_id BIGINT       NOT NULL,
    app       VARCHAR(64)  NOT NULL,
    client_id VARCHAR(255) NOT NULL,
    PRIMARY KEY (config_id, app),
    CONSTRAINT fk_oidc_clients_config FOREIGN KEY (config_id) REFERENCES oidc_config (id) ON DELETE CASCADE
);
