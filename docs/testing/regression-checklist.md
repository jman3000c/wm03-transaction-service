# WM03 regression checklist

Run before every merge to main from WA0104 on, and in full before sign-off. Result of the sign-off run on
23 October 2026 in the last column.

## Automated

| No. | Check | How | Expected | 23 Oct |
|---|---|---|---|---|
| A1 | Full build | `.\mvnw.cmd clean verify` | BUILD SUCCESS, 139 tests, 0 failures | Pass |
| A2 | Coverage gate | Same run, JaCoCo check | All coverage checks met (90% lines, 80% branches) | Pass, 93.8% and 84.0% |
| A3 | No Mockito self-attach warning | Search the A1 output for `self-attaching` | Not found (R-12) | Pass |
| A4 | Bruno collection | Bruno, run collection, app running | 44 of 44 requests, all assertions pass | Pass |
| A5 | Bug retest | Bruno folder Regression, app running | 4 of 4 requests pass | Pass |

## Manual

| No. | Check | How | Expected | 23 Oct |
|---|---|---|---|---|
| M1 | Health | `GET /actuator/health` | UP with db UP (local profile) | Pass |
| M2 | Only health exposed | `GET /actuator/env` | 404 | Pass |
| M3 | No password in Git | `git grep -i localdev` and `git grep -i password` in src | Only `${DB_PASSWORD}` and script 05 `CHANGE_ME` | Pass |
| M4 | Clean transaction | Bruno Transactions 01 | 201, Success, Low, Location header | Pass |
| M5 | Fraud alert | Bruno Fraud rules, high amount | 201, Flagged, OPEN alert, FRAUD ALERT line in the app log | Pass |
| M6 | Audit trail | DBeaver `SELECT * FROM audit_log ORDER BY audit_id DESC` | INSERT for the new transaction and alert, UPDATE for each alert change | Pass |
| M7 | Error body | Bruno Errors folder | Same ApiError shape, no stack trace or SQL | Pass |
| M8 | Whitespace | POST with `"city":"Durban "` | 201, city Durban (BUG-04) | Pass |
| M9 | Paging limit | `?page=2147483647` | 400 VALIDATION_FAILED (BUG-02) | Pass |
| M10 | Alert close twice | Close one alert, then close it again | 200, then 422 ALERT_ALREADY_CLOSED | Pass |
