-- =====================================================================
-- 08_cycle_checks.sql   (WM04 WA0103.01, MANDLA_JIANE)
-- End of cycle database checks for the test cases verified in the database, with no parameters.
-- Every row of the first query must show PASS. The second query shows the audit history of the
-- life cycle alerts on account 4204000031 for TC-AUD-003 and TC-AUD-004.
-- Run in DBeaver on the wm04_test connection, PostgreSQL 16 on port 5434, as postgres, while the
-- application is running. Read only.
-- =====================================================================
WITH new_tx AS (
    SELECT t.* FROM bank_transaction t WHERE t.transaction_id ~ '^SB[2-9][0-9]{5}$'
), checks (seq, test_case, item, rule, expected, actual) AS (
    VALUES
    (1, 'TC-TXN-002', 'Rows of TC-TXN-001 on 4204000001 stored with the values sent', '>=', 1,
        (SELECT count(*) FROM bank_transaction t JOIN account a ON a.account_id = t.account_id
           JOIN transaction_type tt ON tt.transaction_type_id = t.transaction_type_id
           JOIN channel ch ON ch.channel_id = t.channel_id JOIN location l ON l.location_id = t.location_id
           JOIN transaction_status s ON s.status_id = t.status_id JOIN risk_level r ON r.risk_level_id = t.risk_level_id
          WHERE a.account_number = '4204000001' AND tt.type_name = 'EFT Payment' AND ch.channel_name = 'Mobile App'
            AND l.city = 'Durban' AND t.amount_zar = 1500.50 AND s.status_name = 'Success' AND r.level_name = 'Low')),
    (2, 'TC-TXN-002', 'Rows on 4204000001 with any other value', '=', 0,
        (SELECT count(*) FROM bank_transaction t JOIN account a ON a.account_id = t.account_id
          WHERE a.account_number = '4204000001' AND t.amount_zar <> 1500.50)),
    (3, 'TC-TXN-018', 'Rows written for the inactive account 4199000001', '=', 0,
        (SELECT count(*) FROM bank_transaction t JOIN account a ON a.account_id = t.account_id
          WHERE a.account_number = '4199000001')),
    (4, 'TC-TXN-018', 'Rows dated more than 5 minutes after they were logged', '=', 0,
        (SELECT count(*) FROM new_tx t JOIN audit_log al ON al.entity_name = 'bank_transaction'
           AND al.entity_key = t.transaction_id AND al.action = 'INSERT'
          WHERE t.transaction_date > al.logged_at + interval '5 minutes')),
    (5, 'TC-AUD-001', 'New transactions without exactly one INSERT audit row', '=', 0,
        (SELECT count(*) FROM new_tx t WHERE (SELECT count(*) FROM audit_log al WHERE al.entity_name = 'bank_transaction'
           AND al.entity_key = t.transaction_id AND al.action = 'INSERT') <> 1)),
    (6, 'TC-AUD-001', 'Audit amount different from the stored amount', '=', 0,
        (SELECT count(*) FROM new_tx t JOIN audit_log al ON al.entity_name = 'bank_transaction'
           AND al.entity_key = t.transaction_id AND al.action = 'INSERT'
          WHERE (al.new_value ->> 'amountZar')::numeric <> t.amount_zar)),
    (7, 'TC-AUD-002', 'Alerts without exactly one INSERT audit row with status OPEN', '=', 0,
        (SELECT count(*) FROM fraud_alert fa WHERE (SELECT count(*) FROM audit_log al WHERE al.entity_name = 'fraud_alert'
           AND al.entity_key = fa.alert_id::text AND al.action = 'INSERT' AND al.new_value ->> 'alertStatus' = 'OPEN') <> 1)),
    (8, 'TC-AUD-004', 'INSERT audit rows with a user_id (system actions)', '=', 0,
        (SELECT count(*) FROM audit_log WHERE action = 'INSERT' AND user_id IS NOT NULL)),
    (9, 'TC-AUD-004', 'Assign audit rows without a user_id', '=', 0,
        (SELECT count(*) FROM audit_log WHERE entity_name = 'fraud_alert' AND action = 'UPDATE'
            AND new_value ->> 'alertStatus' = 'INVESTIGATING' AND user_id IS NULL)),
    (10, 'TC-AUD-005', 'audit_rows minus (new transactions + alerts + alert updates)', '=', 0,
        (SELECT (SELECT count(*) FROM audit_log)
              - (SELECT count(*) FROM new_tx)
              - (SELECT count(*) FROM fraud_alert)
              - (SELECT count(*) FROM audit_log WHERE entity_name = 'fraud_alert' AND action = 'UPDATE'))),
    (11, 'TC-NFR-003', 'Application connections to wm04_test as wm03_app', '>=', 1,
        (SELECT count(*) FROM pg_stat_activity WHERE datname = 'wm04_test'
            AND application_name LIKE 'PostgreSQL JDBC%' AND usename = 'wm03_app')),
    (12, 'TC-NFR-003', 'Application connections to wm04_test as any other role', '=', 0,
        (SELECT count(*) FROM pg_stat_activity WHERE datname = 'wm04_test'
            AND application_name LIKE 'PostgreSQL JDBC%' AND usename <> 'wm03_app')),
    (13, 'TC-SEC-005', 'Locations still 7 after the injection tests and the ZAP scan', '=', 7,
        (SELECT count(*) FROM location))
)
SELECT seq, test_case, item, expected, actual,
       CASE WHEN (rule = '=' AND actual = expected) OR (rule = '>=' AND actual >= expected) THEN 'PASS' ELSE 'FAIL' END AS result
  FROM checks
 ORDER BY seq;

-- TC-AUD-003 and TC-AUD-004 detail, audit history of the three most recent life cycle alerts (A, B, C)
SELECT fa.alert_id, al.action, u.username AS user_name,
       al.old_value ->> 'alertStatus' AS old_status, al.new_value ->> 'alertStatus' AS new_status, al.logged_at
  FROM fraud_alert fa
  JOIN bank_transaction t ON t.transaction_id = fa.transaction_id
  JOIN account a ON a.account_id = t.account_id
  JOIN audit_log al ON al.entity_name = 'fraud_alert' AND al.entity_key = fa.alert_id::text
  LEFT JOIN app_user u ON u.user_id = al.user_id
 WHERE a.account_number = '4204000031'
   AND fa.alert_id IN (SELECT fa2.alert_id FROM fraud_alert fa2 JOIN bank_transaction t2 ON t2.transaction_id = fa2.transaction_id
                         JOIN account a2 ON a2.account_id = t2.account_id
                        WHERE a2.account_number = '4204000031' ORDER BY fa2.alert_id DESC LIMIT 3)
 ORDER BY fa.alert_id, al.audit_id;
