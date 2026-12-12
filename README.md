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
| Tests | JUnit Jupiter and Mockito (spring-boot-starter-test), MockMvc |
| Manual API calls | Bruno, collection in bruno/ |
| Version control | Git and GitHub, GitHub flow with pull request reviews |
| IDE | VS Code |
| Diagrams | draw.io |

## Quick start
Full instructions are in [SETUP.md](SETUP.md). Short version for a laptop that already has the tools.

```powershell
git clone https://github.com/jman3000c/wm03-transaction-service.git
cd wm03-transaction-service
# run src/main/resources/db/scripts 00 to 06 in DBeaver (see the README in that folder)
$env:DB_PASSWORD = "the wm03_app password"
$env:SPRING_PROFILES_ACTIVE = "local"
.\mvnw.cmd verify
.\mvnw.cmd spring-boot:run
```

Then send the Bruno request Health > Actuator health. The status should be UP.

## Project layout
| Path | Contents |
|---|---|
| src/main/java/za/co/mindworx/wm03 | Application code (features arrive in WA0103) |
| src/main/resources/application.yml | Configuration, no secrets |
| src/main/resources/db/scripts | Database scripts 00 to 06 for wm03_txn |
| src/test/java | Tests. EnvironmentSmokeTest needs the local database |
| bruno/wm03-transaction-service | Bruno collection and local environment |
| scripts/check-environment.ps1 | Prints tool versions for the WA0102 evidence |
| .github | Pull request and issue templates |
| .vscode | Shared VS Code settings, recommended extensions, launch configuration |

## Ways of working
Branching, commit messages and reviews are described in [CONTRIBUTING.md](CONTRIBUTING.md).
