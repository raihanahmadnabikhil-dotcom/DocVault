# DocVault

DocVault is a private, offline Android document organizer for passports, licenses, certificates, vehicle records, and other important files.

## Features

- Room-backed document records with categories, issue dates, and expiry dates
- Image and PDF import, camera capture, viewing, search, edit, trash, restore, and permanent deletion
- PBKDF2-protected application PIN with biometric unlock fallback
- Automatic session locking and screenshot protection
- Expiry status calculations and daily WorkManager reminders
- Dashboard counters for active, expiring, expired, and categorized documents

## Technology

Java, XML layouts, Android Studio, Room, AndroidX Biometric, WorkManager, and app-private internal storage.

## Open and run

Open the project folder in Android Studio, allow Gradle sync to complete, select an emulator or connected device, and run the `app` configuration. The debug APK is generated under `app/build/outputs/apk/debug/`.

## Privacy and limitations

Documents are kept in the app-private files directory and the app does not upload them to a backend. PIN values are never stored as plaintext. AES-GCM encryption of existing attachments has not been enabled because a safe migration and viewer-compatible decryption path still require device testing. Notification delivery and biometric behavior depend on Android version and device hardware.

## Known follow-up work

Run the complete emulator and physical-device regression matrix, validate backup behavior, and decide whether to implement a tested encrypted-file migration.
