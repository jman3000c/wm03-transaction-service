-- =====================================================================
-- 05_reset_rule_baseline.sql   (WM04 WA0102.03, MANDLA_JIANE)
-- Puts the four fraud rules back to the WM03 baseline after TC-FRD-004 and TC-FRD-014 to TC-FRD-016.
-- Run in DBeaver on the wm04_test connection, PostgreSQL 16 on port 5434, as postgres.
-- =====================================================================

UPDATE fraud_rule SET threshold_value = 5,     is_active = true WHERE rule_code = 'VEL_LIMIT';
UPDATE fraud_rule SET threshold_value = NULL,  is_active = true WHERE rule_code = 'LOC_MISMATCH';
UPDATE fraud_rule SET threshold_value = 25000, is_active = true WHERE rule_code = 'HIGH_AMOUNT';
UPDATE fraud_rule SET threshold_value = 10000, is_active = true WHERE rule_code = 'INTL_HIGH_RISK';

SELECT rule_code, threshold_value, is_active FROM fraud_rule ORDER BY rule_id;
