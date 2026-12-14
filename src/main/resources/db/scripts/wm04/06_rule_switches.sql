-- =====================================================================
-- 06_rule_switches.sql   (WM04 WA0102.03, MANDLA_JIANE)
-- Preconditions for the manual test cases. Run ONE statement at a time (Ctrl+Enter), then the Bruno request.
-- Run 05_reset_rule_baseline.sql after each test case.
-- Run in DBeaver on the wm04_test connection, PostgreSQL 16 on port 5434, as postgres.
-- =====================================================================

-- S-01  TC-FRD-004  VEL_LIMIT threshold 6
UPDATE fraud_rule SET threshold_value = 6 WHERE rule_code = 'VEL_LIMIT';

-- S-02  TC-FRD-014  INTL_HIGH_RISK switched off
UPDATE fraud_rule SET is_active = false WHERE rule_code = 'INTL_HIGH_RISK';

-- S-03  TC-FRD-015  HIGH_AMOUNT threshold 30000
UPDATE fraud_rule SET threshold_value = 30000 WHERE rule_code = 'HIGH_AMOUNT';
