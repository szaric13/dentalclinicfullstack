# 7. Introducing Flyway on a database with real data

**Status:** superseded by [8](0008-postgresql.md); the MySQL migrations are in the Git history

**Context.** Hibernate managed the schema with `ddl-auto=update`. Existing databases contain rows that violate the new
rules, such as double bookings and duplicate working hours.

**Decision.**
- V1 is the schema Hibernate had generated. Existing databases are marked as being at V1; empty ones run it.
  Hibernate now only validates.
- No table or column is dropped, and conflicting rows are kept: old double bookings are exempted from the unique index
  for their current time only, and duplicate working hours move to an archive table.
- V5 is written in Java, because finding walk-ins with the old default password requires comparing bcrypt hashes.
- Legacy tables get no new `CHECK` constraints, since unknown old rows could stop the upgrade; the application checks
  those rules. New tables do have them.

**Consequences.** `MigrationTest` upgrades a populated V1 database. The unused columns `doctors.working_hours` and
`patients.verification_token` remain. MySQL cannot roll back DDL, so back up before upgrading.
