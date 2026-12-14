## Summary

A NUL character (0x00) in transactionType, channel or city makes POST /api/v1/transactions return 500 INTERNAL_ERROR instead of a 400 or 422 validation error.

## Found by

Review of the application log after the TC-SEC-002 active scan in cycle 1. ZAP sent fuzzed values that contained 0x00. The response body was the safe 500 body, so ZAP raised no alert, but the log shows three unexpected errors.

## Environment

- wm03-transaction-service, main at 0a67fe1, profile local
- Database wm04_test on PostgreSQL 16, port 5434
- Log file logs/wm04-run-2026-12-14.log

## Steps to reproduce

1. Send POST http://localhost:8080/api/v1/transactions with a valid body
2. Put `\u0000` inside the city value, for example `"city": "Dur\u0000ban"`
3. Read the status and the application log

## Expected result

400 VALIDATION_FAILED naming the field, or 422 UNKNOWN_CITY. No ERROR line in the log.

## Actual result

500 INTERNAL_ERROR with the safe message. The log shows `DataIntegrityViolationException` with `ERROR: invalid byte sequence for encoding "UTF8": 0x00` from the reference lookups in TransactionValidator lines 89, 92 and 95. PostgreSQL text columns cannot hold 0x00, so the lookup fails before the validator can refuse the value.

## Severity and priority

- severity-medium. A client input causes a server error and a full stack trace in the log each time, which can be used to fill the log. No data is exposed and nothing is stored.
- priority-P3. Agreed with the mentor to defer to the backlog. It is listed as an open defect in the test summary report with a recommended fix, a `@Pattern` on the text fields of TransactionRequest that refuses control characters.

## Evidence

- Application log lines for the three requests, copied to Evidence/WA0103 Engage in Testing/WA0103.03 Defect Log
