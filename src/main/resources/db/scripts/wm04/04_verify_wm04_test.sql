-- =====================================================================
-- 04_verify_wm04_test.sql   (WM04 WA0102.03, MANDLA_JIANE)
-- One-query readiness check of wm04_test before each test cycle. Read only. Every row must show PASS.
-- Run in DBeaver on the wm04_test connection, PostgreSQL 16 on port 5434, as postgres.
-- =====================================================================
WITH checks (seq, area, item, rule, expected, actual) AS (
    VALUES
    (1,  'Database',  'Connected to wm04_test',            '=',   1, (SELECT CASE WHEN current_database() = 'wm04_test' THEN 1 ELSE 0 END)),
    (2,  'Structure', 'Tables',                            '=',  13, (SELECT count(*) FROM information_schema.tables WHERE table_schema = 'public' AND table_type = 'BASE TABLE')),
    (3,  'Reference', 'Transaction types',                 '=',   8, (SELECT count(*) FROM transaction_type)),
    (4,  'Reference', 'Channels',                          '=',   5, (SELECT count(*) FROM channel)),
    (5,  'Reference', 'Locations',                         '=',   7, (SELECT count(*) FROM location)),
    (6,  'Reference', 'Application users',                 '=',   3, (SELECT count(*) FROM app_user)),
    (7,  'Baseline',  'VEL_LIMIT 5 and active',            '=',   1, (SELECT count(*) FROM fraud_rule WHERE rule_code = 'VEL_LIMIT' AND threshold_value = 5 AND is_active)),
    (8,  'Baseline',  'LOC_MISMATCH active',               '=',   1, (SELECT count(*) FROM fraud_rule WHERE rule_code = 'LOC_MISMATCH' AND is_active)),
    (9,  'Baseline',  'HIGH_AMOUNT 25000 and active',      '=',   1, (SELECT count(*) FROM fraud_rule WHERE rule_code = 'HIGH_AMOUNT' AND threshold_value = 25000 AND is_active)),
    (10, 'Baseline',  'INTL_HIGH_RISK 10000 and active',   '=',   1, (SELECT count(*) FROM fraud_rule WHERE rule_code = 'INTL_HIGH_RISK' AND threshold_value = 10000 AND is_active)),
    (11, 'Data',      'History rows SB100000 to SB100999', '=', 1000, (SELECT count(*) FROM bank_transaction WHERE transaction_id BETWEEN 'SB100000' AND 'SB100999')),
    (12, 'Data',      'Functional test accounts',          '=', 40, (SELECT count(*) FROM account WHERE account_number BETWEEN '4204000001' AND '4204000040' AND is_active)),
    (13, 'Data',      'Paging account rows',               '=',  25, (SELECT count(*) FROM bank_transaction t JOIN account a ON a.account_id = t.account_id WHERE a.account_number = '4204000099')),
    (14, 'Data',      'Load and burst accounts',           '=', 201, (SELECT count(*) FROM account WHERE account_number LIKE '42041%')),
    (15, 'Data',      'Inactive account 4199000001',      '=',   1, (SELECT count(*) FROM account WHERE account_number = '4199000001' AND NOT is_active)),
    (16, 'Data',      'Unknown account 4204999999 absent', '=',   0, (SELECT count(*) FROM account WHERE account_number = '4204999999')),
    (17, 'Clean',     'No WM04 test transactions yet',     '=',   0, (SELECT count(*) FROM bank_transaction t JOIN account a ON a.account_id = t.account_id WHERE a.account_number LIKE '4204%' AND a.account_number <> '4204000099')),
    (18, 'Clean',     'No alerts or audit rows yet',       '=',   0, (SELECT (SELECT count(*) FROM fraud_alert) + (SELECT count(*) FROM audit_log))),
    (19, 'Security',  'wm03_app can connect',              '=',   1, (SELECT CASE WHEN has_database_privilege('wm03_app', 'wm04_test', 'CONNECT') THEN 1 ELSE 0 END)),
    (20, 'Security',  'wm03_app can use the sequence',     '=',   1, (SELECT CASE WHEN has_sequence_privilege('wm03_app', 'bank_transaction_ref_seq', 'USAGE') THEN 1 ELSE 0 END)),
    (21, 'Security',  'wm03_app cannot delete',            '=',   0, (SELECT CASE WHEN has_table_privilege('wm03_app', 'bank_transaction', 'DELETE') THEN 1 ELSE 0 END)),
    (22, 'Security',  'wm03_app cannot change rules',      '=',   0, (SELECT CASE WHEN has_table_privilege('wm03_app', 'fraud_rule', 'UPDATE') THEN 1 ELSE 0 END))
)
SELECT seq, area, item, expected, actual,
       CASE WHEN (rule = '=' AND actual = expected) THEN 'PASS' ELSE 'FAIL' END AS result
  FROM checks
 ORDER BY seq;
