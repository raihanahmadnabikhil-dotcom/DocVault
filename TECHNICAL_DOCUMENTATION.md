# DocVault Technical Documentation

## Architecture

Activities provide the XML user interface. Room stores `Document` records through `DocumentDao` and `DocumentDatabase`. Background database and file operations use executors. `ExpiryCalculator` contains date-only business rules. `ExpiryReminderWorker` performs the daily WorkManager check.

## Authentication flow

`SecurityManager` stores a random salt and PBKDF2-HMAC-SHA256 derived PIN hash in private preferences. `AppLockActivity` handles setup and unlock. `MainActivity` checks the session timestamp and redirects to the lock screen when the configured timeout has elapsed. AndroidX Biometric provides optional device authentication.

## File workflow

Imported files and camera captures are copied to `Context.getFilesDir()` with sanitized filenames. Room stores the resulting URI and metadata. FileProvider is restricted to non-exported access. Attachment encryption is not currently claimed or enabled.

## Expiry and notifications

`LocalDate` compares calendar dates. Trashed records are excluded by the active DAO query. A unique periodic WorkManager task checks reminder milestones and posts generic notifications through the `expiry_reminders` channel.

## Testing approach

Build verification is performed through Android Studio. Unit tests should cover date classification and reminder eligibility. Emulator and physical-device tests are required for biometric hardware, notification permission behavior, camera, PDF viewing, rotation, and upgrade preservation.
