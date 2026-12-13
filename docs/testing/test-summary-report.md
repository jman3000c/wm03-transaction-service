# WM03 test summary report (WA0104)

MANDLA_JIANE, 23 October 2026. Covers the WA0104 work from 28 September to 23 October 2026.

## 1. Result
All 139 tests pass on PostgreSQL 16. JaCoCo shows 93.8% line and 84.0% branch coverage, and the build now
fails below 90% and 80%. Four bugs were found, fixed and retested. One item raised in the QA session was not a
defect. The three items deferred from WA0103 (R-06, R-11, R-12) are closed.

## 2. Tests by level

| Level | Classes | Tests |
|---|---|---|
| Unit, fraud rules and engine | 7 | 39 |
| Unit, services | 4 | 65 |
| Web slice | 2 | 18 |
| Integration, rolled back | 1 | 9 |
| Concurrency | 1 | 2 |
| Non-functional | 1 | 2 |
| Environment smoke | 1 | 4 |
| Total | 17 | 139 |

The validator has 48 tests because all 40 type and channel pairs are checked against the Q-07 allow-list.

## 3. Coverage by package

| Package | Lines | Branches |
|---|---|---|
| fraud | 100% | 100% |
| service | 97.5% | 100% |
| web | 100% | 75% |
| web.dto | 100% | 87.5% |
| config | 100% | none |
| domain | 82.4% | 25% |

The domain package is lower because Hibernate needs constructors and getters that the tests do not call
directly. The web branches not covered are three rare error paths in `GlobalExceptionHandler`, a JSON error
with an empty field path, an array index in a field path and a type mismatch with no known type.

## 4. Bugs
See [bug-log.md](bug-log.md).

| Severity | Found | Fixed | Open |
|---|---|---|---|
| High | 1 | 1 | 0 |
| Medium | 2 | 2 | 0 |
| Low | 1 | 1 | 0 |

## 5. Non-functional requirements

| NFR | Result |
|---|---|
| NFR-01 under 500 ms | 50 warm POSTs over HTTP on the laptop, p95 47 ms, max 64 ms, mean 23.1 ms. First request after start 118 ms, logged but not counted (R-11, agreed 16 Oct) |
| NFR-03 rule and service tests | Every rule and service class has a test class with pass, fail and boundary cases |
| NFR-04 no password in Git | Checked in M3 |
| NFR-05 least privilege | `EnvironmentSmokeTest` asserts current_user is wm03_app. The new row lock works with the existing column UPDATE grant |
| NFR-08 health only | `NonFunctionalIntegrationTest` checks five other Actuator URLs return 404 |

## 6. Items carried from WA0103

| ID | Item | Closed by |
|---|---|---|
| R-06 | Velocity race | BUG-01 |
| R-11 | Cold start 645 ms | NFR-01 measured warm, cold start recorded |
| R-12 | Mockito self-attach warning | Mockito loaded as a Java agent in Surefire |

## 7. Known limits
- The concurrency and timing tests leave rows in wm03_txn because wm03_app cannot delete. They use dates in
  2022 and 2023 so the seed data and Bruno runs are not affected.
- The advisory lock serialises transactions on the same account only. Load across many accounts was not tested,
  it is outside the WM03 scope.
