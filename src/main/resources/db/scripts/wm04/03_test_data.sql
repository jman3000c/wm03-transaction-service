-- =====================================================================
-- 03_test_data.sql   (WM04 WA0102.03, MANDLA_JIANE)
-- WM04 test data. 40 functional test accounts (one per test case, data preparation sheet),
-- account 4204000099 with 25 history rows for paging, 200 load accounts and one burst account for JMeter. Safe to run again.
-- Run in DBeaver on the wm04_test connection, PostgreSQL 16 on port 5434, as postgres.
-- =====================================================================

BEGIN;
INSERT INTO customer (first_name, last_name)
SELECT v.f, v.l FROM (VALUES ('Wm04', 'Functional'), ('Wm04', 'Load')) AS v(f, l)
 WHERE NOT EXISTS (SELECT 1 FROM customer c WHERE c.first_name = v.f AND c.last_name = v.l);

-- Functional test accounts 4204000001 to 4204000040, active, no history
INSERT INTO account (account_number, customer_id, account_type, opened_date, is_active)
SELECT '42040000' || lpad(n::text, 2, '0'), c.customer_id, 'CHEQUE', DATE '2026-01-05', true
  FROM generate_series(1, 40) AS n
 CROSS JOIN (SELECT customer_id FROM customer WHERE first_name = 'Wm04' AND last_name = 'Functional') c
ON CONFLICT (account_number) DO NOTHING;

-- Paging account with exactly 25 transactions, one a day from 01 June 2026
INSERT INTO account (account_number, customer_id, account_type, opened_date, is_active)
SELECT '4204000099', customer_id, 'SAVINGS', DATE '2026-01-05', true
  FROM customer WHERE first_name = 'Wm04' AND last_name = 'Functional'
ON CONFLICT (account_number) DO NOTHING;

INSERT INTO bank_transaction (transaction_id, account_id, transaction_type_id, channel_id, location_id,
                              status_id, risk_level_id, transaction_date, amount_zar)
SELECT 'SB' || (3000000 + n), a.account_id, tt.transaction_type_id, ch.channel_id, l.location_id,
       s.status_id, r.risk_level_id, TIMESTAMP '2026-06-01 10:00' + (n - 1) * INTERVAL '1 day', 100 + n
  FROM generate_series(1, 25) AS n
  JOIN account a ON a.account_number = '4204000099'
  JOIN transaction_type tt ON tt.type_name = 'EFT Payment'
  JOIN channel ch ON ch.channel_name = 'Mobile App'
  JOIN location l ON l.city = 'Johannesburg'
  JOIN transaction_status s ON s.status_name = 'Success'
  JOIN risk_level r ON r.level_name = 'Low'
ON CONFLICT (transaction_id) DO NOTHING;

-- JMeter load accounts 4204100001 to 4204100200 and burst account 4204100999
INSERT INTO account (account_number, customer_id, account_type, opened_date, is_active)
SELECT '4204' || lpad((100000 + n)::text, 6, '0'), c.customer_id, 'CHEQUE', DATE '2026-01-05', true
  FROM (SELECT generate_series(1, 200) AS n UNION ALL SELECT 999) AS g
 CROSS JOIN (SELECT customer_id FROM customer WHERE first_name = 'Wm04' AND last_name = 'Load') c
ON CONFLICT (account_number) DO NOTHING;
COMMIT;

SELECT (SELECT count(*) FROM account WHERE account_number BETWEEN '4204000001' AND '4204000040') AS functional_accounts,
       (SELECT count(*) FROM bank_transaction t JOIN account a ON a.account_id = t.account_id WHERE a.account_number = '4204000099') AS paging_rows,
       (SELECT count(*) FROM account WHERE account_number LIKE '42041%') AS load_accounts;
