# 6. Login throttling in memory

**Status:** accepted

**Context.** Logins, codes and reset links had no limits.

**Decision.** `AttemptLimiter` counts attempts in memory, per address and per account. The per-account login limit is ten
times higher, so that a stranger cannot easily lock somebody out.

**Alternatives.** Redis gives exact limits across instances, but is one more service for a single-instance application.
Counting in the database adds a write to every failed login, which helps an attacker load the database.

**Consequences.** A restart forgets the counts, and each instance has its own. The attempts for a phone code are stored
with the code in the database, so that limit is exact. Move the limiter to Redis before running several instances.
