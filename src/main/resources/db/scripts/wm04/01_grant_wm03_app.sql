-- =====================================================================
-- 01_grant_wm03_app.sql   (WM04 WA0102.03, MANDLA_JIANE)
-- Gives the existing login wm03_app the same least privilege grants on wm04_test as WM03 script 05 (NFR-05).
-- The role and its password already exist from WM03, so the password is not changed here.
-- Run in DBeaver on the wm04_test connection, PostgreSQL 16 on port 5434, as postgres.
-- =====================================================================

GRANT CONNECT ON DATABASE wm04_test TO wm03_app;
GRANT USAGE   ON SCHEMA public      TO wm03_app;

GRANT SELECT ON ALL TABLES IN SCHEMA public TO wm03_app;
GRANT INSERT ON bank_transaction, fraud_alert, fraud_alert_rule, audit_log TO wm03_app;
GRANT UPDATE (alert_status, assigned_to, resolved_at) ON fraud_alert TO wm03_app;
GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO wm03_app;

SELECT has_database_privilege('wm03_app', 'wm04_test', 'CONNECT') AS can_connect,
       has_table_privilege('wm03_app', 'bank_transaction', 'INSERT') AS can_insert,
       has_table_privilege('wm03_app', 'bank_transaction', 'DELETE') AS can_delete;
