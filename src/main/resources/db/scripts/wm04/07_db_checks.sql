-- =====================================================================
-- 07_db_checks.sql   (WM04 WA0102.03, MANDLA_JIANE)
-- Database checks used by the test cases. Run one query at a time. DBeaver asks for the :parameters.
-- Run in DBeaver on the wm04_test connection, PostgreSQL 16 on port 5434, as postgres.
-- =====================================================================

-- Q-TXN-002  TC-TXN-002  row stored with the values sent  (:ref = reference from TC-TXN-001)
SELECT t.transaction_id, a.account_number, tt.type_name, ch.channel_name, l.city, t.transaction_date, t.amount_zar, s.status_name, r.level_name
  FROM bank_transaction t
  JOIN account a ON a.account_id = t.account_id
  JOIN transaction_type tt ON tt.transaction_type_id = t.transaction_type_id
  JOIN channel ch ON ch.channel_id = t.channel_id
  JOIN location l ON l.location_id = t.location_id
  JOIN transaction_status s ON s.status_id = t.status_id
  JOIN risk_level r ON r.risk_level_id = t.risk_level_id
 WHERE t.transaction_id = :ref;

-- Q-TXN-018  TC-TXN-018  counts before and after the 422 requests
SELECT (SELECT count(*) FROM bank_transaction) AS transactions, (SELECT count(*) FROM audit_log) AS audit_rows;

-- Q-ALR-001  TC-ALR-001  exactly one alert for the reference  (:ref)
SELECT count(*) AS alerts, min(alert_status) AS status FROM fraud_alert WHERE transaction_id = :ref;

-- Q-ALR-002  TC-ALR-002  one rule row per broken rule  (:ref)
SELECT fr.rule_code, far.observed_value
  FROM fraud_alert fa
  JOIN fraud_alert_rule far ON far.alert_id = fa.alert_id
  JOIN fraud_rule fr ON fr.rule_id = far.rule_id
 WHERE fa.transaction_id = :ref
 ORDER BY fr.rule_code;

-- Q-ALR-005  TC-ALR-005  no alert for a clean transaction  (:ref)
SELECT count(*) AS alerts FROM fraud_alert WHERE transaction_id = :ref;

-- Q-ALR-010  TC-ALR-010  assigned analyst and status  (:alert_id = alert A)
SELECT fa.alert_id, fa.alert_status, u.username, fa.resolved_at
  FROM fraud_alert fa LEFT JOIN app_user u ON u.user_id = fa.assigned_to
 WHERE fa.alert_id = :alert_id;

-- Q-AUD-001  TC-AUD-001  audit row of a new transaction  (:ref)
SELECT entity_name, entity_key, action, user_id, new_value ->> 'amountZar' AS amount, logged_at
  FROM audit_log WHERE entity_name = 'bank_transaction' AND entity_key = :ref;

-- Q-AUD-002  TC-AUD-002  audit row of a new alert  (:alert_id = alert of TC-ALR-001)
SELECT entity_name, entity_key, action, user_id, new_value ->> 'alertStatus' AS status
  FROM audit_log WHERE entity_name = 'fraud_alert' AND entity_key = :alert_id::text AND action = 'INSERT';

-- Q-AUD-003 and Q-AUD-004  TC-AUD-003, TC-AUD-004  history of alerts A and B  (:alert_a, :alert_b)
SELECT entity_key, action, user_id, old_value ->> 'alertStatus' AS old_status, new_value ->> 'alertStatus' AS new_status, logged_at
  FROM audit_log
 WHERE entity_name = 'fraud_alert' AND entity_key IN (:alert_a::text, :alert_b::text)
 ORDER BY entity_key, audit_id;

-- Q-AUD-005  TC-AUD-005  audit count matches the changes made in this cycle (wm04_test reset at the start)
SELECT (SELECT count(*) FROM audit_log) AS audit_rows,
       (SELECT count(*) FROM bank_transaction WHERE transaction_id ~ '^SB[2-9][0-9]{5}$') AS new_transactions,
       (SELECT count(*) FROM fraud_alert) AS new_alerts,
       (SELECT count(*) FROM audit_log WHERE entity_name = 'fraud_alert' AND action = 'UPDATE') AS alert_updates;

-- Q-NFR-003  TC-NFR-003  application connections use wm03_app
SELECT usename, application_name, count(*) AS connections
  FROM pg_stat_activity WHERE datname = 'wm04_test' AND application_name LIKE 'PostgreSQL JDBC%'
 GROUP BY usename, application_name;

-- Q-PERF-003  TC-PERF-003  burst results on account 4204100999
SELECT s.status_name, count(*) AS transactions, string_agg(far.observed_value::text, ', ' ORDER BY far.observed_value) AS vel_observed
  FROM bank_transaction t
  JOIN account a ON a.account_id = t.account_id
  JOIN transaction_status s ON s.status_id = t.status_id
  LEFT JOIN fraud_alert fa ON fa.transaction_id = t.transaction_id
  LEFT JOIN fraud_alert_rule far ON far.alert_id = fa.alert_id
 WHERE a.account_number = '4204100999'
 GROUP BY s.status_name;

-- Q-SEC-005  TC-SEC-005  location table unchanged
SELECT count(*) AS locations FROM location;
