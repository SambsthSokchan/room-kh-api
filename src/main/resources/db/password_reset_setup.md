### Password recovery setup

Apply `password_reset_tokens.sql` to the existing PostgreSQL database before using password recovery. Password reset sends a **6-digit numeric OTP** that expires after **10 minutes** and can be used once. Existing JWTs are not revoked by a password reset.

For email delivery, set these environment variables before starting the server (already wired in `application.properties`):
- `SPRING_MAIL_HOST` (e.g. `smtp.gmail.com`)
- `SPRING_MAIL_PORT` (defaults to `587`)
- `SPRING_MAIL_USERNAME` (e.g. your Gmail address)
- `SPRING_MAIL_PASSWORD` (for Gmail, use a 16-character **App Password**, not your regular login password)

If `SPRING_MAIL_HOST` is not set, OTPs are logged to the server console for local development. Do not run without SMTP in production: anyone with access to the logs could reset passwords.

Gmail SMTP is configured in `application.properties`. Enable 2-Step Verification on the sender's Google account, create a Gmail App Password, and set `ROOMKH_MAIL_USERNAME` to the sender's Gmail address and `ROOMKH_MAIL_PASSWORD` to the App Password in the backend's environment (for IntelliJ, use the run configuration's environment variables). Do not commit credentials or share them in chat. Restart the backend after setting them, request a reset for a registered account, and check its inbox and spam folder.

The email contains a reset token, not a six-digit code; it expires after 30 minutes. SMTP delivery requires valid credentials and network access to Gmail.