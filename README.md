# EasyTouch

An offline, ad-free floating quick-action panel for Android, reimplemented with Kotlin, Jetpack Compose and Material 3.

## Features

- Kotlin + Jetpack Compose + Material 3 (Material You dynamic color on supported devices)
- No ads, analytics, telemetry, update checker, theme store, or network permission
- Edge-docked floating bubble with drag, snap-to-edge and position memory
- Restores the floating panel after reboot or app update when it was left enabled
- Configurable multi-page panel (up to 40 actions), 4×2 grid with page indicator
- System actions via AccessibilityService: Home, Back, Recents, notifications, lock screen, screenshot
- Volume and brightness subpanels, flashlight (no camera permission), app drawer with search and pinned app shortcuts
- Panel editor and app picker rendered inside the overlay, so they work even when background activity launches are restricted
- Follow-system / light / dark theme, haptics, smart placement
- English and Simplified Chinese; adapts to phones, tablets and wide car displays
- minSdk 28, target/compileSdk 36

## Download

Release APKs are intended to be attached to GitHub Releases; build artifacts and APKs are intentionally not committed to the repository. To build locally, see below.

## Build

Requirements:

- JDK 17+
- Android SDK Platform 36 (set `ANDROID_HOME` / `ANDROID_SDK_ROOT` or create `local.properties` with `sdk.dir=/path/to/android-sdk`)
- Toolchain versions are pinned in [`gradle/libs.versions.toml`](gradle/libs.versions.toml) (Gradle 8.14.3, AGP 8.13.2, Kotlin 2.3.21, Compose BOM 2026.03.00)

```bash
# Debug APK -> app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleDebug

# Unit tests and lint
./gradlew :app:testDebugUnitTest :app:lintDebug

# Minified release -> app/build/outputs/apk/release/ (app-release.apk when signed, app-release-unsigned.apk otherwise)
./gradlew :app:assembleRelease
```

Local release builds are unsigned unless the signing environment variables (`RELEASE_KEYSTORE_PATH`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`) are set. CI release builds are signed with repository secrets — see [Releasing](#releasing).

## Releasing

Pushing a tag matching `v*` (for example `v1.2.3`) triggers [`.github/workflows/release.yml`](.github/workflows/release.yml), which:

1. Runs unit tests and builds the R8-minified, resource-shrunk release APK.
2. Verifies the APK signature and renames it to `EasyTouch-<version>.apk`.
3. Generates `SHA256SUMS.txt` and publishes a GitHub Release with auto-generated release notes.

Configure the signing secrets in **Settings → Secrets and variables → Actions**:

| Secret | Description |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded release keystore file |
| `RELEASE_KEYSTORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_ALIAS` | Key alias |
| `RELEASE_KEY_PASSWORD` | Key password |

To create a keystore and encode it:

```bash
keytool -genkeypair -v -keystore release.jks -alias easytouch -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 release.jks
```

Keep `release.jks` local — `*.jks` is git-ignored. Bump `versionCode` and `versionName` in [`app/build.gradle.kts`](app/build.gradle.kts) before pushing the tag.

## Usage

1. Install the APK.
2. Grant **Display over other apps**.
3. Grant the **Accessibility service** (required for Home / Back / Recents / notifications / lock screen / screenshot).
   - On Android 13+ sideloads, if Android blocks the toggle, open **App info → ⋮ → Allow restricted settings** first.
4. Turn on **Floating panel**.
5. Leave EasyTouch: the bubble appears at the screen edge. Tap it to open the panel, or long-press for the configured action.

Once the floating panel has been enabled, EasyTouch restores it after a reboot or app update. After a fresh install (or a force stop), open the app once first — Android does not deliver boot broadcasts until then. On some OEM or car ROMs you may also need to allow EasyTouch in the system's auto-start / background whitelist.

The panel is fully editable: add, remove and reorder up to 40 actions, including app shortcuts picked from the installed-app list. Brightness editing requests **Modify system settings** only when you open the brightness subpanel.

## Privacy & permissions

Only the permissions the panel actually uses are declared:

- `SYSTEM_ALERT_WINDOW` — floating bubble and overlay panel
- `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` — keeps the overlay service alive
- `POST_NOTIFICATIONS` — foreground-service notification
- `RECEIVE_BOOT_COMPLETED` — restores the floating panel after reboot if it was left enabled
- `VIBRATE` — haptic feedback
- `WRITE_SETTINGS` — optional, brightness subpanel only
- Accessibility service (`BIND_ACCESSIBILITY_SERVICE`) — system actions

There is **no** `INTERNET` permission, no third-party SDK, and no data collection. Settings are stored locally with DataStore.

## Project structure

```
.
├── .github/
│   └── workflows/
│       └── release.yml                     # tag-triggered release build and publish
├── app/
│   ├── src/main/java/dev/luna/easytouch/   # Kotlin sources (overlay, actions, data, UI)
│   ├── src/main/res/                       # resources, vector icons and strings
│   ├── src/test/                           # JVM unit tests
│   └── build.gradle.kts
├── docs/
│   ├── DESIGN.md                           # product and interaction specification
│   ├── ANALYSIS.md                         # analysis of the original APK and design decisions
│   ├── VERIFICATION.md                     # build, test and verification reports
│   └── icon-preview/                       # launcher icon and bubble previews
├── gradle/
│   ├── libs.versions.toml                  # dependency version catalog
│   └── wrapper/                            # Gradle wrapper
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── LICENSE
└── README.md
```

Generated or local-only content is ignored by Git: `local.properties`, build directories (`build/`, `.gradle/`, `.kotlin/`), IDE files, signing keys, release artifacts (`dist/`), and `analysis/`.

## Documentation

- [Design specification](docs/DESIGN.md)
- [Original APK analysis](docs/ANALYSIS.md)
- [Build and verification report](docs/VERIFICATION.md)

## Notes

- This is a separate package (`dev.luna.easytouch`). It can coexist with the original `com.shere.assistivetouch`; if both are installed, disable/uninstall the original's accessibility service to avoid two floating bubbles.
- The build uses the Tencent Gradle distribution mirror and Aliyun Maven mirrors in `gradle/wrapper/gradle-wrapper.properties` and `settings.gradle.kts`. Switch them to the official sources if they are slow or unreachable in your environment.

## Disclaimer

This is an unofficial, independent reimplementation for personal and educational use. It is not affiliated with, endorsed by, or connected to the original EasyTouch developer. "EasyTouch" and the original app's name and artwork belong to their respective owners. No original APK or reverse-engineered code is distributed in this repository; the launcher icon and floating bubble are vector redraws inspired by the original app's artwork.

## License

This project is licensed under the [MIT License](LICENSE).
