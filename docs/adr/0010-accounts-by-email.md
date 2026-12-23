# 10. Accounts are confirmed by email instead of SMS

**Status:** accepted

**Context.** New patients had to enter a code from an SMS. An SMS to Serbia costs about 0.41 USD, and as long as no
provider was paid, nobody could open an account. The code also proved that the phone was theirs, which matters: the
clinic books appointments under a phone number, and whoever signs in with that number sees them.

**Decision.**

- The code goes to the email address and works only together with the password. A stranger can register somebody else's
  address, but the owner's code then does not activate the stranger's password.
- Until the code is entered, the registration may be repeated, because a mistyped address is the most likely mistake.
- A phone number that the clinic has booked for cannot be registered. The doctor writes down the patient's email with the
  appointment or later under "Pacijenti", and "forgot password" sends the link there. The clinic vouches for what the
  SMS used to prove.
- Once an account exists, the clinic can correct the name but neither the phone number nor the address, because whoever
  controls the address controls the account. Correcting the address of a patient without an account makes links that
  were sent to the old one useless.
- Booking for a number ends an unfinished registration with the same number.
- Without an email provider an account is open at once, without a code, so that patients can book before the clinic has
  set up email. Such accounts keep working afterwards. Records that the clinic made stay closed, because only a link
  to the known address opens them, and links for a new password are refused instead of promised.
- Emails go through Brevo's HTTPS API, because Render's free plan blocks SMTP. SMTP remains for other hosts.

**Alternatives.** Paying for SMS. Signing in with Google, which needs no code but leaves out patients without such an
account and would make the site depend on Google.

**Consequences.** Accounts opened without a code prove nothing: the address may be mistyped or somebody else's, and
messages go there once email works. The clinic can correct the address and number of such an account in the panel.
Nothing proves the phone number of somebody who registers before their first visit. If a stranger does
so with another person's number and the clinic later books for that number, the stranger sees that appointment. The
doctor would notice: the schedule shows the name from the account, not the one just typed. Accounts confirmed by SMS
earlier keep working.
