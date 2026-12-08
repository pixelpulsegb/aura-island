# Contributing to Aura Island

Thank you for helping improve **Aura Island**! Please follow the guidelines below when opening issues or pull requests.

## Core Project Rules

1. **100% Offline Privacy**: Never add `android.permission.INTERNET`, analytics libraries, crash reporters, or network clients. Everything in Aura Island must operate strictly on-device.
2. **No Proprietary / Copyrighted Assets**: Any bundled sprites, icons, or audio/visual assets in the public repository must be original work compatible with the [MIT License](LICENSE).
3. **Accessibility & Material 3 Expressive Standards**:
   - Interactive controls must meet Android's `48dp` minimum touch-target size (`size(48.dp)` or `heightIn(min = 48.dp)`).
   - Text/icon foregrounds must maintain WCAG 2.1 AA contrast (`>= 4.5:1` for normal text, `>= 3:1` for large text/icons), and body/badge labels should stay `>= 11.sp`.
   - OLED overlay surfaces should keep animation work paused when media/timers/recordings are paused or when the screen is off.

## Local Development Setup

- **JDK**: 17
- **Android SDK**: `compileSdk = 35`, `minSdk = 31`, `targetSdk = 35`
- **Build & Test**:
  ```bash
  ./gradlew :app:testDebugUnitTest :app:assembleRelease
  ```
- Do not commit `local.properties`, `keystore.properties`, `*.jks`, `*.keystore`, or build artifacts (`*.apk`).

## Pull Request Checklist

- All existing unit tests pass and new engine/parser/pet logic includes unit tests.
- F-Droid metadata limits remain valid if editing `fastlane/metadata/android/en-US/` (`title <= 30`, `short_description <= 80`, `full_description <= 4000`, `changelogs/*.txt <= 500`).
- Zero lint errors or new warnings introduced.
