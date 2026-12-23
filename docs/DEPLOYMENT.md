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
   | `EMAIL_PROVIDER` and [its settings](#email) | No email is delivered: **accounts are opened without proof of the address**, passwords cannot be reset, and the site shows no contact form |
   | `SMS_PROVIDER=twilio` and `TWILIO_*` | Patients without an email address are not told about changes of their appointments |

   Do not set `SPRING_JPA_HIBERNATE_DDL_AUTO`: Flyway owns the schema.
3. **Deploy** and wait for `/actuator/health/readiness` to return `UP`. The tables are created at the first start.
4. **Add the first doctor** with SQL. `dev/seed.sql` shows how, but do not run it in production: its passwords are
   public. The administrator then adds the services and further doctors in the panel. A service can be booked once a
   doctor has its area ("oblast").

## Email

Render's free plan [blocks SMTP](https://render.com/changelog/free-web-services-will-no-longer-allow-outbound-traffic-to-smtp-ports),
so messages go through the HTTPS API of [Brevo](https://www.brevo.com), which has a free plan with a daily limit.

1. Create a Brevo account and add the sender under *Senders, Domains & Dedicated IPs*. With an address at the clinic's
   own domain and the DNS records that Brevo shows, messages come from that address. Brevo replaces a Gmail address with
   one of its own, and such messages end up in spam more often.
2. Under *SMTP & API* create an API key, not an SMTP key.
3. Under *Security* turn off the blocking of unknown IP addresses for API keys: Render's outgoing address changes.
4. Set these variables in Render and save:

   | Variable | Value |
   |---|---|
   | `EMAIL_PROVIDER` | `brevo` |
   | `BREVO_API_KEY` | The key from step 2 |
   | `MAIL_FROM` | The sender from step 1 |
   | `CLINIC_EMAIL` | The mailbox that receives messages from the contact form |

5. Open an account on the site to see whether the code arrives. If it does not, `last_error` in the table
   `notifications` has Brevo's answer.

On a host that allows SMTP, `EMAIL_PROVIDER=smtp` with `MAIL_HOST`, `MAIL_USERNAME` and `MAIL_PASSWORD` works as well.

## Limits of the free plans

- Render stops the service after 15 minutes without requests. The next visitor waits for the start, and queued messages
  are sent only then. [`wake.yml`](../.github/workflows/wake.yml) visits the site every day after 10:00, so that
  [reminders](adr/0011-reminders.md) go out. GitHub switches such workflows off when a public repository has had no
  commits for 60 days, and sends an email about it; they are switched on again under *Actions*.
- Neon keeps six hours of history for restoring. Take your own backups with `pg_dump`.

## Changes for clients of the first version

- A missing or expired token returns **401**; 403 means a missing permission.
- Errors are `application/problem+json` with a stable `code`.
- New passwords need at least 8 characters.
- Patients can change appointments up to 24 hours before the start, doctors up to the start.
- New accounts are confirmed with a code from an email: `POST /api/auth/patient/verify-email` with phone, password and
  code signs the patient in. The endpoints that sent codes by SMS are gone.
- Signing in answers with the access token only. The refresh token is in an `HttpOnly` cookie, which
  `POST /api/auth/*/refresh` and `/api/auth/logout` take instead of a body.
- The backend sends no CORS headers. A frontend on another origin must proxy `/api`.
