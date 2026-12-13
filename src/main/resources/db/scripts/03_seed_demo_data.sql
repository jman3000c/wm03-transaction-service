-- =====================================================================
-- 03_seed_demo_data.sql   (WM03 WA0102.03, MANDLA_JIANE)
-- Copied from WM02 SE0102 (03_Seed_Demo_Data.sql) without changes to the schema.
-- Only the target database name changed from wm02_fraud to wm03_txn (WA0101 Q-12).
-- Run in DBeaver on the wm03_txn connection, PostgreSQL 16 on port 5434, as postgres.
-- The original WM02 header follows.
-- =====================================================================

-- =====================================================================
-- 03_seed_demo_data.sql   (evidence name MANDLA_JIANE_SE_WE01_WA0104.01_Seed_Demo_Data.sql)
-- WM02 WE01 WA0104 Link database to an application
-- Loads the reference data the application needs, plus the first 12 rows of
-- standard_bank_transactions_1000.csv so the screens have real data to show.
-- Run after 01_create_tables.sql and 02_add_foreign_keys.sql.
--
-- WARNING  Empties all 13 tables first. Development database only (wm03_txn).
-- No id values are typed by hand. Every foreign key is looked up by name, because
-- identity numbers can have gaps (WA0103 finding TH-02).
-- =====================================================================

BEGIN;

TRUNCATE audit_log, fraud_alert_rule, fraud_alert, bank_transaction, account, customer,
         fraud_rule, app_user, transaction_type, channel, location, transaction_status, risk_level
         RESTART IDENTITY;

-- ---------------------------------------------------------------------
-- Reference data
-- ---------------------------------------------------------------------
INSERT INTO transaction_type (type_name, direction) VALUES
    ('ATM Withdrawal', 'DR'), ('Cash Deposit', 'CR'), ('Debit Order', 'DR'), ('EFT Payment', 'DR'),
    ('International Payment', 'DR'), ('Online Transfer', 'DR'), ('POS Purchase', 'DR'), ('Salary Deposit', 'CR');

INSERT INTO channel (channel_name) VALUES
    ('ATM'), ('Branch'), ('Mobile App'), ('Online Banking'), ('POS Terminal');

INSERT INTO location (city, province) VALUES
    ('Bloemfontein', 'Free State'), ('Cape Town', 'Western Cape'), ('Durban', 'KwaZulu-Natal'),
    ('Johannesburg', 'Gauteng'), ('Polokwane', 'Limpopo'), ('Port Elizabeth', 'Eastern Cape'), ('Pretoria', 'Gauteng');

INSERT INTO transaction_status (status_name, is_final) VALUES
    ('Success', true), ('Pending', false), ('Failed', true), ('Flagged', false);

INSERT INTO risk_level (level_name, severity_rank) VALUES
    ('Low', 1), ('Medium', 2), ('High', 3);

INSERT INTO fraud_rule (rule_code, rule_name, threshold_value) VALUES
    ('VEL_LIMIT',      'Too many transactions on one account in a short time', 5),
    ('LOC_MISMATCH',   'Transaction location differs from the usual pattern', NULL),
    ('HIGH_AMOUNT',    'Single transaction above the amount limit',            25000),
    ('INTL_HIGH_RISK', 'International payment scored as high risk',            NULL);

INSERT INTO app_user (username, full_name, role) VALUES
    ('analyst.one', 'Fraud Analyst One', 'FRAUD_ANALYST'),
    ('analyst.two', 'Fraud Analyst Two', 'FRAUD_ANALYST'),
    ('ops.admin',   'Operations Admin',  'ADMIN');

-- ---------------------------------------------------------------------
-- Demo data, first 12 rows of the SBSA dataset
-- ---------------------------------------------------------------------
CREATE TEMP TABLE demo_rows (
    transaction_id  VARCHAR(10), account_number VARCHAR(10), customer_name VARCHAR(100),
    transaction_date DATE, type_name VARCHAR(30), amount_zar NUMERIC(15,2),
    channel_name VARCHAR(30), city VARCHAR(50), status_name VARCHAR(20), level_name VARCHAR(10)
) ON COMMIT DROP;

