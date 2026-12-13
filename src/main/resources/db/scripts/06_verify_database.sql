-- =====================================================================
-- 06_verify_database.sql   (WM03 WA0102.03, MANDLA_JIANE)
-- One-query health check of wm03_txn, based on WM02 05_verify_database.sql plus WM03 checks 21 to 24.
-- Run in DBeaver on the wm03_txn connection (Ctrl+Enter). Read only. Every row should show PASS.
-- =====================================================================
WITH checks (seq, area, item, rule, expected, actual) AS (
    VALUES
    (1,  'Structure', 'Tables',             '=',  13, (SELECT count(*) FROM information_schema.tables  WHERE table_schema = 'public' AND table_type = 'BASE TABLE')),
    (2,  'Structure', 'Columns',            '=',  61, (SELECT count(*) FROM information_schema.columns WHERE table_schema = 'public')),
    (3,  'Keys',      'Primary keys',       '=',  13, (SELECT count(*) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND contype = 'p')),
    (4,  'Keys',      'Unique constraints', '=',  11, (SELECT count(*) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND contype = 'u')),
    (5,  'Keys',      'Check constraints',  '=',  10, (SELECT count(*) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND contype = 'c')),
    (6,  'Keys',      'Foreign keys',       '=',  12, (SELECT count(*) FROM pg_constraint WHERE connamespace = 'public'::regnamespace AND contype = 'f')),
    (7,  'Keys',      'Foreign key indexes','=',  10, (SELECT count(*) FROM pg_indexes WHERE schemaname = 'public' AND indexname LIKE 'idx\_%')),
    (8,  'Security',  'Login wm03_app',     '=',   1, (SELECT count(*) FROM pg_roles WHERE rolname = 'wm03_app' AND rolcanlogin)),
    (9,  'Reference', 'Transaction types',  '=',   8, (SELECT count(*) FROM transaction_type)),
    (10, 'Reference', 'Channels',           '=',   5, (SELECT count(*) FROM channel)),
    (11, 'Reference', 'Locations',          '=',   7, (SELECT count(*) FROM location)),
    (12, 'Reference', 'Statuses',           '=',   4, (SELECT count(*) FROM transaction_status)),
    (13, 'Reference', 'Risk levels',        '=',   3, (SELECT count(*) FROM risk_level)),
    (14, 'Reference', 'Fraud rules',        '=',   4, (SELECT count(*) FROM fraud_rule)),
    (15, 'Reference', 'Application users',  '=',   3, (SELECT count(*) FROM app_user)),
    (16, 'Data',      'Customers',          '>=',  7, (SELECT count(*) FROM customer)),
    (17, 'Data',      'Accounts',           '>=', 12, (SELECT count(*) FROM account)),
    (18, 'Data',      'Transactions',       '>=', 12, (SELECT count(*) FROM bank_transaction)),
    (19, 'Integrity', 'Transactions without a valid account', '=', 0,
         (SELECT count(*) FROM bank_transaction t WHERE NOT EXISTS (SELECT 1 FROM account a WHERE a.account_id = t.account_id))),
    (20, 'Integrity', 'Alert rule links without an alert',    '=', 0,
         (SELECT count(*) FROM fraud_alert_rule r WHERE NOT EXISTS (SELECT 1 FROM fraud_alert a WHERE a.alert_id = r.alert_id))),
    (21, 'WM03',      'Reference sequence exists',            '=', 1,
         (SELECT count(*) FROM pg_sequences WHERE sequencename = 'bank_transaction_ref_seq')),
    (22, 'WM03',      'INTL_HIGH_RISK threshold is 10000',    '=', 1,
         (SELECT count(*) FROM fraud_rule WHERE rule_code = 'INTL_HIGH_RISK' AND threshold_value = 10000)),
    (23, 'WM03',      'wm03_app can use the sequence',        '=', 1,
         (SELECT CASE WHEN has_sequence_privilege('wm03_app', 'bank_transaction_ref_seq', 'USAGE') THEN 1 ELSE 0 END)),
    (24, 'WM03',      'wm03_app cannot delete transactions',  '=', 0,
         (SELECT CASE WHEN has_table_privilege('wm03_app', 'bank_transaction', 'DELETE') THEN 1 ELSE 0 END))
)
SELECT seq, area, item,
       CASE rule WHEN '=' THEN expected::text ELSE rule || ' ' || expected END AS expected,
       actual,
       CASE WHEN (rule = '=' AND actual = expected) OR (rule = '>=' AND actual >= expected) THEN 'PASS' ELSE 'FAIL' END AS result
FROM checks
ORDER BY seq;
