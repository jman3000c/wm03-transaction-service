## What
WM04 WA0102 test design for the transaction service.

- 173 Bruno requests in bruno/wm03-transaction-service/WM04 for 89 test cases (TC-TXN, TC-FRD, TC-ALR, TC-ERR, TC-NFR, TC-SEC)
- wm04_test database scripts 00 to 07 in src/main/resources/db/scripts/wm04
- JMeter plans for TC-NFR-001 and TC-PERF-001 to TC-PERF-003 in jmeter
- Start-WM04App.ps1 and Setup-WM04GitHub.ps1 in scripts/wm04
- Test case specification and data preparation sheet in docs/testing/wm04

## Why
Test plan WM04-TP-01 v1.1, RTM v1.1. Reviewed on the Teams calls of 25 Sep, 09 Oct and 23 Oct 2026.

## Checks
- wm04_test readiness check 22 of 22 PASS
- Dry run of folder 05 on wm04_test passed
- No application code changed
