<div align="center">

<img src="assets/playstore_icon_512.png" alt="OwnDocs Logo" width="128" height="128" />

# OwnDocs

**Scan. Convert. Edit. Compress. Protect — 100% On-Device.**

*A free, ad-free, watermark-free, open-source Android document studio built completely from scratch in Kotlin & Jetpack Compose by **Kami Likhith**.*

**[Official Website (owndocsbylikhith.vercel.app)](https://owndocsbylikhith.vercel.app/)** · **[Releases](https://github.com/likhith3035/OwnDocs/releases)** · **[Privacy](PRIVACY.md)** · **[License (GPL-3.0)](LICENSE)**

![Release Size](https://img.shields.io/badge/arm64--v8a%20Release-19.96%20MB-22C55E?style=for-the-badge)
![Kotlin](https://img.shields.io/badge/Kotlin-2.3.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Unit Tests](https://img.shields.io/badge/Unit%20Tests-44%2F44%20Passing-22C55E?style=for-the-badge)
![Zero Cloud](https://img.shields.io/badge/Document%20Uploads-Zero-0D0D0F?style=for-the-badge)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-22C55E?style=for-the-badge)](LICENSE)

</div>

---

## Screenshots

<p align="center">
  <img src="assets/screenshots/home.webp" alt="OwnDocs Home Dashboard" width="19%" />
  <img src="assets/screenshots/tools.webp" alt="OwnDocs Tools Hub" width="19%" />
  <img src="assets/screenshots/passport-sheet.webp" alt="OwnDocs Passport Studio 8x Sheet" width="19%" />
  <img src="assets/screenshots/compress-result.webp" alt="OwnDocs PDF Compression Lab" width="19%" />
  <img src="assets/screenshots/telugu-home.webp" alt="OwnDocs Telugu Interface" width="19%" />
</p>
<p align="center">
  <img src="assets/screenshots/files.webp" alt="OwnDocs Files Vault" width="19%" />
  <img src="assets/screenshots/processing.webp" alt="OwnDocs Processing Overlay" width="19%" />
  <img src="assets/screenshots/passport-guide.webp" alt="OwnDocs Passport Photo Guide" width="19%" />
  <img src="assets/screenshots/whatsapp-direct.webp" alt="OwnDocs WhatsApp Direct Chat" width="19%" />
</p>

*All captures are real Android screenshots from OwnDocs v1.0.0. Recent phone numbers were redacted before publishing.*

---

## Why OwnDocs?

Students, job seekers, and everyday users shouldn't have to install **4 bloated ad-heavy apps** or upload **Aadhaar, PAN, marksheets, and bank PDFs** to random websites just to crop, compress under `200 KB`, edit a resume, make passport photo sheets, or send a PDF to a print shop.

| Feature | OwnDocs | CamScanner | iLovePDF | MS Word Mobile |
| :--- | :---: | :---: | :---: | :---: |
| **APK Size (`arm64-v8a` R8)** | **`19.96 MB`** | 100+ MB | 80+ MB | 100+ MB |
| **Ads & Forced Watermarks** | **None** | Heavy | Paywalled | Login / 365 |
| **Document Uploads to Cloud** | **Zero** | Yes | Yes | OneDrive |
| **Exact-KB Portal Compression** | **Built-in** | Paid | Paid | No |
| **Built-in `.docx` Editor (0 KB bloat)** | **Built-in** | No | No | Yes |
| **2/4/6/8 Passport Sheet + Offline BG Cutout** | **Built-in** | Paid | No | No |
| **WhatsApp Direct (No Saving Number)** | **Built-in** | No | No | No |
| **Native Telugu (`తెలుగు`) UI + PDF Font** | **Built-in** | Partial | No | Partial |

> **`arm64-v8a` is `19.96 MB`** (`16.57 MB` `armeabi-v7a`, `21.10 MB` `x86_64`, `48.92 MB` universal) — including the bundled offline ML Kit Selfie Segmentation model for instant portrait cutout and the static `NotoSansTelugu-Regular.ttf` PDF font.

---

## Everything Inside OwnDocs

### 1. Hybrid Scanner & Studio Camera
- **Google ML Kit Document Scanner** + built-in **Play-Services-free CameraX Studio**
- Live **auto-edge green quad overlay** & steady-hold **Auto-Shutter**
- Framing guides: **Doc Frame**, **ISO 7810 ID Card (`85.6 × 54 mm`)**, **Passport Head-Oval (`35 × 45 mm`)**
- Non-destructive **3× Zoom Magnifier Crop Loupe** with haptic ticks
- **2-Page Book Spread Auto-Split** (slices open books into clean Left & Right pages)

### 2. Flatbed-Quality Filters, Reorder & Markup
- **`Magic Pro`** — adaptive illumination/shadow flattening (kills hostel/tube-light phone shadows)
- **`Certificate` · `Crisp Text` · `Clean B&W` · `Original`** + manual **Brightness / Contrast / Shadows (`Tune`)**
- Smooth **`HorizontalPager` swipe**, **finger drag-and-drop page reordering** (Editor & Organize Grid), and interactive **`Before / After` split comparison slider**
- **Annotate Studio:** Highlighter (4 colors), Pen (4 inks), **Whiteout Smudge / Binder-Hole Eraser**
- **Anti-Misuse Diagonal Watermark**, **Permanent Redact / Masked ID**, **Transparent Signature PNG**, and **Form-Fill Text Stamp**
- Emerald **`Saved`** indicator badges, leave-without-saving confirmation, and pure-Compose laser-scan **Processing Overlay**

### 3. Offline Passport Photo Studio & Portal Resize
- **Bundled offline ML Kit Selfie Segmentation** — removes photo backgrounds without internet
- **Erase BG / Restore** edge brush, 120 Hz GPU pinch/zoom/drag, **Guide / Reset / Compare** rail
- **Zoom, Brightness, Clarity (noise-cored Unsharp Mask) & Saturation** sliders + **1-tap Retouch presets** & blur warning
- **2, 4, 6, or 8 copy print sheets** (`India 35×45 mm`, `US 2×2"`, `Stamp 25×30 mm`) on **`4×6"`** or **`A4`** paper with cut guides
- **Optional Name + Date strip** printed below exam photos (SSC / Railway / state exams)
- **Custom Width × Height (`px` / `cm`)** resize box for strict government upload portals

### 4. Pure-Kotlin Offline Word Studio (`.docx`)
- **Zero Apache POI bloat** — custom Kotlin OOXML reader & writer (`java.util.zip` + DOM XML)
- Opens & exports real **`.docx`** files compatible with Microsoft Word & Google Docs
- Live WYSIWYG inline formatting: **`**bold**`**, **`*italic*`**, **`__underline__`**, **`~~strike~~`**
- Headings, Bullet/Numbered/Checklist lists, **inline editable Tables**, **embedded Photos & Signatures**, **running Headers & Footers**
- **White Print Paper ↔ OLED Dark Paper**, **Read Mode**, **Undo/Redo**, **Find & Replace**, 6 starter templates

### 5. Smart Compression Lab, PDF Picker & Convert Hub
- **Smart Text-Preserving PDF Compression:** Recompresses only embedded images inside PDFs via PDFBox-Android so **searchable text stays intact**
- **PDF Modes:** `Extreme`, `Balanced`, `Print HQ`, `Exact Target KB` + **Grayscale Boost**
- **Visual 2-Column PDF Page Picker:** Multi-select any pages (`All / Clear / Odd / Even / Invert`, long-press zoom) reused across **PDF → Images**, **Split/Extract**, **PDF → Word**, and **Sign Any PDF**
- **Direct PDF Signer**, **N-Up (2 / 4 / 6) Print Saver**, **Page Numbers / Unicode Footers**, and **Vault Batch Select** (`Merge`, `ZIP`, `Delete`)
- **Full Conversion Matrix:** PDF ↔ Word (layout-aware + ML Kit OCR fallback), Word → PDF/MD/HTML/TXT, PDF → Images (`JPG / PNG / WebP`), Images → Word Report, `TXT / MD / CSV → Word Studio`
- **Exam-Portal Combo Packs (1-Tap ZIP):** *GATE 2027, UPSC, SSC CGL, Passport Seva*

### 6. Smart Search, Native Telugu (`తెలుగు`), Security & Shortcuts
- **Inline Smart Search Bar:** Fuzzy typo tolerance, English + Telugu synonyms, voice input (`RecognizerIntent`, 0 KB bloat), quick chips & 1-tap tool shortcuts
- **Zero-Blink Telugu (`తెలుగు`) UI:** Switch between Phone / English / తెలుగు instantly with no Activity restart + bundled **`NotoSansTelugu-Regular.ttf`** for crisp Telugu PDF export
- **4 Static Home-Screen Shortcuts:** Long-press the OwnDocs icon to jump straight to *Scan*, *Passport Photos*, *Reduce PDF Size*, or *WhatsApp Direct*
- **Security & Vault:** Biometric Vault lock (`BiometricPrompt`), AES-256 PDF lock/unlock, PBKDF2 + **AES-256-GCM `.aurabackup`** archives
- **WhatsApp Direct (No Save)**, Smart OCR field extractor, Smart filename suggestions, Offline expiry reminders, Android PrintManager, and `"Share → OwnDocs"`

---

## Roadmap

- [x] **Android (`v1.0.0`)** — Available as ABI-split APKs (`arm64-v8a`, `armeabi-v7a`, `x86_64`, universal)
- [ ] **In-App Manual Update Checker** — Optional tap-only check against GitHub Releases
- [ ] **Desktop (Windows & Linux)** — Coming soon (offline PDF compression, `.docx` studio, convert hub & passport sheets)
- [ ] **Play Store Release** — Package migration to `com.likhith.owndocs`

---

## Architecture

```mermaid
flowchart TD
    UI["Jetpack Compose + Material 3\n(Home · Files · Editor · Passport · Word Studio · Tools · Settings)"]
    VM["AuraDocsViewModel\n(StateFlow + Debounced Auto-Save + Instant EN/TE)"]
    REPO["VaultRepository & WordRepository\n(Mutex-Serialized Atomic JSON + Non-Destructive Originals)"]
    SCAN["Hybrid Capture\n(ML Kit Scanner + CameraX Studio Guides + Selfie Segmentation)"]
    DOCX["Pure-Kotlin OOXML Engine\n(DocxCodec · InlineMarkupParser · DocxToPdfRenderer)"]
    PIPE["Processing Pipelines\n(ImageFilters · SmartPdfCompressor · PdfUtilitiesEngine · SmartSearchEngine)"]
    SEC["Local Security\n(BiometricPrompt · AES-256 PDFBox · AES-256-GCM Backup)"]

    UI --> VM
    VM --> REPO
    VM --> SCAN
    VM --> DOCX
    VM --> PIPE
    VM --> SEC
```

---

## Privacy & Permissions (100% Honest)
- **Zero cloud servers, zero analytics, zero ads, zero document uploads.**
- `CAMERA` — used only inside the Studio Camera and Passport selfie capture.
- `POST_NOTIFICATIONS` — optional, used only for local expiry reminders.
- `INTERNET` / `ACCESS_NETWORK_STATE` — **not declared in our source manifest** and OwnDocs makes zero network calls; Google Play Services ML Kit AARs merge them solely for optional one-time on-device scanner/OCR model downloads. See [PRIVACY.md](PRIVACY.md).

---

## Build & Verify

```powershell
# Run all 44 unit tests + build R8-shrunk release APKs
$env:JAVA_HOME = "D:\jdks\jbr-21"
.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease
```

---

## License, Notices & Documentation

- **Website:** [owndocsbylikhith.vercel.app](https://owndocsbylikhith.vercel.app/)
- **License:** OwnDocs source code is licensed under the **[GNU General Public License v3.0](LICENSE)**
- **Third-Party Notices:** [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) (PDFBox-Android, Coil 3, AndroidX/Compose/CameraX, Google ML Kit ToS, Noto Sans Telugu SIL OFL 1.1, JUnit 4)
- **Privacy Policy:** [PRIVACY.md](PRIVACY.md) · **Security:** [SECURITY.md](SECURITY.md) · **Changelog:** [CHANGELOG.md](CHANGELOG.md) · **Contributing:** [CONTRIBUTING.md](CONTRIBUTING.md)

> **Disclaimer:** Always double-check compressed PDFs, masked/redacted IDs, passport photos, and OCR-converted Word documents before submitting to official exam, banking, government, or legal portals. **CamScanner**, **iLovePDF**, **Microsoft Word**, **WhatsApp**, **Google**, and **ML Kit** are trademarks of their respective owners; OwnDocs is an independent project and is not affiliated with or endorsed by any of them.

---

## Developer & Credits

**OwnDocs** was designed, architected, and built **from scratch** by **Kami Likhith** (`@likhith3035`).

- **Portfolio:** [devlikhith.vercel.app](https://devlikhith.vercel.app/)
- **GitHub:** [github.com/likhith3035](https://github.com/likhith3035)
- **LinkedIn:** [linkedin.com/in/likhith-kami](https://linkedin.com/in/likhith-kami)
- **Instagram:** [@lucky__likhith](https://www.instagram.com/lucky__likhith)
- **More Apps:** **[AuraMusic](https://auramusic-web-psi.vercel.app/)** ([GitHub](https://github.com/likhith3035/Auramusic)) — free, ad-free music player for Android, Windows & Linux with synced lyrics and offline downloads.
