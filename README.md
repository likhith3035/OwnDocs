<div align="center">

<img src="assets/playstore_icon_512.png" alt="OwnDocs Logo" width="128" height="128" />

# OwnDocs

**Scan. Convert. Edit. Compress. Protect — 100% On-Device.**

*A lightweight, ad-free, watermark-free Android document studio built completely from scratch in Kotlin & Jetpack Compose.*

![Release Size](https://img.shields.io/badge/arm64--v8a%20Release-9.36%20MB-22C55E?style=for-the-badge)
![Kotlin](https://img.shields.io/badge/Kotlin-2.3.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Unit Tests](https://img.shields.io/badge/Unit%20Tests-32%2F32%20Passing-22C55E?style=for-the-badge)
![Zero Cloud](https://img.shields.io/badge/Document%20Uploads-Zero-0D0D0F?style=for-the-badge)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-22C55E?style=for-the-badge)](LICENSE)

</div>

---

## Why OwnDocs?

Students, job seekers, and everyday users shouldn't have to install **4 bloated ad-heavy apps** or upload **Aadhaar, PAN, marksheets, and bank PDFs** to random websites just to crop, compress under `200 KB`, edit a resume, or send a PDF to a print shop.

| Feature | OwnDocs | CamScanner | iLovePDF | MS Word Mobile |
| :--- | :---: | :---: | :---: | :---: |
| **APK Size (`arm64-v8a` R8)** | **`9.36 MB`** | 100+ MB | 80+ MB | 100+ MB |
| **Ads & Forced Watermarks** | **None** | Heavy | Paywalled | Login / 365 |
| **Document Uploads to Cloud** | **Zero** | Yes | Yes | OneDrive |
| **Exact-KB Portal Compression** | **Built-in** | Paid | Paid | No |
| **Built-in `.docx` Editor (0 KB bloat)** | **Built-in** | No | No | Yes |
| **WhatsApp Direct (No Saving Number)** | **Built-in** | No | No | No |
| **ID Card ISO-7810 + 4×6" Passport Sheet** | **Built-in** | Paid | No | No |

---

## Everything Inside OwnDocs

### 1. Hybrid Scanner & Studio Camera
- **Google ML Kit Document Scanner** + built-in **Play-Services-free CameraX Studio**
- Live **auto-edge green quad overlay** & steady-hold **Auto-Shutter**
- Framing guides: **Doc Frame**, **ISO 7810 ID Card (`85.6 × 54 mm`)**, **Passport Head-Oval (`35 × 45 mm`)**
- Non-destructive **3× Zoom Magnifier Crop Loupe** with haptic ticks
- **2-Page Book Spread Auto-Split** (slices open books into clean Left & Right pages)

### 2. Flatbed-Quality Filters & Markup
- **`Magic Pro`** — adaptive illumination/shadow flattening (kills hostel/tube-light phone shadows)
- **`Certificate` · `Crisp Text` · `Clean B&W` · `Original`** + manual **Brightness / Contrast / Shadows (`Tune`)**
- Smooth **`HorizontalPager` swipe** between any number of pages + interactive **`Before / After` split comparison slider**
- **Annotate Studio:** Highlighter (4 colors), Pen (4 inks), **Whiteout Smudge / Binder-Hole Eraser**
- **Anti-Misuse Diagonal Watermark** (*`ONLY FOR SIM VERIFICATION · DATE`*)
- **Permanent Redact / Masked ID** (blackout boxes burned solid on export)
- **Draw / Extract Transparent Signature PNG** + **Form-Fill Text Stamp** (`Self-Attested`, Name, Roll No., Date)

### 3. Pure-Kotlin Offline Word Studio (`.docx`)
- **Zero Apache POI bloat** — custom Kotlin OOXML reader & writer (`java.util.zip` + DOM XML)
- Opens & exports real **`.docx`** files compatible with Microsoft Word & Google Docs
- Live WYSIWYG inline formatting: **`**bold**`**, **`*italic*`**, **`__underline__`**, **`~~strike~~`**
- Headings, Bullet/Numbered/Checklist lists, **inline editable Tables**, **embedded Photos & Signatures**, **running Headers & Footers**
- **White Print Paper ↔ OLED Dark Paper**, **Read Mode**, **Undo/Redo**, **Find & Replace**, live Word/Page stats
- 6 built-in templates: *Blank, Fresher Resume, Leave Letter, Bonafide Request, Assignment/Lab Report, Notes & Checklist*

### 4. Smart Compression Lab & Convert Hub
- **Smart Text-Preserving PDF Compression:** Downsamples/recompresses only embedded images inside PDFs via PDFBox-Android so **Ctrl+F text selectability stays intact**!
- **PDF Modes:** `Extreme`, `Balanced`, `Print HQ`, `Exact Target KB` + **Grayscale Boost**
- **Image Compression:** `JPG / WebP / PNG`, quality slider, max px, Exact KB, **Batch ZIP**
- **Full Conversion Matrix:**
  - **PDF → Editable Word (`.docx`)** (layout-aware headings, alignment, bullets, multi-column tables + offline **ML Kit OCR fallback** for scanned PDFs)
  - **Word (`.docx`) → PDF / Markdown / HTML / TXT**
  - **PDF → Images (`JPG / PNG / WebP`, 150/200/300 DPI, page ranges, or stitched long image)**
  - **Images → Word Report** & **`TXT / MD / CSV → Word Studio`**
- **Exam-Portal Combo Packs (1-Tap ZIP):** *GATE 2027, UPSC, SSC CGL, Passport Seva* (`photo.jpg` + `signature.jpg` + `document.pdf`)

### 5. Security, Vault & Everyday Superpowers
- **Biometric Vault Lock** (`BiometricPrompt`) + per-document locking
- **AES-256 PDF Lock / Unlock** (strict random owner password enforces print-only!)
- **Encrypted Vault Backup (`.aurabackup`)** — PBKDF2-HMAC-SHA256 (100k iterations) + **AES-256-GCM**
- **WhatsApp Direct (No Save)** — enter any print-shop/office number & send PDFs/chat without saving contacts (+ last 5 recent numbers)
- **Smart OCR Field Extractor** — 1-tap copy for **Phone (+ WhatsApp icon)**, **Email**, **PAN**, **IFSC**, **UPI ID**, **Date**, **URL**
- **Smart Filename Suggestions** (*Provisional Certificate, Aadhaar Card, Marks Memo, Resume*)
- **Offline Document Expiry Reminders** (30 days before expiry) & **Direct Android Print (`PrintManager`)**
- **Direct `"Share → OwnDocs"`** for images, PDFs, `.docx`, `.txt`, and `.csv`

---

## Architecture

```mermaid
flowchart TD
    UI["Jetpack Compose + Material 3\n(Home · Vault · Editor · Word Studio · Tools · Settings)"]
    VM["AuraDocsViewModel\n(StateFlow + Debounced Auto-Save)"]
    REPO["VaultRepository & WordRepository\n(Mutex-Serialized Atomic JSON + Non-Destructive Originals)"]
    SCAN["Hybrid Capture\n(ML Kit Scanner + CameraX Studio Guides)"]
    DOCX["Pure-Kotlin OOXML Engine\n(DocxCodec · InlineMarkupParser · DocxToPdfRenderer)"]
    PIPE["Processing Pipelines\n(ImageFilters · SmartPdfCompressor · LayoutAwarePdfExtractor · ConversionEngine)"]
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
- `CAMERA` — used only inside the Studio Camera viewfinder.
- `POST_NOTIFICATIONS` — optional, used only for local expiry reminders.
- `INTERNET` / `ACCESS_NETWORK_STATE` — **not declared in our source manifest** and OwnDocs makes zero network calls; Google Play Services ML Kit AARs merge them solely for optional one-time on-device scanner/OCR model downloads. See [PRIVACY.md](PRIVACY.md).

---

## Build & Verify

```powershell
# Run all 32 unit tests + build debug & R8-shrunk release APKs
$env:JAVA_HOME = "D:\jdks\jbr-21"
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
```

---

## License, Notices & Documentation

- **License:** OwnDocs source code is licensed under the **[GNU General Public License v3.0](LICENSE)** — open to inspect, study, and contribute, while preventing closed-source ad-filled clones.
- **Third-Party Notices:** See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for Apache 2.0 libraries (PDFBox-Android, Coil 3, AndroidX/Compose/CameraX), proprietary Google ML Kit Terms of Service, and JUnit 4 (EPL 1.0).
- **Privacy Policy:** [PRIVACY.md](PRIVACY.md)
- **Security Policy:** [SECURITY.md](SECURITY.md)
- **Changelog:** [CHANGELOG.md](CHANGELOG.md)
- **Contributing:** [CONTRIBUTING.md](CONTRIBUTING.md)

> **Disclaimer:** Always double-check compressed PDFs, masked/redacted IDs, and OCR-converted Word documents before submitting to official exam, banking, government, or legal portals. **CamScanner**, **iLovePDF**, **Microsoft Word**, **WhatsApp**, **Google**, and **ML Kit** are trademarks of their respective owners; OwnDocs is an independent project and is not affiliated with or endorsed by any of them.

---

## Developer & Credits

**OwnDocs** was designed, architected, and built **from scratch** by **Kami Likhith** (`@likhith3035`).

- **Portfolio:** [devlikhith.vercel.app](https://devlikhith.vercel.app/)
- **GitHub:** [github.com/likhith3035](https://github.com/likhith3035)
- **LinkedIn:** [linkedin.com/in/likhith-kami](https://linkedin.com/in/likhith-kami)
- **Instagram:** [@lucky__likhith](https://www.instagram.com/lucky__likhith)
- **More Apps:** **[AuraMusic](https://auramusic-web-psi.vercel.app/)** ([GitHub](https://github.com/likhith3035/Auramusic)) — free, ad-free music player for Android, Windows & Linux with synced lyrics and offline downloads.

*Built with Kotlin, Jetpack Compose, CameraX, PDFBox-Android (Apache 2.0), Coil 3, and Google ML Kit.*
