# Target Architecture

## 1. Shape: a modular monolith

One deployable Spring Boot application, split into feature modules with checked boundaries.

Microservices were considered and rejected: there is one clinic, one team and one database, and booking
needs a single ACID transaction across doctor, patient and appointment. Splitting that would replace a row
lock with distributed coordination and give nothing in return.

```mermaid
flowchart TB
    SPA[React SPA] -->|REST + JWT| API
    subgraph API[Spring Boot application]
        identity --> patient
        identity --> staff
        scheduling --> patient
        scheduling --> staff
        scheduling --> catalog
        review --> scheduling
        scheduling -. domain events .-> notification
        identity -. domain events .-> notification
    end
    API --> DB[(PostgreSQL)]
    notification --> SMTP
    notification --> Twilio
```

| Module | Owns |
|---|---|
| `scheduling` | Slot calculation, booking, lifecycle, history, doctor availability |
| `identity` | Login, JWT, refresh tokens, verification codes, password reset, throttling |
| `patient` | Patient records and profile |
| `staff` | Doctors, nurses, administration of doctors |
| `catalog` | Dental services and their administration |
| `review` | Doctor reviews |
| `notification` | Outbox, retry, email and SMS providers |
| `audit` | Security audit trail |
| `shared` | Errors, clinic time, security primitives |

Rules, enforced by ArchUnit in the test suite: no cycles between modules; controllers never touch
repositories; JPA entities never appear in a controller signature.

## 2. Layers inside a module

`Controller` (HTTP, validation, DTO mapping) → `Service` (transaction boundary, orchestration) →
domain (rules on entities and plain classes) → `Repository`.
Rules that can be pure Java are pure Java, so slot calculation is testable without Spring or a database.

## 3. Key decisions

| Topic | Decision |
|---|---|
| Double-booking | Pessimistic lock on the doctor row, re-check inside the lock, exclusion constraint as database backstop |
| Time | Appointment times are clinic wall-clock time; "now" and deadlines go through one injected clinic clock; technical timestamps are UTC |
| Status changes | Explicit state machine on `Appointment`; no public status setter |
| Notifications | Transactional outbox with retry and backoff; no message broker |
| Errors | RFC 9457 `ProblemDetail` with a stable `code` |
| Schema | Flyway; Hibernate only validates |
| Tokens | 15-minute access JWT, rotating refresh tokens in an `HttpOnly` cookie, stored as hashes |

The full reasoning is in [docs/adr](docs/adr).

## 4. Compatibility

- Existing `/api/...` paths stay. Status codes and error bodies become consistent, and the bundled
  frontend is updated in the same change set.
- The database moved from MySQL to PostgreSQL; see [decision 8](docs/adr/0008-postgresql.md).
- The root `Dockerfile` remains the deployment entry point.
