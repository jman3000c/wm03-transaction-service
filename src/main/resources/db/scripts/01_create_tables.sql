-- =====================================================================
-- 01_create_tables.sql   (WM03 WA0102.03, MANDLA_JIANE)
-- Copied from WM02 SE0102 (01_Create_Tables.sql) without changes to the schema.
-- Only the target database name changed from wm02_fraud to wm03_txn (WA0101 Q-12).
-- Run in DBeaver on the wm03_txn connection, PostgreSQL 16 on port 5434, as postgres.
-- The original WM02 header follows.
-- =====================================================================

-- =====================================================================
-- MANDLA_JIANE_SE_WE01_WA0102.01_DDL_Create_Tables.sql
-- WM02 WE01 WA0102 Construct tables based on the model
-- Scenario  SBSA Real-Time Transaction Processing and Fraud Monitoring
-- Model     ERD v1.1 (WA0101.05)
-- Target    PostgreSQL, database wm03_txn (run in DBeaver or psql)
-- Version   1.0 (fixes errors E-01 to E-07 from draft v0.1)
--
-- Scope of this script
--   Tables, primary keys, NOT NULL, UNIQUE, CHECK and DEFAULT constraints.
--   FOREIGN KEY constraints are added with ALTER TABLE in WA0103.
--   Foreign key columns are created here with matching data types.
-- =====================================================================

-- WARNING  The DROP statements below delete all 13 tables and their data.
--          Development database only (wm03_txn). Never run against a shared or production database.
-- Make the script safe to re-run (E-05). Children first, parents last.
DROP TABLE IF EXISTS audit_log          CASCADE;
DROP TABLE IF EXISTS fraud_alert_rule   CASCADE;
DROP TABLE IF EXISTS fraud_alert        CASCADE;
DROP TABLE IF EXISTS app_user           CASCADE;
DROP TABLE IF EXISTS fraud_rule         CASCADE;
DROP TABLE IF EXISTS bank_transaction   CASCADE;
DROP TABLE IF EXISTS risk_level         CASCADE;
DROP TABLE IF EXISTS transaction_status CASCADE;
DROP TABLE IF EXISTS location           CASCADE;
DROP TABLE IF EXISTS channel            CASCADE;
DROP TABLE IF EXISTS transaction_type   CASCADE;
DROP TABLE IF EXISTS account            CASCADE;
DROP TABLE IF EXISTS customer           CASCADE;

-- ---------------------------------------------------------------------
-- Core banking tables
-- ---------------------------------------------------------------------
CREATE TABLE customer (
    customer_id  BIGINT       GENERATED ALWAYS AS IDENTITY,
    first_name   VARCHAR(50)  NOT NULL,
    last_name    VARCHAR(50)  NOT NULL,
    id_number    CHAR(13),
    email        VARCHAR(120),
    created_at   TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT pk_customer           PRIMARY KEY (customer_id),
    CONSTRAINT uq_customer_id_number UNIQUE (id_number),
    CONSTRAINT ck_customer_id_number CHECK (id_number ~ '^[0-9]{13}$')
);

CREATE TABLE account (
    account_id      BIGINT       GENERATED ALWAYS AS IDENTITY,
    account_number  VARCHAR(10)  NOT NULL,
    customer_id     BIGINT       NOT NULL,                 -- FK to customer in WA0103
    account_type    VARCHAR(20)  NOT NULL DEFAULT 'CHEQUE',
    opened_date     DATE,
    is_active       BOOLEAN      NOT NULL DEFAULT true,
    CONSTRAINT pk_account                PRIMARY KEY (account_id),
    CONSTRAINT uq_account_account_number UNIQUE (account_number),
    CONSTRAINT ck_account_account_type   CHECK (account_type IN ('CHEQUE', 'SAVINGS', 'CREDIT'))
);

