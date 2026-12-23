# 2. Preventing double-booking with a row lock and a database constraint

**Status:** accepted; the constraint was changed with the [move to PostgreSQL](0008-postgresql.md)

**Context.** Booking was "check that the slot is free, then insert". Twenty parallel requests for one slot created ten
appointments. Appointments also differ in length: 09:00–10:00 collides with 09:30–10:00 although the starts differ.

**Decision.** Two layers:

1. Every change to a calendar first takes `SELECT … FOR UPDATE` on the **doctor's row**, then on the patient's, and
   checks availability while holding both. The fixed order rules out deadlocks between bookings.
2. An **exclusion constraint** rejects two active appointments of one doctor whose time ranges overlap. Cancelled ones
   are outside it, so their time can be booked again. It holds even for code that forgets the lock.

The transactions use `READ_COMMITTED`. Under `REPEATABLE_READ`, a transaction that waited for the lock
would keep reading a snapshot from before the wait and miss the booking it waited for.

**Alternatives.**
- *Exclusion constraint only*: safe, but the database error arrives late and cannot say why. The lock also protects
  rules the constraint does not know: working hours, time off, and one visit per patient and day.
- *Unique index on the start time*: used on MySQL, which has no exclusion constraints; it misses overlaps.
- *Optimistic locking*: a new appointment has no row whose version could conflict. A version on the doctor works,
  but makes unrelated bookings fail and retry.
- *`SERIALIZABLE`*: turns contention into serialization errors, and every caller needs retries.
- *Redis lock*: another system to run, and weaker than the database that holds the data.

**Consequences.** Bookings for one doctor run one after another, which takes milliseconds; different doctors do not
affect each other. `ConcurrentBookingTest` covers equal and overlapping times, and the constraint
without the application.
