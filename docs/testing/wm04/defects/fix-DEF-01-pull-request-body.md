## What

Fix for DEF-01 (issue #ISSUE). Every response now carries `X-Content-Type-Options: nosniff`.

- SecurityHeadersFilter in the web package sets the header before the rest of the filter chain, so success responses, error bodies from GlobalExceptionHandler, framework 404s and /actuator/health all carry it
- TransactionControllerTest has a new test for 200, 404 and 400 responses
- Bruno folder 08 RET Retest DEF-01 checks the header on five live responses

## Why

ZAP rule 10021 in TC-SEC-001, OWASP Top 10 2025 A02, CWE-693.

## Checks

- `mvnw test` passes with the new test
- Bruno 08 RET fails 5 of 5 before the fix and passes 5 of 5 after it
- No change to the API contract, the database or the fraud rules

Refs #ISSUE. The issue stays open until the retest and regression pass, then it is closed by hand.
