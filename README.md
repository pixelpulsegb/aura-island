<div align="center">

<img src="fastlane/metadata/android/en-US/images/featureGraphic.png" alt="Aura Island Hero Banner" width="760" />

# Aura Island

**Material 3 Expressive Dynamic Island for Android 12+ — 11 live card integrations, multi-activity split pill, inline quick-reply, foldable & Material You support, plus 14 Pixel & Plush Chibi pet companions with unlockable Cozy Rooms, a 3-shelf visual Shop, and 3 mini-games.**

[![Android 12+](https://img.shields.io/badge/Android-12%2B%20(API%2031--35)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/about/versions/12)
[![Kotlin & Jetpack Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![100% Offline](https://img.shields.io/badge/Privacy-100%25%20Offline%20(No%20Internet)-4ADE80?style=flat-square)](#privacy--permissions)
[![License: MIT](https://img.shields.io/badge/License-MIT-D0BCFF?style=flat-square)](LICENSE)

</div>

---

> [!NOTE]
> **Shamelessly built completely with AI** — I had the idea and guided the design, features, and testing, with zero prior coding experience. Bug reports, code reviews, and PRs from Android devs are very welcome!

## Screenshots

| Home & Live Island | Cozy Pet Room | Visual Pet Shop & Try-On | Cards, Rules & Gestures | Look & Cutout Tuner |
| :---: | :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" alt="Home Dashboard and Live Island" width="180" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" alt="Cozy Pet Room with Plush Chibi Pet" width="180" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" alt="Redesigned 3-Shelf Visual Pet Shop and Try-On Preview" width="180" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" alt="Cards, Rules, and Gestures Hub" width="180" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" alt="Look and Cutout Tuner" width="180" /> |

---

## Installation

- **GitHub Releases**: Download the latest signed `AuraIsland-v*.apk` from the **Releases** page and install on any Android 12+ (`API 31+`) device.
  - **Android 13+ / GrapheneOS Sideload Tip**: If **Accessibility Overlay** or **Notification Access** is greyed out (*"Controlled by Restricted Setting"*), tap a blocked toggle once, open **Settings -> Apps -> Aura Island -> ⋮ (top right, or bottom of App Info on GrapheneOS) -> Allow restricted settings**, then return to Aura Island and enable both toggles.
- **Obtainium**: Point Obtainium at this GitHub repository URL to track and verify signed releases directly.
- **IzzyOnDroid / F-Droid**: Ready with Fastlane metadata (`fastlane/metadata/android/en-US/`) and clean source builds (`dependenciesInfo` disabled).
- **Build from Source**: See [Building & Running](#building--running).

---

## Core Features

- **Material 3 Expressive Dual-Window Overlay**: Zero-flicker dual-window architecture (`CARDS_ONLY` + `PILL_ONLY`), spring-physics pill morphing (`ExpressiveMotion`), off-main `Palette` accent extraction from album art, status-bar-safe 4-icon clearance, and 5 tactile haptic patterns.
- **11 Live Card Integrations**:
  - **Media Player**: Play/pause, skip, live elapsed-time tracking across close/reopen, wavy squiggly seekbar, spinning vinyl art, multi-app swipeable carousel, and album-art dynamic colors.
  - **Notifications**: Minimized/expanded modes, non-intrusive Tap-to-Reply `RemoteInput` quick-reply with predictive Back dismiss, per-app allowlist with search, silent/low-importance filtering, custom auto-collapse timer, and swipe-to-dismiss.
  - **Clock & Timers**: Live countdown & stopwatch in both compact pill and expanded card (syncs paused state cleanly without resetting).
  - **Turn-by-Turn Navigation**: Google Maps, Waze, OsmAnd, and HERE WeGo.
  - **Charging & Battery**: AMOLED-safe pulsing & shimmering perimeter edge progress ring that automatically dims when full or held at an 80% charge limit, plus a live liquid-wave charging card and dismissible **Done Charging** status until unplugged.
  - **Flashlight**: Torch status + Android 13+ (`API 33+`) granular brightness slider.
  - **Progress Indication**: Downloads, app installs, uploads, and file copies.
  - **Voice Recording**: Google Recorder / Voice Note live elapsed timer & waveform.
- **Shizuku & Shevery Support**: Optional non-root elevated integration (`moe.shizuku.privileged.api` and `com.hamondev.shevery`) inside the **Guided 3-Step Setup** drawer for one-tap permission setup, suppressing duplicate stock heads-up banners, and hiding status bar notification clutter.
- **Gestures & Shortcuts**: Configurable single-tap & long-press shortcuts (Screenshot, Flashlight, Sound/Vibrate/Silent cycle, Volume/Brightness quick controls, Media Switcher, Assistant, Open Active App, Launch Selected App, Lock Screen) plus **Auto-hide paused media after** (`10s` / `30s` / `60s` / `5m` / `Never`) inside the unified **Cards** hub (`Integrations | Rules | Gestures`).
- **Look & Cutout Tuner**: Customize your **Pill Outline Color** (*Charging Only*, *Dynamic Accent*, *Off*, with curated swatches & `1dp`/`1.5dp`/`2dp` thickness), pure-black OLED mode, burn-in protection, **Light Top Bar** cutout calibration guide, fine-tune X/Y offset, cutout width, height, and corner radius with `1dp` `-`/`+` precision buttons, one-tap **Auto-Detect Display Cutout**, portrait/landscape/foldable profiles, **Material You** `<monochrome>` themed launcher icon, and **3 Launcher App Shortcuts** (*Pet Room*, *Look & Cutout*, *Live Cards*).

## Upgrades Built On Top

1. **Multi-Activity Split Pill**: Displays two active live activities side-by-side. Swipe horizontally across the capsule to cycle through stacked cards.
2. **Bluetooth Earbuds Battery Popup & Quick Audio Output Switcher**: Detects Bluetooth connections, reads battery level, and provides quick route controls + system Media Switcher launch.
3. **Smart Context Rules**: Automatically hides on screen-off, lock screen (optional), fullscreen videos, landscape mode, or games (`ApplicationInfo.CATEGORY_GAME`), respects Do Not Disturb / Focus mode, and supports **per-app custom accent colors**.
4. **Extensible Custom Card API & Pinned Quick Notes**: Pin persistent notes directly to the island, or push and partially update live cards from Tasker, MacroDroid, Termux, or ADB.
5. **Built-in Island Pet Companion (Optional Toggle)**:
   - **Two Placement Modes & Visual Styles**: **Perched on Pill** or **Inside Pill**, with a **Pixel / Real** toggle switching every companion between 12x10 crisp pixel sprites and **Plush Chibi** smooth-vector art with flush hat placement.
   - **Card Interactions & Hand-off**: Strictly one pet on screen at a time, smoothly leaping from the pill into the topmost expanded card (DJ headphones on Media, golden surfboard on the Charging wave) and returning cleanly on collapse.
   - **14 Companions, 12 Accessories & 4 Room Habitats**: 14 unlockable species (*Mochi Cat*, *Yuzu Shiba*, *Pip Axolotl*, *Kitsune Fox*, *Boba Panda*, *Mallow Bunny*, *Pingu Penguin*, *Matcha Frog*, *Maple Red Panda*, *Biscuit Corgi*, *Nori Otter*, *Ignis Dragon*, *Hoot Owl*, and *Nova Star Slime*), 12 hats & accessories (*Cozy Beanie*, *Tiny Crown*, *Cool Shades*, *Aurora Halo*, *Party Hat*, *Bow Tie*, *Chef Hat*, *Cozy Scarf*, *Flower Crown*, *Pirate Patch*, *Wizard Hat*, *Headphones*), and **4 Cozy Room Habitats** (*Cozy Bedroom*, *Sunlit Desk*, *Starlight Rooftop*, *Moonlit Pond*) rendered natively on Compose Canvas.
   - **3-Shelf Visual Pet Shop & Try-On Preview**: Browse **Pets**, **Hats**, and **Rooms** in visual shelves/carousels with live **Try-On Preview** and **Buy** confirmation inside both Pet Studio and the Pop-Out Pet Hub, backed by a rebalanced coin economy across steps, care, and mini-games.
   - **Step Tracking & Streaks**: Reads live steps via hardware `TYPE_STEP_COUNTER` and syncs earlier steps + 7-day streak history via native Android 14+ **Health Connect** (`READ_STEPS`), earning coins, XP, level-ups, and celebratory Island milestone popups.
   - **Cozy Pet Room & 3 Mini-Games**: Care for your pet in the **Cozy Pet Room** (gentle never-dies *Feed* 3-bite frosted cookies, *Pet* animated petting hand & hearts, *Play/Wake*, *Clean*, *Sleep* loop with bouncing floor toys) and play 3 built-in mini-games (**Island Jump**, **Treat Catch**, **Star Tap**) directly inside the Pop-Out Pet Hub or Pet Studio.

---

## Public Custom Card API (Tasker / MacroDroid / Termux / ADB)

Any app or automation tool can push or update live interactive cards on Aura Island via standard Android broadcasts (`CustomCardReceiver`). Enable/disable the API or set an optional secret token inside **Cards -> Extensible Custom Card API**.

### Broadcast Actions
| Action | Description |
| --- | --- |
| `app.auraisland.ACTION_SHOW_CARD` | Show a new live card (or replace one with the same `id`) |
| `app.auraisland.ACTION_UPDATE_CARD` | Partially update an existing card (preserves omitted fields) |
| `app.auraisland.ACTION_DISMISS_CARD` | Remove a card by its `id` |

### Intent Extras
| Extra Key | Type | Required | Description |
| --- | --- | --- | --- |
| `id` | `String` | Recommended | Unique card identifier (defaults to `"default"`) |
| `title` | `String` | Yes on `SHOW` | Main headline displayed on the card |
| `subtitle` | `String` | No | Secondary status line |
| `badge` | `String` | No | Compact tag badge (e.g. `"CI"`, `"HOME"`, `"3D"`) |
| `progress` | `Int` (`0..100`) | No | Renders a live progress bar & percentage |
| `accent_color` | `String` (`#RRGGBB`) | No | Hex accent tint (defaults to `#CE93D8`) |
| `action_uri` | `String` | No | Optional URI opened when tapping the card action button |
| `duration_ms` | `Long` or `Int` | No | Auto-dismiss timer in milliseconds (omit to keep persistent) |
| `token` | `String` | If configured | Must match the optional secret token set in Aura Island |

### Examples

Show / update a card via ADB:
```bash
adb shell am broadcast -a app.auraisland.ACTION_SHOW_CARD \
  --es id "deploy_prod" \
  --es title "Deploying v1.0.0" \
  --es subtitle "CI pipeline running..." \
  --es badge "CI" \
  --ei progress 72 \
  --es accent_color "#CE93D8" \
  --es action_uri "https://github.com" \
  --el duration_ms 10000
```

Dismiss a custom card:
```bash
adb shell am broadcast -a app.auraisland.ACTION_DISMISS_CARD --es id "deploy_prod"
```

---

## Privacy & Permissions

- **100% Offline**: Aura Island does **not** request `android.permission.INTERNET`, contains zero analytics or telemetry SDKs, and sends zero data off your device.
- **On-Device Storage**: All preferences, notification rules, Health Connect step totals, and Island Pet progress stay privately on-device in Jetpack `DataStore`.
- **Accessibility & Notification Access**: Used strictly on-device to render the cutout overlay window, detect fullscreen/landscape state, and mirror active notifications, timers, navigation, and media controls.

## Building & Running

- **Requirements**: JDK 17, Android SDK 35 (`compileSdk = 35`, `targetSdk = 35`, `minSdk = 31`).
- Run unit tests and build the release APK (`keystore.properties` is optional; builds fall back cleanly to debug signing when absent):
  ```bash
  ./gradlew :app:testDebugUnitTest :app:assembleRelease
  ```
- On your device (Android 12+), open **Aura Island**, try the built-in **Interactive Test Playground** and **Island Pet Studio** immediately, then grant **Accessibility Overlay**, **Notification Access**, and (optionally) **Health Connect Steps** / **Physical Activity** from the Home checklist to run system-wide over your camera cutout.

## Contributing & License

- Contributions, bug reports, and new open-source pixel pets are welcome — see [CONTRIBUTING.md](CONTRIBUTING.md).
- Released under the [MIT License](LICENSE).
