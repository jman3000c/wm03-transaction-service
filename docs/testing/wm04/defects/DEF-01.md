## Summary

API responses do not carry the X-Content-Type-Options header, so a browser may MIME-sniff a response body instead of trusting the declared content type.

## Found by

TC-SEC-001 passive scan in cycle 1, ZAP 2.17.1 rule 10021 (X-Content-Type-Options Header Missing). The active scan in TC-SEC-002 raised no further alert for it.

## Environment

- wm03-transaction-service, main at 0a67fe1, Java 21, Spring Boot 4.1.1, profile local
- Database wm04_test on PostgreSQL 16, port 5434, login wm03_app
- ZAP 2.17.1 proxy on port 8090, traffic from Bruno folders 01 TXN, 03 ALR, 04 ERR and 05 NFR

## Steps to reproduce

1. Start the application with scripts/wm04/Start-WM04App.ps1
2. Send GET http://localhost:8080/api/v1/transactions/SB999999
3. Look at the response headers

## Expected result

Every response, success or error, carries `X-Content-Type-Options: nosniff`.

## Actual result

The header is missing on 201, 200, 400 and 404 responses and on /actuator/health. ZAP lists 5 instances. Bruno folder 08 RET Retest DEF-01 fails 5 of 5 on this build.

## Severity and priority

- severity-low. The API returns JSON only and no data is exposed, so the risk is low.
- priority-P2. It is a configuration gap under OWASP Top 10 2025 A02 (Security Misconfiguration, CWE-693) with a one-class fix, so it should be closed before test sign-off.

## Evidence

- Evidence/WA0103 Engage in Testing/WA0103.02 Non-Functional Testing/ZAP Results/MANDLA_JIANE_SE_WE01_WA0103.02_ZAP_Scan_Report.html
- Screenshot MANDLA_JIANE_SE_WE01_WA0103.02_ZAP_Alert_X-Content-Type-Options.png

## Retest

Bruno folder 08 RET Retest DEF-01 (5 requests), then regression of folders 01 to 06 and the unit and web tests.
