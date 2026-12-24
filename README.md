# Dental Clinic Management Platform

[![CI](https://github.com/szaric13/dentalclinicfullstack/actions/workflows/ci.yml/badge.svg)](https://github.com/szaric13/dentalclinicfullstack/actions/workflows/ci.yml)

Online booking and calendar management for a dental clinic. Patients book, move and cancel appointments; doctors
manage their hours, absences and appointments; both are notified of every change. The site is in Serbian and English
and carries the design of the clinic it is made for, [drzaric.rs](https://drzaric.rs).

![Home page: a tooth under a dark lens, with the headline and the booking button](docs/images/home.webp)

**Backend:** Java 21, Spring Boot 4, Spring Security, JPA/Hibernate, PostgreSQL 17, Flyway ·
**Frontend:** React 18, Vite, CSS Modules, WebGL · **Demo:** [dentalclinicfullstack.onrender.com](https://dentalclinicfullstack.onrender.com)

## Highlights

- **No double-booking, even under concurrency.** Bookings lock the doctor's calendar, and an exclusion constraint makes
  overlaps impossible in the database. Tests fire simultaneous requests at real PostgreSQL and require one winner. [How and why](docs/adr/0002-double-booking.md)
- **No lost notifications.** Messages are stored in the transaction that causes them, then sent in the background with
  retries. [Transactional outbox](docs/adr/0004-notification-outbox.md)
- **Reminders without a second system.** The history of an appointment decides whether its patient still needs one, so
  nobody is reminded twice or minutes after booking. [Reminders](docs/adr/0011-reminders.md)
- **Sessions that resist theft.** Refresh tokens are out of reach of scripts, hashed and single-use; reusing one ends
  every session of that user. [Sessions](docs/adr/0005-sessions-and-secrets.md)
- **Boundaries checked by the build.** A modular monolith whose module rules are ArchUnit tests.
  [Architecture](docs/ARCHITECTURE.md)
- **Accessible on every screen.** Browser tests go through booking and the doctor's panel, and check every page against
  WCAG 2.2 AA with axe, on a desktop and on a phone. [Frontend](docs/adr/0009-frontend.md)
- **Rebuilt from a prototype.** The project began with serious flaws, including double bookings and public
  password hashes. [What was wrong, and what fixed it](docs/PROTOTYPE_AUDIT.md)

## Run it

You need Docker.

```bash
docker compose up --build -d
```

| | |
|---|---|
| Application | http://localhost:8080 |
| API documentation (Swagger UI) | http://localhost:8080/swagger-ui.html |
| Emails the application sent, with codes for new accounts | http://localhost:8025 |

Demo accounts, all with the password `demo-lozinka`:

| Role | Sign in at | With |
|---|---|---|
| Patient | `/login` | `0640000001` |
| Doctor | `/doctor` | `doktor@demo.local` |
| Doctor and administrator | `/doctor` | `admin@demo.local` |

`docker compose down -v` removes everything, including the data.

## How it works

```mermaid
flowchart LR
    Browser -->|"HTTPS, JWT"| App
    subgraph App[Spring Boot application]
        direction TB
        Web[Controllers] --> Services --> Outbox[(Outbox)]
        Job[Dispatcher job] --> Outbox
    end
    Services --> DB[(PostgreSQL)]
    Outbox --- DB
    Job --> Email[Brevo or SMTP]
    Job --> Twilio
```

Two patients request the same slot at once:

```mermaid
sequenceDiagram
    participant A as Patient A
    participant B as Patient B
    participant S as AppointmentService
    participant D as PostgreSQL
    A->>S: book 09:00
    B->>S: book 09:00
    S->>D: A: lock doctor row
    S->>D: B: lock doctor row (waits)
    S->>D: A: slot free, insert appointment and notifications, commit
    S-->>A: 201 Created
    D-->>S: B: lock acquired
    S->>D: B: slot is taken
    S-->>B: 409 SLOT_UNAVAILABLE
```

An appointment moves through these states, and every change is recorded in its history:

```mermaid
stateDiagram-v2
    [*] --> SCHEDULED: booked by patient
    [*] --> CONFIRMED: booked by doctor
    SCHEDULED --> CONFIRMED: doctor confirms
    CONFIRMED --> SCHEDULED: moved
    SCHEDULED --> CANCELLED
    CONFIRMED --> CANCELLED
    SCHEDULED --> COMPLETED: time passed
    CONFIRMED --> COMPLETED: time passed
    SCHEDULED --> NO_SHOW
    CONFIRMED --> NO_SHOW
    COMPLETED --> NO_SHOW: doctor corrects
```

## API

| Paths | Who | What |
|---|---|---|
| `/api/public/**`, `GET /api/reviews/doctors/**` | Everyone | Doctors, nurses, services, reviews, contact form |
| `/api/auth/**` | Everyone | Registration, login, refresh, codes, password reset, logout |
| `/api/patient/**` | Patients | Profile, free slots, own appointments |
| `/api/doctor/**` | Doctors, administrators | Calendar, patients, working hours, time off |
| `/api/admin/**` | Administrators | Services and prices, doctor accounts, clinic closures, audit log |

Errors are [problem details](https://www.rfc-editor.org/rfc/rfc9457) with a stable code:

```json
{ "status": 409, "code": "SLOT_UNAVAILABLE", "detail": "Odabrani termin je zauzet ili nije dostupan." }
```

## Develop

| Folder | Contents |
|---|---|
| [`backend`](backend) | Spring Boot application and its tests |
| [`frontend`](frontend) | React site, with unit tests in `test` and browser tests in `e2e` |
| [`docs`](docs) | Architecture, decisions, database and deployment |
| [`dev`](dev) | Demo data for local use |
| [`infra/aws`](infra/aws) | Optional Terraform configuration, never applied |

You need Java 21, Maven, Node 22, and Docker for PostgreSQL and the tests.

```bash
docker compose up -d postgres mailpit
```

```bash
(set -a && . ./.env.example && NOTIFICATION_LOG_CONTENT=true && cd backend && mvn spring-boot:run)
```

Once it has started, add the demo accounts from another terminal:

```bash
docker compose exec -T postgres psql -U dental dental_clinic < dev/seed.sql
```

```bash
(cd frontend && npm ci && npm run dev)
```

The frontend runs at http://localhost:3000 and forwards `/api` to port 8080. Test the backend with:

```bash
(cd backend && mvn verify)
```

These tests use [Testcontainers](https://testcontainers.com) with the same PostgreSQL version as production, never your own database.
Check the frontend with:

```bash
(cd frontend && npm run lint && npm test)
```

The browser tests need the whole stack, started with `docker compose up --build -d`, and a browser, installed once with
`npx playwright install chromium`:

```bash
(cd frontend && npm run test:e2e)
```

CI runs all of them.

## Deploy

The root `Dockerfile` builds one image with backend and frontend. It needs a PostgreSQL 17 database, such as a free
[Neon](https://neon.com) project, and the variables in [.env.example](.env.example); `JWT_SECRET` and `PUBLIC_URL` must
be set. Until an email provider is configured, new accounts need no code, passwords cannot be reset and there is no
contact form. The [deployment guide](docs/DEPLOYMENT.md) has the steps.

## Documentation

[Architecture](docs/ARCHITECTURE.md) · [Decisions](docs/adr) · [Database](docs/DATABASE.md) ·
[Deployment](docs/DEPLOYMENT.md) · [Audit of the prototype](docs/PROTOTYPE_AUDIT.md)

## Known limits

- Login throttling is per instance ([why](docs/adr/0006-in-memory-throttling.md)).
- Nurses are edited in the database; there is no administration for them.
- Reminders go out by email only, and there are no metrics beyond health checks.

## Author

**Strahinja Zarić**
