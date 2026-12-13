-- =====================================================================
-- 04_wm03_additions.sql   (WM03 WA0102.03, MANDLA_JIANE)
-- Changes agreed in WA0101 that sit on top of the WM02 schema. ERD v1.3 is unchanged.
--   Q-01  bank_transaction_ref_seq gives new SB references (SB200000 upwards).
--         WM02 demo rows use SB100000 to SB100011, so the ranges cannot clash.
--   Q-04  INTL_HIGH_RISK gets a threshold of R10 000.
-- Run after 03_seed_demo_data.sql, because the seed script reloads fraud_rule.
-- Run as postgres on wm03_txn. Safe to run again.
-- =====================================================================
BEGIN;

CREATE SEQUENCE IF NOT EXISTS bank_transaction_ref_seq
    AS INTEGER
    START WITH 200000
    MINVALUE 200000
    MAXVALUE 99999999          -- SB plus at most 8 digits, matches ck_bank_transaction_id_format
    NO CYCLE;

COMMENT ON SEQUENCE bank_transaction_ref_seq IS 'Source of new SB transaction references (WA0101 Q-01)';

UPDATE fraud_rule
   SET threshold_value = 10000
 WHERE rule_code = 'INTL_HIGH_RISK';

COMMIT;

SELECT rule_code, threshold_value, is_active FROM fraud_rule ORDER BY rule_id;
