--liquibase formatted sql
--changeset matigfv:13

INSERT INTO apis (name)
SELECT 'eva-client' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM apis WHERE name = 'eva-client');
