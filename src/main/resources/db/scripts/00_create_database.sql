-- =====================================================================
-- 00_create_database.sql   (WM03 WA0102.03, MANDLA_JIANE)
-- Creates the WM03 development database. WM02's wm02_fraud database is not touched (WA0101 Q-12).
-- Run in DBeaver as postgres on the PostgreSQL 16 server, port 5434, connected to the postgres database.
-- CREATE DATABASE cannot run inside a transaction, so run this statement on its own (Ctrl+Enter).
-- =====================================================================
CREATE DATABASE wm03_txn
    WITH ENCODING 'UTF8'
         TEMPLATE template0;

COMMENT ON DATABASE wm03_txn IS 'WM03 transaction service, SBSA fraud monitoring simulation';
