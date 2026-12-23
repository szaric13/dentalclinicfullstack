# 5. Short JWTs, rotating refresh tokens, hashed secrets

**Status:** accepted

**Context.** The signing key changed at each start, refresh tokens were stored in plain text and survived a password
reset, and six-digit codes could be guessed without limit.

**Decision.**
- Access tokens are JWTs valid for 15 minutes, signed with the configured `JWT_SECRET`.
- Refresh tokens are random, valid for 7 days, single use, and stored as SHA-256. Using an exchanged one again after a
  30-second tolerance ends all sessions of that user. The tolerance covers two tabs and lost responses.
- SHA-256 is enough for 256-bit random tokens. Six-digit codes are not random enough, so they use bcrypt, expire, and
  allow a limited number of attempts.
- Changing or resetting a password ends all sessions.

**Alternatives.** Server-side sessions are simpler to revoke, but would have replaced the API contract the frontend uses.

**Consequences.** A deactivated doctor or stolen access token keeps working for at most 15 minutes. The frontend keeps
tokens in `localStorage`, which an XSS flaw could read; moving the refresh token to an `HttpOnly` cookie is the next step.
