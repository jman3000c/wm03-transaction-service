# Database scripts (wm03_txn)

Run in DBeaver, in this order, on PostgreSQL 16 (port 5434) as postgres.

| Step | Script | Connected to | What it does |
|---|---|---|---|
| 1 | 00_create_database.sql | postgres | Creates the wm03_txn database |
| 2 | 01_create_tables.sql | wm03_txn | 13 tables from ERD v1.3 (copied from WM02) |
| 3 | 02_add_foreign_keys.sql | wm03_txn | 12 foreign keys and their indexes (copied from WM02) |
| 4 | 03_seed_demo_data.sql | wm03_txn | Reference data and 12 demo transactions (copied from WM02) |
| 5 | 04_wm03_additions.sql | wm03_txn | Reference sequence and INTL_HIGH_RISK threshold (WA0101 Q-01, Q-04) |
| 6 | 05_create_app_role.sql | wm03_txn | Login wm03_app with least privilege. Replace CHANGE_ME first |
| 7 | 06_verify_database.sql | wm03_txn | 24 checks, every row must show PASS |
| 8 | 07_wm03_test_accounts.sql | wm03_txn | Adds closed account 4199000001 for the ACCOUNT_INACTIVE check (WA0103, US-03) |

Script 08_fraud_rule_maintenance.sql is not part of the build. It shows the fraud team how to
switch rules off and change thresholds (US-10).

Steps 2 to 8 are safe to run again. After step 2, run steps 3 to 8 again. Step 2 drops and recreates every table, so it deletes all data.
