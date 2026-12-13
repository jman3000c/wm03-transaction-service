# Environment setup guide

WM03 WE01 WA0102.04, MANDLA_JIANE. Version 1.1, 21 August 2026 (after the mentor dry run on 20 August 2026).
Follow the steps in order on a Windows laptop. Expected time is about 60 minutes on a clean machine.

## 1. Install the tools
| Tool | Version | Where | Check with |
|---|---|---|---|
| JDK | 21 (LTS) | Any JDK 21 build, for example Eclipse Temurin 21 | `java -version` and `javac -version` |
| Maven | 3.9 or later | maven.apache.org, add the bin folder to PATH | `mvn -v` |
| Git | 2.4x or later | git-scm.com | `git --version` |
| VS Code | Current | code.visualstudio.com | `code --version` |
| PostgreSQL | 16 | postgresql.org, install on port 5434 | DBeaver connection test |
| DBeaver | Community, current | dbeaver.io | Open the app |
| Bruno | Current | usebruno.com | Open the app |
| draw.io | Desktop or the VS Code extension | drawio.com | Open a .drawio file |

Set JAVA_HOME to the JDK 21 folder and put `%JAVA_HOME%\bin` first on PATH.
If other JDKs are installed (for example 11 or 17), `java -version` must still show 21.

PostgreSQL 16 uses port 5434 on this laptop because PostgreSQL 17 and 18 already use 5432 and 5433.

## 2. Configure Git once per laptop
```powershell
git config --global user.name  "Mandla Jiane"
git config --global user.email "<the email on your GitHub account>"
git config --global init.defaultBranch main
git config --global core.autocrlf false
git config --global pull.rebase true
```
`core.autocrlf false` lets the project's .gitattributes control line endings.

## 3. Get the code
```powershell
git clone https://github.com/jman3000c/wm03-transaction-service.git
cd wm03-transaction-service
code .
```
VS Code asks to install the recommended extensions (from .vscode/extensions.json). Choose Install.

| Extension | Why |
|---|---|
| Extension Pack for Java (vscjava.vscode-java-pack) | Java language support, debugger, Maven, test runner |
| Spring Boot Extension Pack (vmware.vscode-boot-dev-pack) | Spring Boot dashboard, application.yml help |
| EditorConfig (editorconfig.editorconfig) | Applies .editorconfig formatting |
| GitHub Pull Requests (github.vscode-pull-request-github) | Review and create pull requests inside VS Code |
| Draw.io Integration (hediet.vscode-drawio) | Edit the design diagrams in VS Code |

## 4. Check the tools
```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\check-environment.ps1
```
Every tool must show a version and port 5434 must show `open = True`.
The output file in scripts/output goes into the Evidence folder for WA0102.02.

## 5. Create the database
In DBeaver, connect to PostgreSQL 16 on localhost port 5434 as postgres and run the scripts in
`src/main/resources/db/scripts` in this order. Details are in the README in that folder.

1. `00_create_database.sql` while connected to the postgres database
2. Create a DBeaver connection to `wm03_txn` (localhost, port 5434) and use it for the rest
3. `01_create_tables.sql`
4. `02_add_foreign_keys.sql`
5. `03_seed_demo_data.sql`
6. `04_wm03_additions.sql`
7. `05_create_app_role.sql`, after replacing CHANGE_ME with your own password
8. `06_verify_database.sql`, every row must show PASS
9. `07_wm03_test_accounts.sql`, adds closed account 4199000001 for the Bruno ACCOUNT_INACTIVE request (WA0103)

Script 05 must run after 04, because it grants rights on the sequence that 04 creates (finding W-04).

## 6. Set the environment variables
The password is never written in a project file. Set it once for your Windows user, then restart VS Code
and any open terminals so they pick it up.
```powershell
[Environment]::SetEnvironmentVariable("DB_PASSWORD", "<the wm03_app password>", "User")
[Environment]::SetEnvironmentVariable("SPRING_PROFILES_ACTIVE", "local", "User")
```
DB_URL, DB_USERNAME and APP_PORT are optional. Without them the defaults in application.yml are used
(localhost port 5434, database wm03_txn, user wm03_app, application port 8080).

## 7. Add the Maven Wrapper (first set-up of the repository only)
The wrapper pins the Maven version so everyone builds the same way (mentor feedback W-02).
It is already committed, so a fresh clone can skip this step.
```powershell
mvn -N wrapper:wrapper
```

## 8. Build and test
```powershell
.\mvnw.cmd verify
```
Expected result is `BUILD SUCCESS` with 4 tests run in EnvironmentSmokeTest and 0 failures.
If it fails with `password authentication failed for user "wm03_app"`, DB_PASSWORD is missing or wrong in this
terminal. Repeat step 6 and open a new terminal (finding S-01).

## 9. Run the application and call it with Bruno
```powershell
.\mvnw.cmd spring-boot:run
```
Or press F5 in VS Code and choose `Wm03Application (local)`.
In Bruno, choose Open Collection, select the folder `bruno/wm03-transaction-service`, pick the `local`
environment and send `Health > Actuator health`. All three assertions must pass and the status must be UP.

## 10. Start working on a story
```powershell
git switch main
git pull
git switch -c feature/US-01-submit-transaction
```
Commit, push and open a pull request as described in CONTRIBUTING.md.

## Troubleshooting
| Symptom | Cause | Fix |
|---|---|---|
| `password authentication failed for user "wm03_app"` | DB_PASSWORD not set in this terminal, or different from the password in script 05 | Step 6, then a new terminal |
| `Connection to localhost:5434 refused` | PostgreSQL 16 service stopped | Start the postgresql-x64-16 service in Windows Services |
| `database "wm03_txn" does not exist` | Step 5 not done, or connected to PostgreSQL 17 on 5432 | Run script 00 on the port 5434 server |
| `permission denied for sequence bank_transaction_ref_seq` | Script 05 ran before script 04 | Run 04, then run 05 again |
| `release version 21 not supported` | Maven runs on an older JDK | Point JAVA_HOME at JDK 21 and open a new terminal |
| Health shows UP but no db component | local profile not active | Set SPRING_PROFILES_ACTIVE=local |
