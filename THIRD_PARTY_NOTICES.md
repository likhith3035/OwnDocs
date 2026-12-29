# Third-Party Notices

**OwnDocs** is authored by **Kami Likhith** (`@likhith3035`) and released under the [GNU General Public License v3.0](LICENSE).

Because Android packaging (`packaging.resources.excludes`) strips duplicate `META-INF/LICENSE*` and `META-INF/NOTICE*` files during APK builds, this document lists the third-party libraries bundled or referenced in OwnDocs (`app/build.gradle.kts`).

---

## Open-Source Libraries (Apache License 2.0)

The following libraries are licensed under the **Apache License, Version 2.0** (https://www.apache.org/licenses/LICENSE-2.0):

| Library | Coordinate | Purpose |
| :--- | :--- | :--- |
| **PDFBox-Android** | `com.tom-roush:pdfbox-android:2.0.27.0` | Offline PDF merge, split, AES-256 lock/unlock, text extraction, and image compression |
| **Coil 3** | `io.coil-kt.coil3:coil-compose:3.0.4` | Async image decoding, thumbnails, and preview caching |
| **AndroidX Compose BOM** | `androidx.compose:compose-bom:2024.12.01` | Jetpack Compose UI, Foundation, Graphics, Material 3, and Material Icons |
| **AndroidX CameraX** | `androidx.camera:camera-*:1.4.1` | Built-in offline Studio Camera viewfinder and live analysis |
| **AndroidX Core / AppCompat / Activity** | `androidx.core:core-ktx:1.15.0`, `androidx.appcompat:appcompat:1.7.0`, `androidx.activity:activity-compose:1.9.3` | Platform compatibility, edge-to-edge UI, and activity integration |
| **AndroidX Lifecycle** | `androidx.lifecycle:lifecycle-*:2.8.7` | StateFlow lifecycle-aware collection and ViewModel support |
| **AndroidX Biometric** | `androidx.biometric:biometric:1.1.0` | Fingerprint, face, and device credential vault lock |
| **AndroidX ExifInterface** | `androidx.exifinterface:exifinterface:1.3.7` | Orientation handling for captured and imported photos |
| **Kotlinx Coroutines** | `org.jetbrains.kotlinx:kotlinx-coroutines-*:1.9.0` | Asynchronous on-device processing and Play Services task interop |
| **Kotlinx Serialization** | `org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3` | Local JSON metadata persistence |

*(PDFBox-Android also incorporates upstream Apache PDFBox notices and cryptographic provider components; see the upstream repository for full sub-component notices.)*

---

## Proprietary Runtime Libraries (Google APIs Terms of Service)

OwnDocs' own source code is GPL-3.0, **not** every binary dependency. The following optional on-device Google ML Kit client libraries are distributed under **Google APIs Terms of Service** (https://developers.google.com/terms) and ML Kit Terms (https://developers.google.com/ml-kit/terms):

| Library | Coordinate | Purpose |
| :--- | :--- | :--- |
| **ML Kit Document Scanner** | `com.google.android.gms:play-services-mlkit-document-scanner:16.0.0-beta1` | Primary Play Services document scanner flow |
| **ML Kit Text Recognition (Latin)** | `com.google.android.gms:play-services-mlkit-text-recognition:19.0.1` | Offline OCR and PDF-to-Word scanned-page fallback |
| **ML Kit Text Recognition (Devanagari)** | `com.google.android.gms:play-services-mlkit-text-recognition-devanagari:16.0.1` | Offline Hindi / Devanagari OCR |
| **ML Kit Selfie Segmentation** | `com.google.mlkit:segmentation-selfie:16.0.0-beta6` | Bundled offline portrait cutout for Passport Photo Studio |

*CameraX Studio (`androidx.camera:*`) serves as a Play-Services-free capture fallback inside the app.*

---

## Bundled Fonts (SIL Open Font License 1.1)

| Font | Location | Purpose |
| :--- | :--- | :--- |
| **Noto Sans Telugu** | `app/src/main/assets/fonts/NotoSansTelugu-Regular.ttf` | Clean Unicode Telugu PDF footer & document rendering |

---

## Test-Only Dependencies (Eclipse Public License 1.0)

| Library | Coordinate | Purpose |
| :--- | :--- | :--- |
| **JUnit 4** | `junit:junit:4.13.2` | Local JVM unit tests (not bundled in release APKs) |

---

## Trademarks

**CamScanner**, **iLovePDF**, **Microsoft Word**, **WhatsApp**, **Google**, **Android**, and **ML Kit** are trademarks of their respective owners. OwnDocs is an independent project and is **not** affiliated with, endorsed by, or sponsored by any of them.
