# Improvement Plan

Ordered so that each step can be tested by what came before it. Tests come first, because nothing
else can be verified without them. **All ten are done.** Finding numbers refer to [CURRENT_STATE.md](CURRENT_STATE.md).

| # | Task | Findings | Done when | Evidence |
|---|---|---|---|---|
| 1 | Repair the test suite and run it on a real database (Testcontainers) | M1 | Suite compiles and passes | `mvn verify`, [CI](.github/workflows/ci.yml) |
| 2 | Flyway baseline, Hibernate validates only | M3 | Empty and existing databases both start | `MigrationTest`, until the [move to PostgreSQL](docs/adr/0008-postgresql.md) replaced those migrations |
| 3 | Package by feature, boundaries enforced | — | ArchUnit passes | `ArchitectureTest` |
| 4 | DTOs, validation, uniform errors | C1 C2 H5 M6 M7 M8 M10 | No entity reaches JSON | `DataExposureTest`, `ApiContractTest` |
| 5 | **Appointment engine**: slots, locking, lifecycle, reschedule, history, time zone, time off | C3 C4 H1–H4 M4 M5 | Concurrent booking test yields exactly one winner | `ConcurrentBookingTest`, `BookingTest`, `AppointmentLifecycleTest`, `SlotCalculatorTest` |
| 6 | Identity: JWT config, token rotation, codes, throttling, roles, audit | C5–C7 H6–H12 | Role matrix and abuse tests pass | `SessionTest`, `PasswordTest`, `RegistrationTest`, `AdministrationTest` |
| 7 | Notifications: outbox, retry, providers | M9 | Provider outage loses no message | `NotificationDeliveryTest`, `TwilioSmsSenderTest` |
| 8 | Frontend aligned with the API | M6 M7 M11 | Build passes and main flows work in a browser | Checked with a one-off browser script; automated browser tests came with the [new frontend](docs/adr/0009-frontend.md) |
| 9 | Compose, health checks, CI, Terraform (never applied) | M2 | Compose stack is healthy; Terraform validates | CI smoke test; `terraform test` with a mocked provider |
| 10 | README, diagrams, API docs, ADRs, deployment guide | — | Setup works from the README | [README](README.md), [decisions](docs/adr) |

## Constraints

- No destructive schema changes; existing rows survive the upgrade.
- No microservices, message broker or cache without demonstrated need.
- AWS budget is 0 EUR: Terraform is written and validated, never applied.
- One Conventional Commit per tested task.

## Left for later

Next candidates: refresh token in an `HttpOnly` cookie, administration
of services and nurses, appointment reminders, automated browser tests, metrics.
