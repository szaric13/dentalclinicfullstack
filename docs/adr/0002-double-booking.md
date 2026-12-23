# 2. Preventing double-booking with a row lock and a unique index

**Status:** accepted

**Context.** Booking was "check that the slot is free, then insert". Twenty parallel requests for one slot created ten
appointments. Appointments also differ in length: 09:00–10:00 collides with 09:30–10:00 although the starts differ.

**Decision.** Two layers:

1. Every change to a calendar first takes `SELECT … FOR UPDATE` on the **doctor's row**, then on the patient's, and
   checks availability while holding both. The fixed order rules out deadlocks between bookings.
2. A **unique index** on `(doctor_id, active_slot_start)`. The generated column is NULL for inactive appointments,
   so a cancelled slot can be booked again. It holds even for code that forgets the lock.

The transactions use `READ_COMMITTED`. Under MySQL's default `REPEATABLE_READ`, a transaction that waited for the lock
may keep reading a snapshot from before the wait and miss the booking it waited for.

**Alternatives.**
- *Unique index only*: cannot express overlapping periods; MySQL has no exclusion constraints.
- *Optimistic locking*: a new appointment has no row whose version could conflict. A version on the doctor works,
  but makes unrelated bookings fail and retry.
- *`SERIALIZABLE`*: relies on gap locks, and turns contention into deadlock errors that need retries.
- *Redis lock*: another system to run, and weaker than the database that holds the data.

**Consequences.** Bookings for one doctor run one after another, which takes milliseconds; different doctors do not
affect each other. `ConcurrentBookingTest` covers equal and overlapping times. Without the lock, its overlap test fails.
