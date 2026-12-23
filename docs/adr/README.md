# Architecture decision records

| # | Decision |
|---|---|
| [0001](0001-modular-monolith.md) | Modular monolith instead of microservices |
| [0002](0002-double-booking.md) | Preventing double-booking with a row lock and a database constraint |
| [0003](0003-clinic-time.md) | Appointment times are clinic wall-clock time |
| [0004](0004-notification-outbox.md) | Transactional outbox without a message broker |
| [0005](0005-sessions-and-secrets.md) | Short JWTs, rotating refresh tokens, hashed secrets |
| [0006](0006-in-memory-throttling.md) | Login throttling in memory |
| [0007](0007-flyway-on-existing-data.md) | Introducing Flyway on a database with real data (superseded by 8) |
| [0008](0008-postgresql.md) | PostgreSQL instead of MySQL |
| [0009](0009-frontend.md) | Frontend in the design of the clinic's site, without a UI library |
| [0010](0010-accounts-by-email.md) | Accounts are confirmed by email instead of SMS |
| [0011](0011-reminders.md) | Reminders on the day before, decided from the history |
