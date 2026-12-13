# wm03-transaction-service

Work Module 03 (Software Development) project for MANDLA_JIANE, Mindworx Occupational Certificate Software Engineer (SAQA 119458).
Scenario is SBSA SE Simulation Project 1, Real-Time Transaction Processing and Fraud Monitoring System, development phase.

The service receives transactions over REST, checks each one against the fraud rules in the database in the same request,
raises alerts for suspicious transactions and keeps an audit trail. Design baseline is WA0101 (architecture v1.1,
class diagram v1.0, user stories US-01 to US-16).

## Stack
| Area | Tool |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1 (Web MVC, Data JPA, Validation, Actuator) |
| Build | Maven, through the Maven Wrapper (mvnw) |
| Database | PostgreSQL 16 on port 5434, database wm03_txn, managed in DBeaver |
| Tests | JUnit Jupiter and Mockito (spring-boot-starter-test), MockMvc, JaCoCo coverage |
| Manual API calls | Bruno, collection in bruno/ |
| Version control | Git and GitHub, GitHub flow with pull request reviews |
| IDE | VS Code |
| Diagrams | draw.io |

## Quick start
Full instructions are in [SETUP.md](SETUP.md). Short version for a laptop that already has the tools.

```powershell
git clone https://github.com/jman3000c/wm03-transaction-service.git
cd wm03-transaction-service
# run src/main/resources/db/scripts 00 to 07 in DBeaver (see the README in that folder)
$env:DB_PASSWORD = "the wm03_app password"
$env:SPRING_PROFILES_ACTIVE = "local"
.\mvnw.cmd verify
.\mvnw.cmd spring-boot:run
```

Then send the Bruno request Health > Actuator health. The status should be UP.
To check every feature, run the whole Bruno collection (Transactions, Fraud rules, Alerts, Errors).

## Project layout
| Path | Contents |
|---|---|
| src/main/java/za/co/mindworx/wm03/web | REST controllers, request and response records, GlobalExceptionHandler |
| src/main/java/za/co/mindworx/wm03/service | TransactionService, TransactionValidator, AlertService, AuditService, error codes |
| src/main/java/za/co/mindworx/wm03/fraud | FraudDetectionEngine and one FraudRuleCheck class per fraud_rule row |
| src/main/java/za/co/mindworx/wm03/domain | JPA entities for the ERD v1.3 tables |
| src/main/java/za/co/mindworx/wm03/repository | Spring Data JPA repositories |
| src/main/java/za/co/mindworx/wm03/config | Clock bean and the fraud time windows |
| src/main/resources/application.yml | Configuration, no secrets |
| src/main/resources/db/scripts | Database scripts 00 to 07 for wm03_txn, 08 for rule maintenance |
| src/test/java | Tests. EnvironmentSmokeTest needs the local database |
| bruno/wm03-transaction-service | Bruno collection and local environment |
| scripts/check-environment.ps1 | Prints tool versions for the WA0102 evidence |
| .github | Pull request and issue templates |
| .vscode | Shared VS Code settings, recommended extensions, launch configuration |

## API
All endpoints are under `/api/v1` and use JSON. There is no login in WM03 (WA0101 Q-09).

| Method and path | Story | Success | Purpose |
|---|---|---|---|
| POST /api/v1/transactions | US-01 to US-03, US-06 to US-11, US-15 | 201 | Submit a transaction. The server assigns the SB reference, runs the fraud rules and raises an alert when a rule breaks |
| GET /api/v1/transactions/{reference} | US-04 | 200 | One transaction with its alert, if any |
| GET /api/v1/accounts/{accountNumber}/transactions?page=0&size=20 | US-05 | 200 | Transactions of an account, newest first, size capped at 100 |
| GET /api/v1/alerts?status=OPEN | US-12 | 200 | Alert queue, oldest first, at most 100 |
| PATCH /api/v1/alerts/{id}/assign | US-13 | 200 | Body `{"username": "analyst.one"}`, moves the alert to INVESTIGATING |
| PATCH /api/v1/alerts/{id}/close | US-14 | 200 | Body `{"outcome": "CLOSED_FRAUD"}` or `CLOSED_FALSE_POSITIVE` |
| GET /actuator/health | NFR-08 | 200 | Application and database status |

Example request body for POST /api/v1/transactions:

```json
{
  "accountNumber": "4163100814",
  "transactionType": "EFT Payment",
  "channel": "Mobile App",
  "city": "Durban",
  "transactionDate": "2026-08-24T10:15:00",
  "amountZar": 1500.50
}
```

### Fraud rules
| Rule | Breaks when | Observed value |
|---|---|---|
| VEL_LIMIT | More than threshold_value (5) transactions on the account in the last 10 minutes, the new one included | The count |
| LOC_MISMATCH | The account's previous transaction in the last 60 minutes was in another city | Minutes since that transaction |
| HIGH_AMOUNT | Amount above threshold_value (R25 000) | The amount |
| INTL_HIGH_RISK | International Payment above threshold_value (R10 000) | The amount |

No breach gives status Success and risk Low, one breach Flagged and Medium, two or more Flagged and High.
Thresholds and on or off switches live in the fraud_rule table, time windows in application.yml (`fraud.*`).

### Errors
Every error has the same body: `timestamp`, `status`, `code`, `message` and `fieldErrors`. No stack traces or class names.

| Status | Codes |
|---|---|
| 400 | VALIDATION_FAILED (every failed field listed), MALFORMED_REQUEST |
| 404 | TRANSACTION_NOT_FOUND, ACCOUNT_NOT_FOUND, ALERT_NOT_FOUND, USER_NOT_FOUND, NOT_FOUND |
| 405 | METHOD_NOT_ALLOWED |
| 415 | UNSUPPORTED_MEDIA_TYPE |
| 422 | UNKNOWN_ACCOUNT, ACCOUNT_INACTIVE, UNKNOWN_TRANSACTION_TYPE, UNKNOWN_CHANNEL, UNKNOWN_CITY, INVALID_TYPE_CHANNEL, FUTURE_DATE, USER_NOT_ANALYST, ALERT_ALREADY_CLOSED |
| 500 | INTERNAL_ERROR, details in the application log only |

## Testing
`.\mvnw.cmd clean verify` runs all 139 tests against the local database and fails below 90% line or 80%
branch coverage. The coverage report is `target/site/jacoco/index.html`.

| Document | Content |
|---|---|
| [docs/testing/test-plan.md](docs/testing/test-plan.md) | Test levels, environment, defect process, schedule |
| [docs/testing/bug-log.md](docs/testing/bug-log.md) | BUG-01 to BUG-04, root cause, fix and retest |
| [docs/testing/regression-checklist.md](docs/testing/regression-checklist.md) | Checks to run before every merge |
| [docs/testing/test-summary-report.md](docs/testing/test-summary-report.md) | Results of WA0104 |

`ConcurrencyIntegrationTest` and `NonFunctionalIntegrationTest` commit rows dated 2022 and 2023, because
wm03_app has no DELETE grant. Alerts they raise are closed as false positives.

## Ways of working
Branching, commit messages and reviews are described in [CONTRIBUTING.md](CONTRIBUTING.md).
