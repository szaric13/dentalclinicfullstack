# 3. Appointment times are clinic wall-clock time

**Status:** accepted

**Context.** The code used `LocalDateTime.now()`. In a UTC container the 24-hour rule and automatic completion were off by
one or two hours for a clinic in Serbia.

**Decision.** Appointment times are stored without an offset and mean local time in the clinic: "14:00" stays 14:00 if
time-zone rules change. "Now" and deadlines come from one injected `ClinicClock` with a configured zone
(`CLINIC_TIME_ZONE`). Technical timestamps (created, sent, expires) are UTC.

**Alternatives.** UTC for everything is right for events that already happened, but moves future appointments when
the rules change, and working hours are wall-clock times anyway.

**Consequences.** Notice periods are measured between instants, so they are correct across daylight-saving changes.
Several clinics in different zones would need a zone per clinic.
