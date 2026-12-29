# Security Policy

**OwnDocs** is a local-first Android document studio designed to keep personal certificates, IDs, and PDFs strictly on your device with zero cloud uploads.

## Supported Versions

| Version | Supported |
| :--- | :---: |
| `1.0.x` | Yes |

## Security Architecture Highlights
- **Biometric Vault Lock:** Powered by AndroidX `BiometricPrompt` (fingerprint, face, or device credential).
- **PDF Encryption:** AES-256 encryption via PDFBox-Android with strict random owner password enforcement for print-only permissions.
- **Encrypted Vault Backups (`.aurabackup`):** PBKDF2-HMAC-SHA256 (100,000 iterations) key derivation + **AES-256-GCM** authenticated encryption.
- **Atomic Local Storage:** Mutex-serialized temporary writes prevent JSON metadata corruption during rapid edits or auto-saves.
- **Zero Cloud Uploads:** No OwnDocs backend server, analytics SDK, or ad SDK exists. (`INTERNET` / `ACCESS_NETWORK_STATE` appear in the merged APK only because Google ML Kit AARs declare them for optional one-time on-device model downloads.)

## Reporting a Vulnerability

If you discover a security issue (for example, in `.aurabackup` encryption, PDF lock/unlock, redaction flattening, file provider sharing, or Vault lock bypass):

1. **Please do not open a public GitHub issue** with exploit details or sensitive screenshots.
2. Report privately through **GitHub Security Advisories** once published on GitHub, or contact the maintainer (**Kami Likhith**) directly via the verified profile links in [README.md](README.md#developer--credits).
3. Include:
   - App version & Android version / device model
   - Clear reproduction steps or proof of concept (using **dummy/non-personal** documents only)
   - Expected vs. actual security behavior

### Response Target
- Best-effort acknowledgement within **72 hours** and a fix/mitigation plan for confirmed issues as quickly as possible.

## Disclaimer
Always verify redacted/masked IDs, compressed PDFs, and OCR-extracted text before submitting documents to official exam, government, banking, or legal portals.
