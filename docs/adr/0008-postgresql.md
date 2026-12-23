# 8. PostgreSQL instead of MySQL

**Status:** accepted; supersedes [7](0007-flyway-on-existing-data.md)

**Context.** The hosted MySQL instance disappeared, and the project has no hosting budget. Neon offers PostgreSQL for free,
in the same region as the application.

**Decision.** Support PostgreSQL only, with one new V1 migration. The MySQL migrations stay in the Git history.

- Overlapping appointments are forbidden by an exclusion constraint, which MySQL does not have.
- PostgreSQL compares text exactly, while MySQL ignored case. Emails are therefore unique on `upper(email)`, and the
  repositories search the same way.
- With no old rows to respect, the schema now has the `CHECK` constraints that decision 7 had to leave out.

**Alternatives.** Supporting both databases doubles migrations and tests for no user. Another free MySQL host keeps the
code, but free MySQL offers are few, and the weaker constraint stays.

**Consequences.** Data from the old MySQL database is not moved. If it becomes available again, it needs a separate import.
Neon stops an idle database, so the first request after a pause is slower. The application uses the direct address, not
Neon's `-pooler` one: it has its own pool, and sets `lock_timeout` once per connection.
