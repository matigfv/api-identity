--liquibase formatted sql
--changeset matigfv:12

CREATE TABLE default_workspaces (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id      BIGINT NOT NULL,
    api_id       BIGINT NOT NULL,
    workspace_id BIGINT NOT NULL,
    updated_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_default_workspaces_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_default_workspaces_api FOREIGN KEY (api_id) REFERENCES apis (id) ON DELETE CASCADE,
    CONSTRAINT fk_default_workspaces_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id) ON DELETE CASCADE,
    CONSTRAINT uq_default_workspaces_user_api UNIQUE (user_id, api_id)
);
