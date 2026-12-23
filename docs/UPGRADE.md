# Upgrading an existing installation

The schema upgrades itself at the first start and keeps all rows. MySQL cannot undo schema changes, so the only way back
is a backup.

1. **Back up**: `mysqldump --single-transaction --routines dental_clinic > backup.sql`
2. **Set the environment** ([all variables](../.env.example)):

   | Variable | Without it |
   |---|---|
   | `JWT_SECRET` (at least 32 bytes) | Users are signed out of their access token at every restart |
   | `PUBLIC_URL` | Links in emails point to Render's URL, or to localhost elsewhere |
   | `ADMIN_EMAIL` | There is no administrator |
   | `EMAIL_PROVIDER=smtp` and `MAIL_*` | No email is delivered |
   | `SMS_PROVIDER=twilio` and `TWILIO_*` | No code is delivered, so **new patients cannot register** |

3. **Deploy** and wait for `/actuator/health/readiness` to return `UP`.
4. **Change default passwords.** An error in the log names doctors who still have the published password `doktor123`.
   If the old version was public with real data, change all doctor passwords: it exposed their hashes
   ([C1, C2](../CURRENT_STATE.md)).
5. **Resolve old double bookings.** They are kept, not deleted:

   ```sql
   SELECT id, doctor_id, start_date_time FROM appointments
   WHERE legacy_conflict_start = start_date_time AND status IN ('SCHEDULED', 'CONFIRMED');
   ```

## What changes for clients

- Paths are unchanged. A missing or expired token now returns **401**; 403 means a missing permission.
- Errors are `application/problem+json` with a stable `code`.
- New passwords need at least 8 characters. Existing ones keep working.
- Patients can change appointments up to 24 hours before the start, doctors up to the start.
- The backend sends no CORS headers. A frontend on another origin must proxy `/api`.
