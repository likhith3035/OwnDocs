# AuraDocs

Privacy-first, offline document scanner & PDF studio built from scratch in **Kotlin + Jetpack Compose + Material 3**.
Zero ads. Zero watermarks. Zero logins. **Zero `INTERNET` permission.**

## Why AuraDocs Exists
- **Built-in scanners** (Google Drive, Samsung Camera) lack exact-KB compression, ID card real-size print layouts, signature extraction, and PDF merge/split tools.
- **Commercial apps** (CamScanner, Adobe Scan) add watermarks, subscriptions, or upload private IDs/marksheets to remote servers.
- **AuraDocs** combines everything students, job-seekers, and families actually need inside one calm, fast, offline-only app.

## Architecture
- **Hybrid Scanner Engine (`DocumentScannerEngine` Strategy Pattern):**
  - Primary: Google **ML Kit Document Scanner** (on-device neural glare/fold/finger removal, minimal APK overhead).
  - Fallback: Scoped Photo Picker + pure-Kotlin **`FallbackQuadDetector`** (luminance-projection edge detect + **+2% safe-margin padding** so seals/borders never clip + blur check) + **live 3× zoom circular magnifier loupe** for manual corner tuning.
- **Non-Destructive Editing:** Every uncropped original stays safe in app-private storage so re-crop/filter changes never lose data.
- **Exact-KB Portal Studio:** Binary-search JPEG compression + smart DPI step-down targeting exact limits (`< 20 / 50 / 100 / 200 / 500 KB` + UPSC, SSC, GATE, NEET, PAN, Passport presets).
- **ID Card 1-Page Print Sheet:** Places front & back centered on 1 A4 PDF at exact physical ISO/IEC 7810 ID-1 dimensions (**85.6 × 54 mm**).
- **Certificate Color Filter:** Brightens paper whites while keeping gold university seals, blue pen signatures, and red stamps vivid.
- **Offline PDF Toolkit:** Native `PdfDocument` / `PdfRenderer` + Apache 2.0 `PDFBox-Android` (Merge PDFs, Split/Extract pages, Images → PDF, PDF → Images).
- **Signature Extractor:** Draw signatures on a Canvas pad or photograph ink on white paper → auto-removes paper background into a crisp transparent PNG.

## Play-Store-Ready Design
- Scoped Storage only (no `MANAGE_EXTERNAL_STORAGE`).
- Minimal permissions (`CAMERA` only).
- `allowBackup="false"`, `usesCleartextTraffic="false"`.
- ABI APK splits (`arm64-v8a`, `armeabi-v7a`, `x86_64`, universal) + `.aab` ready.
- R8 minification, resource shrinking, and native debug symbol stripping.

## Build & Test
```powershell
$env:JAVA_HOME = "D:\jdks\jbr-21"
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```
