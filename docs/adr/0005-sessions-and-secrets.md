# 5. Short JWTs, rotating refresh tokens, hashed secrets

**Status:** accepted

**Context.** The signing key changed at each start, refresh tokens were stored in plain text and survived a password
reset, and six-digit codes could be guessed without limit.

**Decision.**
- Access tokens are JWTs valid for 15 minutes, signed with the configured `JWT_SECRET`.
- Refresh tokens are random, valid for 7 days, single use, and stored as SHA-256. Using an exchanged one again after a
  30-second tolerance ends all sessions of that user. The tolerance covers two tabs and lost responses.
- The browser keeps the refresh token in a cookie that is `HttpOnly`, `Secure` and `SameSite=Strict`, and sends it only
  to `/api/auth`. Scripts never see it, and other sites cannot make the browser use it, so no CSRF token is needed.
- SHA-256 is enough for 256-bit random tokens. Six-digit codes are not random enough, so they use bcrypt, expire, and
  allow a limited number of attempts.
- Changing or resetting a password ends all sessions.

**Alternatives.** Server-side sessions are simpler to revoke, but would have replaced the API contract the frontend uses.

**Consequences.** A deactivated doctor or stolen access token keeps working for at most 15 minutes. The access
token stays in `localStorage`, where the tabs of a browser share it; a script smuggled into the page could use it for
those minutes. Signing out without a connection removes the access token but leaves the cookie until it expires.
