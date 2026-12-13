-- =====================================================================
-- 08_fraud_rule_maintenance.sql   (WM03 WA0103, US-10, MANDLA_JIANE)
-- How the fraud team switches rules on or off and changes thresholds without a code release.
-- The service reads fraud_rule for every transaction, so a committed change applies to the next
-- transaction. No restart is needed.
-- Run in DBeaver on the wm03_txn connection as postgres. The wm03_app role cannot change rules.
-- Run one statement at a time (Ctrl+Enter). Each change is in its own transaction.
-- =====================================================================

-- 1. Current rules
SELECT rule_id, rule_code, threshold_value, is_active
  FROM fraud_rule
 ORDER BY rule_id;

-- 2. Switch a rule off (example HIGH_AMOUNT). Transactions above R25 000 are no longer flagged.
-- UPDATE fraud_rule SET is_active = false WHERE rule_code = 'HIGH_AMOUNT';

-- 3. Switch it back on
-- UPDATE fraud_rule SET is_active = true WHERE rule_code = 'HIGH_AMOUNT';

-- 4. Change a threshold (example VEL_LIMIT from 5 to 8 transactions in the window)
-- UPDATE fraud_rule SET threshold_value = 8 WHERE rule_code = 'VEL_LIMIT';

-- 5. Put the agreed WA0101 values back
-- UPDATE fraud_rule SET threshold_value = 5,     is_active = true WHERE rule_code = 'VEL_LIMIT';
-- UPDATE fraud_rule SET threshold_value = NULL,  is_active = true WHERE rule_code = 'LOC_MISMATCH';
-- UPDATE fraud_rule SET threshold_value = 25000, is_active = true WHERE rule_code = 'HIGH_AMOUNT';
-- UPDATE fraud_rule SET threshold_value = 10000, is_active = true WHERE rule_code = 'INTL_HIGH_RISK';
