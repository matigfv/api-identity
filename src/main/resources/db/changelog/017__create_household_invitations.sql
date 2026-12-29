--liquibase formatted sql
--changeset matigfv:17

CREATE TABLE household_invitations (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    household_id BIGINT       NOT NULL,
    email        VARCHAR(255) NOT NULL,
    level        INT          NOT NULL,
    invited_by   BIGINT       NOT NULL,
    expires_at   DATETIME     NOT NULL,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_household_invitations_household FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_household_invitations_inviter FOREIGN KEY (invited_by) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_household_invitations_email UNIQUE (household_id, email)
);
