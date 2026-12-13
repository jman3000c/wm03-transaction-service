-- =====================================================================
-- 02_add_foreign_keys.sql   (WM03 WA0102.03, MANDLA_JIANE)
-- Copied from WM02 SE0102 (02_Add_Foreign_Keys.sql) without changes to the schema.
-- Only the target database name changed from wm02_fraud to wm03_txn (WA0101 Q-12).
-- Run in DBeaver on the wm03_txn connection, PostgreSQL 16 on port 5434, as postgres.
-- The original WM02 header follows.
-- =====================================================================

-- =====================================================================
-- MANDLA_JIANE_SE_WE01_WA0103.03_Alter_Add_Foreign_Keys.sql
-- WM02 WE01 WA0103 Create cardinality (relationship) between tables
-- Scenario  SBSA Real-Time Transaction Processing and Fraud Monitoring
-- Model     ERD v1.2 (WA0102.05), annotated as ERD v1.3 (WA0103.05)
-- Target    PostgreSQL, database wm03_txn (run after 01_create_tables.sql)
-- Version   1.0 (fixes E-01 to E-04 from draft v0.1)
--
-- What this script does
--   1. Adds the 12 FOREIGN KEY constraints with ALTER TABLE.
--   2. Gives every foreign key a deliberate ON DELETE rule (draft left 11 on the default NO ACTION, E-04).
--   3. Indexes the foreign key columns (PostgreSQL does not do this itself).
-- The whole script runs in one transaction, so it applies completely or not at all.
-- It drops and re-adds its own constraints and indexes, so it is safe to run again (E-01).
-- =====================================================================

BEGIN;

-- ---------------------------------------------------------------------
-- Remove anything this script created on a previous run
-- ---------------------------------------------------------------------
ALTER TABLE account          DROP CONSTRAINT IF EXISTS fk_account_customer;
ALTER TABLE bank_transaction DROP CONSTRAINT IF EXISTS fk_bank_transaction_account;
ALTER TABLE bank_transaction DROP CONSTRAINT IF EXISTS fk_bank_transaction_type;
ALTER TABLE bank_transaction DROP CONSTRAINT IF EXISTS fk_bank_transaction_channel;
ALTER TABLE bank_transaction DROP CONSTRAINT IF EXISTS fk_bank_transaction_location;
ALTER TABLE bank_transaction DROP CONSTRAINT IF EXISTS fk_bank_transaction_status;
ALTER TABLE bank_transaction DROP CONSTRAINT IF EXISTS fk_bank_transaction_risk_level;
ALTER TABLE fraud_alert      DROP CONSTRAINT IF EXISTS fk_fraud_alert_transaction;
ALTER TABLE fraud_alert      DROP CONSTRAINT IF EXISTS fk_fraud_alert_assigned_to;
ALTER TABLE fraud_alert_rule DROP CONSTRAINT IF EXISTS fk_fraud_alert_rule_alert;
ALTER TABLE fraud_alert_rule DROP CONSTRAINT IF EXISTS fk_fraud_alert_rule_rule;
ALTER TABLE audit_log        DROP CONSTRAINT IF EXISTS fk_audit_log_user;

-- ---------------------------------------------------------------------
-- One-to-many, customer owns accounts
--   customer 1 ---- 1..* account. Banking records are never deleted, so RESTRICT.
-- ---------------------------------------------------------------------
ALTER TABLE account ADD CONSTRAINT fk_account_customer
    FOREIGN KEY (customer_id) REFERENCES customer (customer_id)
    ON DELETE RESTRICT;

-- ---------------------------------------------------------------------
-- One-to-many, account and reference tables classify each transaction
--   parent 1 ---- 0..* bank_transaction. RESTRICT keeps the transaction history intact.
-- ---------------------------------------------------------------------
ALTER TABLE bank_transaction ADD CONSTRAINT fk_bank_transaction_account
    FOREIGN KEY (account_id) REFERENCES account (account_id)
    ON DELETE RESTRICT;
ALTER TABLE bank_transaction ADD CONSTRAINT fk_bank_transaction_type
    FOREIGN KEY (transaction_type_id) REFERENCES transaction_type (transaction_type_id)
    ON DELETE RESTRICT;
ALTER TABLE bank_transaction ADD CONSTRAINT fk_bank_transaction_channel
    FOREIGN KEY (channel_id) REFERENCES channel (channel_id)
    ON DELETE RESTRICT;
ALTER TABLE bank_transaction ADD CONSTRAINT fk_bank_transaction_location
    FOREIGN KEY (location_id) REFERENCES location (location_id)
    ON DELETE RESTRICT;
ALTER TABLE bank_transaction ADD CONSTRAINT fk_bank_transaction_status
    FOREIGN KEY (status_id) REFERENCES transaction_status (status_id)
    ON DELETE RESTRICT;