-- ---------------------------------------------------------------------
-- Reference (lookup) tables
-- ---------------------------------------------------------------------
CREATE TABLE transaction_type (
    transaction_type_id SMALLINT    GENERATED ALWAYS AS IDENTITY,
    type_name           VARCHAR(30) NOT NULL,
    direction           CHAR(2)     NOT NULL,
    CONSTRAINT pk_transaction_type           PRIMARY KEY (transaction_type_id),
    CONSTRAINT uq_transaction_type_type_name UNIQUE (type_name),
    CONSTRAINT ck_transaction_type_direction CHECK (direction IN ('DR', 'CR'))
);

CREATE TABLE channel (
    channel_id   SMALLINT    GENERATED ALWAYS AS IDENTITY,
    channel_name VARCHAR(30) NOT NULL,
    CONSTRAINT pk_channel              PRIMARY KEY (channel_id),
    CONSTRAINT uq_channel_channel_name UNIQUE (channel_name)
);

CREATE TABLE location (
    location_id SMALLINT    GENERATED ALWAYS AS IDENTITY,
    city        VARCHAR(50) NOT NULL,
    province    VARCHAR(30) NOT NULL,
    CONSTRAINT pk_location      PRIMARY KEY (location_id),
    CONSTRAINT uq_location_city UNIQUE (city)
);

CREATE TABLE transaction_status (
    status_id   SMALLINT    GENERATED ALWAYS AS IDENTITY,
    status_name VARCHAR(20) NOT NULL,
    is_final    BOOLEAN     NOT NULL,
    CONSTRAINT pk_transaction_status             PRIMARY KEY (status_id),
    CONSTRAINT uq_transaction_status_status_name UNIQUE (status_name)
);

CREATE TABLE risk_level (
    risk_level_id SMALLINT    GENERATED ALWAYS AS IDENTITY,
    level_name    VARCHAR(10) NOT NULL,
    severity_rank SMALLINT    NOT NULL,
    CONSTRAINT pk_risk_level               PRIMARY KEY (risk_level_id),
    CONSTRAINT uq_risk_level_level_name    UNIQUE (level_name),
    CONSTRAINT uq_risk_level_severity_rank UNIQUE (severity_rank),
    CONSTRAINT ck_risk_level_severity_rank CHECK (severity_rank BETWEEN 1 AND 3)
);

-- ---------------------------------------------------------------------
-- Central fact table
-- ---------------------------------------------------------------------
CREATE TABLE bank_transaction (
    transaction_id      VARCHAR(10)   NOT NULL,            -- bank reference, e.g. SB100000
    account_id          BIGINT        NOT NULL,            -- FK to account in WA0103
    transaction_type_id SMALLINT      NOT NULL,            -- FK to transaction_type in WA0103
    channel_id          SMALLINT      NOT NULL,            -- FK to channel in WA0103
    location_id         SMALLINT      NOT NULL,            -- FK to location in WA0103
    status_id           SMALLINT      NOT NULL,            -- FK to transaction_status in WA0103
    risk_level_id       SMALLINT      NOT NULL,            -- FK to risk_level in WA0103
    transaction_date    TIMESTAMP     NOT NULL,
    amount_zar          NUMERIC(15,2) NOT NULL,
    CONSTRAINT pk_bank_transaction                PRIMARY KEY (transaction_id),
    CONSTRAINT ck_bank_transaction_id_format      CHECK (transaction_id ~ '^SB[0-9]{6,8}$'),
    CONSTRAINT ck_bank_transaction_amount_zar     CHECK (amount_zar > 0)
);

-- ---------------------------------------------------------------------
-- Fraud detection tables
-- ---------------------------------------------------------------------
CREATE TABLE fraud_rule (
    rule_id         SMALLINT      GENERATED ALWAYS AS IDENTITY,
    rule_code       VARCHAR(20)   NOT NULL,
    rule_name       VARCHAR(80)   NOT NULL,
    threshold_value NUMERIC(15,2),
    is_active       BOOLEAN       NOT NULL DEFAULT true,
    CONSTRAINT pk_fraud_rule           PRIMARY KEY (rule_id),
    CONSTRAINT uq_fraud_rule_rule_code UNIQUE (rule_code)
);

