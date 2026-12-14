-- =====================================================================
-- 00_create_wm04_test.sql   (WM04 WA0102.03, MANDLA_JIANE)
-- Creates the separate WM04 test database wm04_test (WA0101 C-02).
-- Run in DBeaver on the postgres connection, PostgreSQL 16 on port 5434, as postgres.
-- =====================================================================

CREATE DATABASE wm04_test
    WITH ENCODING 'UTF8'
         TEMPLATE template0;

COMMENT ON DATABASE wm04_test IS 'WM04 software testing, copy of the WM03 schema with test data';
