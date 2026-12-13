# WM03 test plan (WA0104)

Version 1.1, MANDLA_JIANE. Version 1.0 was agreed on the kick-off call of 28 September 2026. Version 1.1 adds
the concurrency tests after the 2 October review.

## 1. Scope
The 16 user stories US-01 to US-16 and the non-functional requirements NFR-01 to NFR-08 of the WM03
transaction service, as merged in WA0103 (main 6789480). Authentication (Q-09), dashboards (Q-02) and the
email notifier (Q-10) stay out of scope.

## 2. Test levels

| Level | What it proves | Tool | Classes |
|---|---|---|---|
| Unit | Each rule, the engine and each service on its own, with mocks and a fixed clock | JUnit 5, Mockito, AssertJ | `fraud.*Test`, `service.*Test` |
| Web slice | Status codes, headers and the error body of every endpoint, service mocked | `@WebMvcTest`, MockMvc | `web.*ControllerTest` |
| Integration | HTTP to PostgreSQL 16 as wm03_app, rows checked with SQL, each test rolled back | `@SpringBootTest`, MockMvc, JdbcTemplate | `ApiIntegrationTest` |
| Concurrency | Two requests at the same moment, held together with a barrier | `@MockitoSpyBean`, CyclicBarrier | `ConcurrencyIntegrationTest` |
| Non-functional | NFR-01 timing over real HTTP, NFR-08 exposed endpoints | Java HttpClient, random port | `NonFunctionalIntegrationTest` |
| System | The running app from outside, as a channel system would use it | Bruno collection | `bruno/` |
| Exploratory | QA session with the mentor acting as tester | Bruno, DBeaver | Session notes, 14 October |

## 3. Environment
Laptop, Windows 11, Java 21, Maven wrapper, PostgreSQL 16 on port 5434, database wm03_txn, role wm03_app.
`DB_PASSWORD` is a user environment variable and never in Git (NFR-04). The tests use the same wm03_txn
database as the app, as agreed at kick-off.

- Integration tests run in a transaction that is rolled back.
- Concurrency and timing tests must commit. wm03_app has no DELETE grant, so they leave rows with dates in
  2022 and 2023, before the seed data, and close any alert they raise as CLOSED_FALSE_POSITIVE.

## 4. Entry and exit criteria

| | Criteria |
|---|---|
| Entry | WA0103 merged, `mvnw clean verify` green on main, Bruno collection 40 of 40 |
| Exit | All tests pass, JaCoCo at least 90% lines and 80% branches (the build fails below), every High and Medium bug fixed and retested, regression checklist signed off |

## 5. Defect process
1. Raise a GitHub issue from the Bug report template, label `bug` and one severity label.
2. Write a failing test that reproduces it and commit it as `test(BUG-0x) reproduce ...`.
3. Fix it in a separate commit `fix(BUG-0x) ...` on branch `fix/BUG-0x-short-name`.
4. Run the full build, then retest the bug from outside with Bruno (folder Regression).
5. Open a pull request that closes the issue. The mentor reviews it on Teams and it is merged.
6. Add the check to the regression checklist.

| Severity | Meaning |
|---|---|
| High | Fraud can be missed or data is wrong |
| Medium | A valid request is refused, or the audit trail does not match what happened |
| Low | Wrong status code for input no real client sends, no data harm |

## 6. Schedule

| Week | Dates | Work |
|---|---|---|
| 1 | 28 Sep to 2 Oct | Test set-up (Mockito agent, JaCoCo), unit tests, review 2 Oct |
| 2 | 5 Oct to 9 Oct | Web slice and integration tests, bugs BUG-01 to BUG-03 found and fixed, review 9 Oct |
| 3 | 12 Oct to 16 Oct | QA session 14 Oct (BUG-04), NFR tests, review 16 Oct |
| 4 | 19 Oct to 23 Oct | Regression run, test summary report, sign-off 23 Oct |

## 7. Roles
Mandla Jiane writes and runs the tests and fixes the bugs. The mentor reviews each pull request and acts as
QA tester in the session of 14 October.
