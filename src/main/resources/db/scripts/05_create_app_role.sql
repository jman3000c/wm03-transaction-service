-- =====================================================================
-- 05_create_app_role.sql   (WM03 WA0102.03, MANDLA_JIANE)
-- Login the Spring Boot application uses, with only the rights it needs (NFR-05).
-- Based on WM02 04_create_app_role.sql, adapted for wm03_txn and the reference sequence.
--
-- Before running, replace CHANGE_ME with your own password and put the same value in the
-- DB_PASSWORD environment variable (SETUP.md step 6). Never commit the real password.
-- Run as postgres on wm03_txn, after 04_wm03_additions.sql (the sequence must exist, finding W-04).
-- Safe to run again.
-- =====================================================================
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'wm03_app') THEN
        CREATE ROLE wm03_app LOGIN;
    END IF;
END $$;

ALTER ROLE wm03_app WITH LOGIN PASSWORD 'CHANGE_ME';

GRANT CONNECT ON DATABASE wm03_txn TO wm03_app;
GRANT USAGE   ON SCHEMA public     TO wm03_app;

-- Read every table (reference data, history for the velocity and location rules)
GRANT SELECT ON ALL TABLES IN SCHEMA public TO wm03_app;

-- Write only what the application creates (US-01, US-11, US-15)
GRANT INSERT ON bank_transaction, fraud_alert, fraud_alert_rule, audit_log TO wm03_app;
GRANT UPDATE (alert_status, assigned_to, resolved_at) ON fraud_alert TO wm03_app;

-- New SB references (Q-01) and the identity columns the application inserts into
GRANT USAGE ON SEQUENCE bank_transaction_ref_seq TO wm03_app;
GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO wm03_app;

-- No DELETE, no TRUNCATE, no changes to reference tables or the schema.
-- audit_log is insert-only for the application, so the trail cannot be edited.
