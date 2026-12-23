# Deployment

The demo runs on [Render](https://render.com) (Docker web service from the root `Dockerfile`) and
[Neon](https://neon.com) (PostgreSQL 17), both on free plans in Frankfurt. Render deploys every push to `main`.

1. **Database.** Create a Neon project. Use its direct host name, the one without `-pooler`:
   `jdbc:postgresql://<host>/neondb?sslmode=require`
2. **Environment** ([all variables](../.env.example)):

   | Variable | Without it |
   |---|---|
   | `SPRING_DATASOURCE_URL`, `_USERNAME`, `_PASSWORD` | The application does not start |
   | `JWT_SECRET` (at least 32 bytes) | Users are signed out of their access token at every restart |
   | `PUBLIC_URL` | Links in emails point to Render's URL, or to localhost elsewhere |
   | `ADMIN_EMAIL` | The doctor with this address does not become administrator |
   | `EMAIL_PROVIDER=smtp` and `MAIL_*` | No email is delivered, and the site shows no contact form |
   | `SMS_PROVIDER=twilio` and `TWILIO_*` | No code is delivered, so **new patients cannot register** |

   Do not set `SPRING_JPA_HIBERNATE_DDL_AUTO`: Flyway owns the schema.
3. **Deploy** and wait for `/actuator/health/readiness` to return `UP`. The tables are created at the first start.
4. **Add the first doctor and the services** with SQL. `dev/seed.sql` shows how, but do not run it in production: its
   passwords are public. Later doctors are added by an administrator.

## Limits of the free plans

- Render stops the service after 15 minutes without requests. The next visitor waits for the start, and queued messages
  are sent only then.
- Neon keeps six hours of history for restoring. Take your own backups with `pg_dump`.

## Changes for clients of the first version

- A missing or expired token returns **401**; 403 means a missing permission.
- Errors are `application/problem+json` with a stable `code`.
- New passwords need at least 8 characters.
- Patients can change appointments up to 24 hours before the start, doctors up to the start.
- The backend sends no CORS headers. A frontend on another origin must proxy `/api`.