CREATE TABLE app_user (
    user_id   BIGINT       GENERATED ALWAYS AS IDENTITY,
    username  VARCHAR(40)  NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    role      VARCHAR(20)  NOT NULL,
    CONSTRAINT pk_app_user          PRIMARY KEY (user_id),
    CONSTRAINT uq_app_user_username UNIQUE (username),
    CONSTRAINT ck_app_user_role     CHECK (role IN ('FRAUD_ANALYST', 'OPS', 'ADMIN'))
);

CREATE TABLE fraud_alert (
    alert_id       BIGINT       GENERATED ALWAYS AS IDENTITY,
    transaction_id VARCHAR(10)  NOT NULL,                  -- FK to bank_transaction in WA0103
    assigned_to    BIGINT,                                 -- FK to app_user in WA0103
    alert_status   VARCHAR(25)  NOT NULL DEFAULT 'OPEN',   -- widened from 15 (E-07)
    raised_at      TIMESTAMP    NOT NULL DEFAULT now(),
    resolved_at    TIMESTAMP,
    CONSTRAINT pk_fraud_alert                PRIMARY KEY (alert_id),
    CONSTRAINT uq_fraud_alert_transaction_id UNIQUE (transaction_id),  -- one alert per transaction (M-05)
    CONSTRAINT ck_fraud_alert_status         CHECK (alert_status IN ('OPEN', 'INVESTIGATING', 'CLOSED_FRAUD', 'CLOSED_FALSE_POSITIVE')),
    CONSTRAINT ck_fraud_alert_resolved_after CHECK (resolved_at IS NULL OR resolved_at >= raised_at)
);

-- Junction table for the many-to-many between fraud_alert and fraud_rule (E-03)
CREATE TABLE fraud_alert_rule (
    alert_id       BIGINT        NOT NULL,                 -- FK to fraud_alert in WA0103
    rule_id        SMALLINT      NOT NULL,                 -- FK to fraud_rule in WA0103
    observed_value NUMERIC(15,2),
    CONSTRAINT pk_fraud_alert_rule PRIMARY KEY (alert_id, rule_id)
);

-- ---------------------------------------------------------------------
-- Security and audit
-- ---------------------------------------------------------------------
CREATE TABLE audit_log (
    audit_id    BIGINT       GENERATED ALWAYS AS IDENTITY,
    user_id     BIGINT,                                    -- FK to app_user in WA0103, NULL for system actions
    entity_name VARCHAR(40)  NOT NULL,
    entity_key  VARCHAR(40)  NOT NULL,
    action      VARCHAR(10)  NOT NULL,
    old_value   JSONB,
    new_value   JSONB,
    logged_at   TIMESTAMP    NOT NULL DEFAULT now(),       -- was DATETIME (E-04)
    CONSTRAINT pk_audit_log        PRIMARY KEY (audit_id),
    CONSTRAINT ck_audit_log_action CHECK (action IN ('INSERT', 'UPDATE', 'DELETE'))
);

-- ---------------------------------------------------------------------
-- Table comments (visible in DBeaver's table properties)
-- ---------------------------------------------------------------------
COMMENT ON TABLE customer           IS 'Standard Bank client who owns one or more accounts';
COMMENT ON TABLE account            IS 'Bank account held by one customer';
COMMENT ON TABLE transaction_type   IS 'Reference list of transaction types and their direction';
COMMENT ON TABLE channel            IS 'Reference list of transaction channels';
COMMENT ON TABLE location           IS 'Reference list of cities and provinces';
COMMENT ON TABLE transaction_status IS 'Reference list of processing statuses';
COMMENT ON TABLE risk_level         IS 'Reference list of fraud risk levels';
COMMENT ON TABLE bank_transaction   IS 'One financial transaction posted against an account';
COMMENT ON TABLE fraud_rule         IS 'Rule evaluated by the fraud detection engine';
COMMENT ON TABLE app_user           IS 'Staff user of the monitoring system';
COMMENT ON TABLE fraud_alert        IS 'Alert raised for a suspicious transaction';
COMMENT ON TABLE fraud_alert_rule   IS 'Junction table, rules broken by each alert';
COMMENT ON TABLE audit_log          IS 'Append-only record of every change';
