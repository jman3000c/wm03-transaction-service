-- =====================================================================
-- 07_wm03_test_accounts.sql   (WM03 WA0103, MANDLA_JIANE)
-- Adds one closed account so the ACCOUNT_INACTIVE rule (US-03, WA0101 Q-06) can be tried by hand
-- in Bruno. The WM02 seed data has active accounts only. Dummy data, not a real account.
-- Run in DBeaver on the wm03_txn connection, PostgreSQL 16 on port 5434, as postgres.
-- Safe to run more than once.
-- =====================================================================
INSERT INTO account (account_number, customer_id, account_type, opened_date, is_active)
SELECT '4199000001', min(customer_id), 'SAVINGS', DATE '2019-03-01', false
  FROM customer
ON CONFLICT (account_number) DO NOTHING;

SELECT account_number, account_type, is_active
  FROM account
 WHERE account_number = '4199000001';
