# Privacy Policy — AuraDocs

**Last Updated:** December 29, 2026

AuraDocs is designed from the ground up to be **100% private and offline-first**.

## 1. Zero Data Collection & Zero Internet Permission
- AuraDocs **does not request the Android `INTERNET` permission**.
- We do **not** operate cloud servers, analytics, telemetry, crash reporting SDKs, advertising SDKs, or user accounts.
- Your scanned documents, ID cards, certificates, signatures, and Word (`.docx`) files never leave your device unless **you explicitly share or export them**.

## 2. Permissions Used
- **`CAMERA`:** Used solely inside the built-in Studio Camera viewfinder to capture documents, ID cards, and passport photos.
- **`POST_NOTIFICATIONS` (optional):** Used solely to trigger offline reminders you configure before a document expires (e.g. Passport or Driving License).

## 3. On-Device Processing & Third-Party Libraries
- Google ML Kit Document Scanner and Text Recognition (Play Services thin models) perform scanning and OCR locally on your device.
- PDF manipulation uses Apache 2.0 PDFBox-Android locally on your device.
- Android `allowBackup` is disabled (`false`) so sensitive documents are not silently uploaded to cloud device backups.

## 4. Your Control
- Uninstalling AuraDocs removes all app-private vault files permanently.
- Encrypted `.aurabackup` files are encrypted locally on your device with AES-256-GCM using a password only you know.

## 5. Contact
Developer: Kami Likhith (GitHub: `likhith3035`)
