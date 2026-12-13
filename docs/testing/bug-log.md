# WM03 bug log (WA0104)

Each bug has a GitHub issue, a failing test commit, a fix commit and a retest. Issue numbers are on the
issues themselves.

| ID | Found | By | Severity | Summary | Root cause | Fix | Test that reproduces it | Retest |
|---|---|---|---|---|---|---|---|---|
| BUG-01 | 6 Oct | Mandla, concurrency probe | High | Two transactions on one account at the same moment can both pass VEL_LIMIT | Each request counts committed rows only, the other request is not committed yet (R-06) | `pg_advisory_xact_lock` on the account id before the rules run | `ConcurrencyIntegrationTest.velocityCountsAConcurrentTransaction` | Test green on every run after the fix, red on every run before |
| BUG-02 | 7 Oct | Mandla, boundary probe | Low | `page=2147483647` returns 500 | Spring Data refuses an offset past Integer.MAX_VALUE | `@Max(1000000)` on page, 400 VALIDATION_FAILED | `ApiIntegrationTest.hugePageNumberIsRefused` | Bruno Regression 01, 400 naming page |
| BUG-03 | 8 Oct | Mandla, concurrency probe | Medium | Two closes of one alert both return 200, two audit UPDATE rows | Both read the alert as OPEN before either commits | Row lock on fraud_alert with `lockByAlertId` | `ConcurrencyIntegrationTest.concurrentCloseHasOneWinner` | Test green on every run after the fix, red on every run before |
| BUG-04 | 14 Oct | Mentor, QA session | Medium | City `"Durban "` gives 422 UNKNOWN_CITY, account `" 4163100814"` gives 400 | Values were used as sent | Compact constructor strips the text fields | `ApiIntegrationTest.surroundingSpacesAreIgnored` | Bruno Regression 02 and 03, 201 with city Durban |

## Raised and not a defect

| ID | Found | By | Summary | Decision |
|---|---|---|---|---|
| QA-02 | 14 Oct | Mentor, QA session | `GET /transactions/sb200000` (lowercase) returns 404 | Not a defect. References are made by the server as SB plus the sequence number (WA0101 Q-01) and are matched exactly. Issue closed as not planned |

## Found while fixing
The first BUG-03 fix put `@Lock` on `findWithDetailsByAlertId`. `ApiIntegrationTest.alertLifeCycle` then
failed with 500. The log showed `UnsupportedLockAttemptException`, Hibernate tried to lock the joined
`@Immutable` lookup entities that were already in the session. The fix locks the alert row on its own first.
It never reached main.
