--liquibase formatted sql
--changeset matigfv:16

ALTER TABLE audit_log
    ADD COLUMN previous_name VARCHAR(255),
    ADD COLUMN new_name VARCHAR(255);
