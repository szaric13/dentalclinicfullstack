# Improvement Plan

Ordered so that each step can be tested by what came before it. Tests come first, because nothing
else can be verified without them. Finding numbers refer to [CURRENT_STATE.md](CURRENT_STATE.md).

| # | Task | Findings | Done when |
|---|---|---|---|
| 1 | Repair the test suite and run it on real MySQL (Testcontainers) | M1 | Suite compiles and passes |
| 2 | Flyway baseline, Hibernate validates only | M3 | Empty and existing databases both start |
| 3 | Package by feature, boundaries enforced | — | ArchUnit passes |
| 4 | DTOs, validation, uniform errors | C1 C2 H5 M6 M7 M8 M10 | No entity reaches JSON |
| 5 | **Appointment engine**: slots, locking, lifecycle, reschedule, history, time zone, time off | C3 C4 H1–H4 M4 M5 | Concurrent booking test yields exactly one winner |
| 6 | Identity: JWT config, token rotation, codes, throttling, roles, audit | C5–C7 H6–H12 | Role matrix and abuse tests pass |
| 7 | Notifications: outbox, retry, providers | M9 | Provider outage loses no message |
| 8 | Frontend aligned with the API | M6 M7 M11 | Build passes and main flows work in a browser |
| 9 | Compose, health checks, CI, Terraform (never applied) | M2 | Compose stack is healthy; Terraform validates |
| 10 | README, diagrams, API docs, ADRs, upgrade guide | — | Setup works from the README |

## Constraints

- No destructive schema changes; existing rows survive the upgrade.
- No microservices, message broker or cache without demonstrated need.
- AWS budget is 0 EUR: Terraform is written and validated, never applied.
- One Conventional Commit per tested task; nothing is pushed without approval.
