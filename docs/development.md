# Accounts: development and deployment

Requires JDK 25 and Docker Compose. From the repository root, start the local email catcher:

```bash
docker compose -f compose.mailpit.yaml up -d
./gradlew :backend:quarkusDev
```

Open [registration](http://localhost:8080/auth/register?language=uk) or [sign in](http://localhost:8080/auth/login?language=uk).
Captured confirmation emails appear in [Mailpit](http://localhost:8025); they are not delivered to real addresses.
Opening the emailed link displays a confirmation form; submitting it activates the account. Confirmation links expire after 24 hours.
The sign-in page links to [resending confirmation](http://localhost:8080/auth/resend-verification?language=uk).
A replacement invalidates the previous link and starts a fresh 24-hour lifetime. Sending is suppressed for 60 seconds
after the previous email; a delivery rejection preserves the previous token and permits an immediate retry.
Valid resend requests receive the same response for pending, confirmed and unknown addresses.
The sign-in page also links to [password recovery](http://localhost:8080/auth/forgot-password?language=uk).
Recovery sends mail only to confirmed accounts, with the same public response for all valid addresses.
The emailed link opens a form; only submitting a valid new password consumes the one-use token (15-minute lifetime).
Successful reset revokes every previous authentication cookie without signing the user in automatically.
Invalid passwords or tokens leave credentials and sessions unchanged. A rejected SMTP delivery preserves the previous
reset token and does not start another cooldown.
Passwords require at least 15 Unicode code points and at most 72 UTF-8 bytes. Accounts persist in the local `accounts.sqlite` file
in the backend's working directory; this file is ignored by Git and is not a build output.

```bash
./gradlew :backend:test
docker compose -f compose.mailpit.yaml down
```

Tests use MockMailbox and temporary SQLite databases, without a running SMTP service.
Confirmation resend and password recovery each allow 5 requests per normalized email and 20 per client IP in a rolling hour, including requests
for unknown addresses and requests during the sending cooldown. Exceeding either limit returns HTTP 429 with
`Retry-After`. Configure these defaults with `app.auth.resend-email-limit`, `app.auth.resend-ip-limit`,
`app.auth.resend-window` and `app.auth.resend-cooldown`. Recovery uses the separate `app.auth.password-reset-email-limit`,
`app.auth.password-reset-ip-limit`, `app.auth.password-reset-window`, `app.auth.password-reset-cooldown` (60 seconds),
and `app.auth.password-reset-ttl` (15 minutes). Quotas are held in memory per application instance and reset on restart;
tokens and delivery timestamps persist in SQLite. The two email flows have independent quotas.
Both email transactions hold the SQLite write lock during SMTP delivery to serialize token replacement and
roll back on rejection. SMTP and database commit are not a distributed transaction;
delivery accepted by SMTP followed by a database commit failure requires a later resend.
Registration allows 5 requests per normalized email and 20 per client IP in a rolling hour.
Configure these values with `app.auth.registration-email-limit`, `app.auth.registration-ip-limit`,
and `app.auth.registration-window`. A valid email reserves a slot before password validation, BCrypt or delivery;
duplicate accounts and rejected SMTP deliveries consume slots as well.
Sign-in allows 10 attempts per normalized email and 50 per IP in a rolling 15-minute window, configured with
`app.auth.login-email-limit`, `app.auth.login-ip-limit`, and `app.auth.login-window`. Both successful and failed
attempts consume slots before password verification; malformed or missing usernames consume only the IP budget.
These flows have independent quotas, separate from confirmation resends and password recovery.
All quotas use in-memory state per instance and reset on restart. Rejected requests do not reserve slots or extend
the window. HTTP 429 includes `Retry-After`, rounded up until both email and IP quotas allow a request, and
`Cache-Control: no-store`; it does not issue or clear a credential cookie or modify accounts or tokens.
The sign-in form submits its language and displays the localized rate-limit message inline without navigating away.
Saved learning progress remains a separate follow-up.
Each successful sign-in creates a separate server session with a random 256-bit opaque cookie.
Only its SHA-256 hash is stored in SQLite. The cookie is host-scoped, HttpOnly, SameSite=Lax and Secure over HTTPS.
Sign out deletes that session on the server and clears the browser cookie, invalidating any copies of the same token.
Other browsers remain signed in. Signing in again replaces the presented session with a fresh token;
a failed sign-in leaves the existing session unchanged.
The account page also offers “Sign out on all devices” (`POST /auth/logout-all`). It deletes every session
for the authenticated account, including the current one, and clears the browser cookie. Other accounts
are unaffected. The password and pending password-reset links remain valid; a fresh sign-in uses the same password
and is subject to the sign-in quota.
Sessions expire after 30 minutes without authenticated activity, or after 8 hours regardless of activity.
Configure these limits with `app.auth.session-idle-timeout` and `app.auth.session-absolute-timeout`.
Expired rows are removed on subsequent sign-ins. Sessions persist across application restarts.
Password reset atomically changes the password and the account's session subject, invalidating all its older sessions.
V4 migration preserves accounts and confirmation links but requires a new sign-in for previous encrypted cookies.
Authentication is requested only for protected endpoints, so a revoked cookie does not block public learning or sign-in forms.

Production requires `APP_DATABASE_PATH` (an absolute SQLite path on persistent local storage), `APP_PUBLIC_BASE_URL`
(the public HTTPS origin), and `MAIL_FROM`.
Set the standard `QUARKUS_MAILER_*` SMTP options for the provider selected before deployment.
If TLS terminates at a reverse proxy, configure Quarkus to trust forwarded HTTPS information only from that proxy
so authentication cookies receive the Secure flag. Production mail delivery and deployment configuration need separate verification.
