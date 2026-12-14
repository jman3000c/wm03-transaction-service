# WM04 software testing (MANDLA_JIANE)

Test design for WM04 WE01, written in WA0102 against test plan WM04-TP-01 v1.1.

| Item | Where |
|---|---|
| Test cases and expected results | test-case-specification.md, test-cases.csv (89 test cases) |
| Data preparation sheet | data-preparation-sheet.md |
| Bruno test cases | bruno/wm03-transaction-service/WM04, folders 01 to 07 (173 requests) |
| Test database scripts | src/main/resources/db/scripts/wm04, scripts 00 to 07 |
| JMeter plans | jmeter |
| Start the app on wm04_test | scripts/wm04/Start-WM04App.ps1 |

## Build wm04_test (DBeaver, PostgreSQL 16 port 5434, as postgres)
1. On the postgres connection run wm04/00_create_wm04_test.sql.
2. On a new wm04_test connection run WM03 scripts 01, 02, 03 and 04.
3. Run wm04/01_grant_wm03_app.sql, then WM03 script 07.
4. Run wm04/02_load_history.sql and wm04/03_test_data.sql.
5. Run wm04/04_verify_wm04_test.sql. All 22 rows must show PASS.

To reset before a cycle repeat steps 2 to 5. WM03 script 01 drops every table.

## Run
Start the app with scripts/wm04/Start-WM04App.ps1, then run folders 01 to 06 of WM04 in the Bruno runner.
Folder 07 needs the SQL step or the PostgreSQL stop named in each request first.
