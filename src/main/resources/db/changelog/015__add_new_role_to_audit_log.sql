--liquibase formatted sql
--changeset matigfv:15

ALTER TABLE audit_log
    ADD COLUMN new_role VARCHAR(50);