INSERT INTO demo_rows VALUES
    ('SB100000', '4128728463', 'Thabo Mokoena',  '2025-12-13', 'ATM Withdrawal',  31989.37, 'POS Terminal',   'Johannesburg',   'Success', 'High'),
    ('SB100001', '4141227216', 'Tebogo Mashego', '2025-11-05', 'ATM Withdrawal',  29545.10, 'Mobile App',     'Polokwane',      'Success', 'Low'),
    ('SB100002', '4147338124', 'Sipho Nkosi',    '2025-03-23', 'Cash Deposit',     9981.94, 'Online Banking', 'Durban',         'Pending', 'Low'),
    ('SB100003', '4155176955', 'Thabo Mokoena',  '2025-02-17', 'Salary Deposit',  13929.67, 'Online Banking', 'Johannesburg',   'Flagged', 'High'),
    ('SB100004', '4171662963', 'Tebogo Mashego', '2025-03-05', 'Debit Order',     17981.02, 'Online Banking', 'Johannesburg',   'Success', 'Low'),
    ('SB100005', '4119335534', 'Sipho Nkosi',    '2025-12-05', 'Debit Order',     27624.43, 'ATM',            'Port Elizabeth', 'Pending', 'Low'),
    ('SB100006', '4161019678', 'Bongani Ndlovu', '2025-08-21', 'EFT Payment',     14504.93, 'Branch',         'Pretoria',       'Success', 'Medium'),
    ('SB100007', '4196977837', 'Thabo Mokoena',  '2025-11-08', 'Salary Deposit',  18540.54, 'ATM',            'Polokwane',      'Pending', 'Low'),
    ('SB100008', '4195899313', 'Tebogo Mashego', '2025-04-23', 'POS Purchase',    36469.88, 'Branch',         'Port Elizabeth', 'Success', 'High'),
    ('SB100009', '4114308421', 'Zanele Sithole', '2025-07-25', 'ATM Withdrawal',  38427.26, 'Branch',         'Johannesburg',   'Success', 'Medium'),
    ('SB100010', '4163100814', 'Ayanda Zulu',    '2025-03-15', 'Debit Order',     10588.59, 'Branch',         'Pretoria',       'Failed',  'Low'),
    ('SB100011', '4188320463', 'Kagiso Molefe',  '2025-07-05', 'Online Transfer', 12369.04, 'ATM',            'Pretoria',       'Failed',  'Medium');

-- One customer per distinct name (assumption A-01), name split into first and last (1NF)
INSERT INTO customer (first_name, last_name)
SELECT DISTINCT split_part(customer_name, ' ', 1), split_part(customer_name, ' ', 2)
FROM demo_rows ORDER BY 1, 2;

INSERT INTO account (account_number, customer_id)
SELECT d.account_number, c.customer_id
FROM demo_rows d
JOIN customer c ON c.first_name = split_part(d.customer_name, ' ', 1)
               AND c.last_name  = split_part(d.customer_name, ' ', 2);

INSERT INTO bank_transaction (transaction_id, account_id, transaction_type_id, channel_id, location_id,
                              status_id, risk_level_id, transaction_date, amount_zar)
SELECT d.transaction_id, a.account_id, tt.transaction_type_id, ch.channel_id, l.location_id,
       s.status_id, r.risk_level_id, d.transaction_date, d.amount_zar
FROM demo_rows d
JOIN account            a  ON a.account_number = d.account_number
JOIN transaction_type   tt ON tt.type_name     = d.type_name
JOIN channel            ch ON ch.channel_name  = d.channel_name
JOIN location           l  ON l.city           = d.city
JOIN transaction_status s  ON s.status_name    = d.status_name
JOIN risk_level         r  ON r.level_name     = d.level_name;

COMMIT;

-- Quick check, expected 7 customers, 12 accounts, 12 transactions
SELECT (SELECT count(*) FROM customer) AS customers,
       (SELECT count(*) FROM account) AS accounts,
       (SELECT count(*) FROM bank_transaction) AS transactions;
