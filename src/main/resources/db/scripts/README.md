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

Steps 2 to 7 are safe to run again. Step 2 drops and recreates every table, so it deletes all data.
