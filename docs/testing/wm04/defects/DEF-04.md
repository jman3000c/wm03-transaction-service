## Summary

The API returns dates in three different formats, so a client has to parse each date field in its own way.

## Found by

TC-USA-003 (API usability checklist item U8, dates in one format) in cycle 1, from the saved response bodies of TC-TXN-001, TC-ALR-007 and TC-ERR-001 step 1.

## Environment

- wm03-transaction-service, main at f8ecb56, profile local
- Database wm04_test on PostgreSQL 16, port 5434

## Steps to reproduce

1. Send TC-TXN-001 (POST /api/v1/transactions) and read transactionDate
2. Send TC-ALR-007 (GET /api/v1/alerts?status=OPEN) and read raisedAt
3. Send TC-ERR-001 step 1 (POST with amountZar 0) and read timestamp

## Expected result

Every date in every response uses one ISO 8601 format with the time zone offset, for example `2026-03-03T12:48:00+02:00`.

## Actual result

- transactionDate `2026-03-03T12:48:00`, whole seconds and no offset
- raisedAt `2026-12-14T07:58:27.504884`, microseconds and no offset
- timestamp `2026-12-14T15:37:11.593+02:00`, milliseconds with the offset

A client cannot tell which time zone transactionDate and raisedAt are in.

## Severity and priority

- severity-low. No wrong result is returned, but clients must handle three formats and guess the time zone of two of them.
- priority-P3. Agreed with the mentor to defer to the backlog. The recommended fix is to return OffsetDateTime (or one Jackson date format with offset) for every date and document it in the API contract.

## Evidence

- Response body screenshots in Evidence/WA0103 Engage in Testing/WA0103.02 Non-Functional Testing/Screenshots (Bruno_Usability_TXN-001_Body, ALR-007_Body, ERR-001_Body)
