# 11. Reminders on the day before, decided from the history

**Status:** accepted

**Context.** Patients forget appointments. The free hosting stops the application when nobody visits it, so nothing can
be scheduled for an exact time such as 24 hours before the start.

**Decision.**

- From 10:00 on (`CLINIC_REMINDER_TIME`), patients are reminded of their confirmed appointments of the next day. One
  visit per day is enough to wake the application for that; a scheduled GitHub workflow makes it.
- What was missed is sent on the day itself, up to two hours before the start.
- A reminder is an entry in the history of the appointment, written in the same transaction as the message. An
  appointment is due when its history has no entry since the reminder time. That one rule prevents a second reminder,
  spares those who have booked or been confirmed just now, and reminds again after a move. The doctor sees the entry.
- Reminders are sent by email only: SMS is paid for. Without an email provider nothing is sent and nothing recorded.

**Alternatives.** A `reminded` column would have to be reset on every move and would not know about late bookings.
Queueing the reminder when the appointment is booked would mean finding and removing it on every change.

**Consequences.** Appointments that the doctor has not confirmed are not reminded of. The history says that a reminder
was queued; whether it arrived is in `notifications`.
