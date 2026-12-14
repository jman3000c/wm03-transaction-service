## Summary

While PostgreSQL is down, /actuator/health returns component details, including the Spring exception class name and the full folder path of the application on the server.

## Found by

Manual run of TC-ERR-003 in cycle 1. The health check sent while the database was stopped returned 503 with a details block.

## Environment

- wm03-transaction-service, main at 0a67fe1, profile local
- Database wm04_test on PostgreSQL 16, port 5434, service stopped for TC-ERR-003

## Steps to reproduce

1. Stop the PostgreSQL 16 service
2. Send GET http://localhost:8080/actuator/health
3. Read the response body

## Expected result

Health reports DOWN with no class names or server paths (TC-SEC-004, no error disclosure).

## Actual result

503 with `components.db.details.error` naming `org.springframework.jdbc.CannotGetJdbcConnectionException` and `components.diskSpace.details.path` showing the application folder.

## Cause found during triage

application.yml sets `management.endpoint.health.show-details: never`. application-local.yml overrides it with `always` so the database component can be seen on a developer laptop (WM03 mentor decision W-03). A build started without the local profile does not show the details.

## Severity and priority

- severity-low, priority-P3. Proposed for triage, possibly works as designed.

## Evidence

- Screenshot MANDLA_JIANE_SE_WE01_WA0103.01_MAN_12_Bruno_Health_While_Database_Down.png
