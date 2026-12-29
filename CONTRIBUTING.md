# Contributing to OwnDocs

Thanks for your interest in contributing to **OwnDocs**! By contributing, you agree that your contributions will be licensed under the [GNU General Public License v3.0](LICENSE).

## Core Principles (Please Follow)
1. **Local-First & Zero Cloud Uploads:** Never add analytics, trackers, ads, remote APIs, or cloud upload flows.
2. **Stay Lean (`< 12 MB` R8 `arm64-v8a`):** Avoid heavy dependencies such as Apache POI or bundled Tesseract models. Prefer pure Kotlin / Android SDK solutions.
3. **Design Discipline:** Match OwnDocs's OLED monochrome palette (`#0D0D0F` / `#161618`) with subtle `#22C55E` emerald accents — no neon clutter or forced popups.
4. **Honesty Over Marketing:** Document any permission, dependency license, or edge-case limitation accurately.

## Local Setup & Verification

Requires **JDK 17+** (JDK 21 used in local builds) and Android SDK (`compileSdk 36`).

```powershell
# Run all unit tests and build debug APK
$env:JAVA_HOME = "D:\jdks\jbr-21"
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

Before opening a Pull Request:
- Ensure `:app:testDebugUnitTest` passes with **0 failures and 0 errors**.
- Add unit tests for any new parser, compressor, converter, or encryption logic.
- Test UI changes on a physical Android device or emulator when possible.
- Do **not** commit keystores (`.jks`), `local.properties`, or personal test documents.

## Security Issues
Please do not post security vulnerabilities publicly. Follow [SECURITY.md](SECURITY.md).