ALTER TABLE bank_transaction ADD CONSTRAINT fk_bank_transaction_risk_level
    FOREIGN KEY (risk_level_id) REFERENCES risk_level (risk_level_id)
    ON DELETE RESTRICT;

-- ---------------------------------------------------------------------
-- One-to-zero-or-one, a transaction raises at most one alert
--   bank_transaction 1 ---- 0..1 fraud_alert (UNIQUE uq_fraud_alert_transaction_id from WA0102)
--   RESTRICT, not SET NULL. transaction_id is NOT NULL, so SET NULL could never work (E-02).
-- ---------------------------------------------------------------------
ALTER TABLE fraud_alert ADD CONSTRAINT fk_fraud_alert_transaction
    FOREIGN KEY (transaction_id) REFERENCES bank_transaction (transaction_id)
    ON DELETE RESTRICT;

-- Optional one-to-many, an analyst works alerts
--   app_user 0..1 ---- 0..* fraud_alert. If an analyst is removed, the alert goes back to the unassigned queue.
ALTER TABLE fraud_alert ADD CONSTRAINT fk_fraud_alert_assigned_to
    FOREIGN KEY (assigned_to) REFERENCES app_user (user_id)
    ON DELETE SET NULL;

-- ---------------------------------------------------------------------
-- Many-to-many, fraud_alert and fraud_rule through the junction table fraud_alert_rule
--   fraud_alert 1 ---- 1..* fraud_alert_rule 0..* ---- 1 fraud_rule
--   Junction rows belong to their alert, so deleting an alert CASCADEs to them.
--   Rules are switched off with is_active, never deleted while in use, so RESTRICT.
-- ---------------------------------------------------------------------
ALTER TABLE fraud_alert_rule ADD CONSTRAINT fk_fraud_alert_rule_alert
    FOREIGN KEY (alert_id) REFERENCES fraud_alert (alert_id)
    ON DELETE CASCADE;
ALTER TABLE fraud_alert_rule ADD CONSTRAINT fk_fraud_alert_rule_rule
    FOREIGN KEY (rule_id) REFERENCES fraud_rule (rule_id)
    ON DELETE RESTRICT;

-- ---------------------------------------------------------------------
-- Optional one-to-many, users make audited changes
--   app_user 0..1 ---- 0..* audit_log. NULL user_id = system action.
--   RESTRICT, the audit trail must never lose who made a change.
-- ---------------------------------------------------------------------
ALTER TABLE audit_log ADD CONSTRAINT fk_audit_log_user
    FOREIGN KEY (user_id) REFERENCES app_user (user_id)
    ON DELETE RESTRICT;

-- ---------------------------------------------------------------------
-- Indexes on foreign key columns (E-03, mentor action from WA0102)
--   Not needed where a PRIMARY KEY or UNIQUE index already starts with the column
--   (fraud_alert.transaction_id, fraud_alert_rule.alert_id).
-- ---------------------------------------------------------------------
DROP INDEX IF EXISTS idx_account_customer_id;
DROP INDEX IF EXISTS idx_bank_transaction_account_date;
DROP INDEX IF EXISTS idx_bank_transaction_type_id;
DROP INDEX IF EXISTS idx_bank_transaction_channel_id;
DROP INDEX IF EXISTS idx_bank_transaction_location_id;
DROP INDEX IF EXISTS idx_bank_transaction_status_id;
DROP INDEX IF EXISTS idx_bank_transaction_risk_level_id;
DROP INDEX IF EXISTS idx_fraud_alert_assigned_to;
DROP INDEX IF EXISTS idx_fraud_alert_rule_rule_id;
DROP INDEX IF EXISTS idx_audit_log_user_id;

CREATE INDEX idx_account_customer_id            ON account (customer_id);
CREATE INDEX idx_bank_transaction_account_date  ON bank_transaction (account_id, transaction_date);  -- also serves velocity checks per account
CREATE INDEX idx_bank_transaction_type_id       ON bank_transaction (transaction_type_id);
CREATE INDEX idx_bank_transaction_channel_id    ON bank_transaction (channel_id);
CREATE INDEX idx_bank_transaction_location_id   ON bank_transaction (location_id);
CREATE INDEX idx_bank_transaction_status_id     ON bank_transaction (status_id);
CREATE INDEX idx_bank_transaction_risk_level_id ON bank_transaction (risk_level_id);
CREATE INDEX idx_fraud_alert_assigned_to        ON fraud_alert (assigned_to);
CREATE INDEX idx_fraud_alert_rule_rule_id       ON fraud_alert_rule (rule_id);
CREATE INDEX idx_audit_log_user_id              ON audit_log (user_id);

COMMIT;
