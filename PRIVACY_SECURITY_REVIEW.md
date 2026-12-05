# Privacy and Security Review

## Implemented protections

- PINs are derived with PBKDF2-HMAC-SHA256 and random salts.
- Authentication state is separate from the PIN value.
- Sensitive app windows use `FLAG_SECURE`.
- Attachments are stored under the app-private files directory.
- Notifications use generic text by default.
- The app has no backend or document-upload service.

## Limitations

Attachment files are not currently encrypted at rest with AES-GCM. Android backup behavior and restoration of device-specific keys require a dedicated policy and device test. Biometric availability and notification delivery vary by device. The app should be classified as suitable for university demonstration and internal testing, not public release, until the full device regression matrix is completed.
