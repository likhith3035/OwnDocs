# Changelog

All notable changes to **OwnDocs** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and [Semantic Versioning](https://semver.org/).

## [1.0.0] - 2026-12-29

### Added
- **Hybrid Scanner & CameraX Studio:** Google ML Kit Document Scanner + Play-Services-free CameraX Studio with live auto-edge quad overlay, steady-hold auto-shutter, ISO 7810 ID card & Passport head-oval framing guides, 3× zoom loupe crop, and 2-page book spread auto-split.
- **Flatbed-Quality Image Filters & Markup:** `Magic Pro` shadow flattening, `Certificate`, `Crisp Text`, `Clean B&W`, manual `Tune` sliders, `HorizontalPager` swipe between pages, Before/After comparison slider, Annotate studio (highlighter, pen, whiteout/eraser), diagonal anti-misuse watermark, permanent ID redaction, transparent signature extraction, and form-fill text stamps.
- **Pure-Kotlin Offline Word Studio (`.docx`):** Custom OOXML reader/writer (zero Apache POI bloat) with live WYSIWYG inline formatting, headings, lists, checklists, inline editable tables, embedded photos/signatures, headers/footers, OLED dark/print paper toggle, Read Mode, Undo/Redo, Find & Replace, and 6 starter templates.
- **Smart Compression Lab & Convert Hub:** Text-preserving PDF image compression (`Extreme`, `Balanced`, `Print HQ`, `Exact Target KB`, grayscale boost), image compression (`JPG / WebP / PNG` + batch ZIP), PDF → editable Word (layout-aware + ML Kit OCR fallback), Word → PDF/MD/HTML/TXT, PDF → Images (multi-DPI / stitched long image), Images → Word Report, and 1-tap exam portal combo ZIP packs (`GATE 2027`, `UPSC`, `SSC CGL`, `Passport Seva`).
- **Vault, Privacy & Utilities:** Biometric Vault lock, AES-256 PDF lock/unlock, encrypted `.aurabackup` (PBKDF2-HMAC-SHA256 + AES-256-GCM), WhatsApp Direct (no-save send + recent numbers), Smart OCR field extractor, smart filename suggestions, offline expiry reminders, Android PrintManager integration, and direct `"Share → OwnDocs"` handling.
- **Community & Legal Docs:** GNU GPL-3.0 `LICENSE`, `PRIVACY.md`, `THIRD_PARTY_NOTICES.md`, `SECURITY.md`, `CONTRIBUTING.md`, `CHANGELOG.md`, and in-app **Licenses & Disclaimer** dialog in Settings.
- **Offline Passport Photo Studio:** Bundled ML Kit Selfie Segmentation portrait cutout, Erase BG / Restore brush, 120 Hz GPU pinch/zoom/drag, Guide/Reset/Compare rail, Zoom/Brightness/Clarity/Saturation sliders, 2/4/6/8 print sheets (`4×6"` / `A4`), optional Name + Date exam strip, and custom `Width × Height (px / cm)` portal resize.
- **PDF Productivity Suite:** Visual 2-column PDF Page Picker, Direct PDF Signer, N-Up (`2 / 4 / 6`) print saver, white-paper slide conversion, Unicode page numbers/footers, and Vault batch multi-select (`Merge`, `ZIP`, `Delete`).
- **Native Telugu (`తెలుగు`), Smart Search & Shortcuts:** Zero-blink in-place EN / తెలుగు language switcher, bundled static `NotoSansTelugu-Regular.ttf` for Telugu PDF exports, inline fuzzy/voice `SmartSearchEngine` with English + Telugu synonyms, 4 static launcher shortcuts, emerald laser-scan `ProcessingOverlay`, `Saved` badges, and finger drag-and-drop page reordering.
- **Landing Website & Screenshots:** Added zero-AI-slop bilingual site in `web/` for `https://owndocsbylikhith.vercel.app/` and privacy-redacted real device screenshots in `assets/screenshots/`.

### Fixed
- **Stale filter/edit preview caching:** Timestamped processed image filenames (`${page.id}_proc_<ts>.jpg`) with previous-file cleanup so Coil immediately displays filter, crop, rotate, and markup changes.
- **Concurrent JSON save race:** Mutex-serialized atomic writes and `450ms` Word auto-save debounce to prevent `FileNotFoundException` on `.tmp` files.
- **UI polish:** Disciplined OLED monochrome + `#22C55E` emerald design across Home, Vault, Editor, Word Studio, Tools, and Settings; removed duplicate tool tile and tightened tab fade transitions.

### Known Notes
- Current source `applicationId` remains `com.likhith.auradocs` during local testing to preserve existing device data; planned switch to `com.likhith.owndocs` before the first Play Store release.
- Google ML Kit Play Services AARs merge `INTERNET` and `ACCESS_NETWORK_STATE` into the final APK strictly for optional one-time on-device model downloads; OwnDocs itself makes zero network calls and uploads zero documents.
