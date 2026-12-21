# Build and verification report

Date: 2026-12-08

> 说明：以下为开发过程中的构建与验证记录。`dist/*.apk` 与 `analysis/` 不随仓库分发；发布用 APK 请通过 GitHub Releases 提供。

## Toolchain

- JDK: OpenJDK 21.0.13
- Gradle 8.14.3 (wrapper distribution via Tencent mirror)
- Android Gradle Plugin 8.13.2
- Kotlin 2.3.21; Compose compiler plugin 2.3.21
- Compose BOM 2026.03.00 → Compose UI 1.10.5, Material3 1.4.0
- compileSdk 36, targetSdk 36, minSdk 30
- Android SDK: platform 36, build-tools 36.0.0 (AGP also installed build-tools 35.0.0)

The latest Compose BOM 2026.12.00 / AndroidX 2026.12 releases require compileSdk 37 and AGP 9.1+, which is beyond the installed AGP/compileSdk. The project uses the newest stable set compatible with compileSdk 36 (Material3 1.4.0) and keeps the M3 design system; this is an intentional dependency pin, reflected in lint's `GradleDependency` warnings.

## Build results

| Task | Result |
|---|---|
| `:app:assembleDebug` | SUCCESS |
| `:app:assembleRelease` (R8 + resource shrinking) | SUCCESS |
| `:app:testDebugUnitTest` | SUCCESS — 4 tests, 0 failures |
| `:app:lintDebug` | SUCCESS — 0 errors, warnings only |
| `:app:lintVitalRelease` | SUCCESS |

Artifacts:

- `dist/EasyTouch-1.0.0.apk` — release, R8-minified, **2.9 MB**, signed with the machine's Android debug key (APK Signature Scheme v3) for sideloading.
- `dist/EasyTouch-1.0.0-debug.apk` — debug, **62 MB** (includes the full material-icons-extended set; not minified).
- `app/build/outputs/apk/release/app-release-unsigned.apk` — unsigned release.
- `app/build/outputs/mapping/release/mapping.txt` — R8 mapping.

Signed release SHA-256:

```
5563a7b948121186fc24463a79cd08a3af2b131c9a9dfebac81935260ebb5de7  dist/EasyTouch-1.0.0.apk
```

## APK declaration check

```
package: dev.luna.easytouch  versionName 1.0.0  compileSdk 36
minSdkVersion: 30
targetSdkVersion: 36
permissions:
  SYSTEM_ALERT_WINDOW
  FOREGROUND_SERVICE
  FOREGROUND_SERVICE_SPECIAL_USE
  POST_NOTIFICATIONS
  VIBRATE
  WRITE_SETTINGS
  (AndroidX-injected DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION)
```

There is **no INTERNET permission**, no CAMERA, no storage, no contacts, no location, no phone/SMS, and no third-party SDK permission. The original APK declared 100+ permissions; this build declares only what the floating panel uses.

## Behavior covered by static/build verification

- Manifest: overlay foreground service (specialUse), accessibility service bound with `BIND_ACCESSIBILITY_SERVICE`, no exported helper components.
- Accessibility config: `canRetrieveWindowContent=false`, event type window-state only, screenshot capability declared.
- DataStore repository serializes panel items; panel defaults are two pages of eight actions.
- Unit tests: default panel size/uniqueness, app shortcut identity, max limit/pages.
- R8 release build completes with serialization keep rules and Compose/AndroidX consumer rules; `lintVitalRelease` has no fatal issues.

## Runtime verification

Emulator: Android Emulator 37.3.10, API 36 google_apis x86_64 system image, Pixel 6 AVD, 1080×2400 @ 420 dpi, KVM, software GPU.

The signed release was installed and exercised. Verified with runtime screenshots:

- **Main screen** (`home.png`): Material 3 large top bar, dynamic color status card, all three permissions On, 16-action preview, Edit panel button; no clipping at 1080×2400.
- **Floating bubble** (`bubble.png`): appears at the right screen edge after leaving EasyTouch; correct size, tonal color, four-dot glyph and shadow; no launcher overlap.
- **Quick panel** (`panel.png`): 4×2 grid, two pages with dot indicator, header edit/close, Edit panel footer; screen-edge clamping observed.
- **Volume subpanel** (`volume.png`): Media/Ringer/Alarm/Call sliders with percentages and mute buttons; panel resizes and re-anchors.
- **App drawer** (`app-drawer.png`): translucent bottom sheet, search field, 18 launchable apps in a 4-column grid, rounded icons, close action; bubble disappears while an EasyTouch Activity is foreground.
- **Panel editor** (`panel-editor.png`): Page 1/Page 2 groups, action rows with up/down/delete, "Requires accessibility" hints, 40-action limit copy, Reset and Add action entry points.
- Edge-to-edge insets, navigation bar and panel scrim behaved correctly; the search field was rendered but keyboard/IME behavior was not exercised. No app crash or ANR occurred in logcat during these flows.

### System action caveat (emulator artifact)

The accessibility service was enabled and bound (`dumpsys accessibility` showed `Bound services: EasyTouch actions`). Tapping Home/Recents in the panel produced the app's failure toast, and the system log showed:

```
E/SystemActionPerformer: canceled PendingIntent for global action Home
E/SystemActionPerformer: android.app.PendingIntent$CanceledException
```

This is a **system-level PendingIntent cancellation** in the emulator's accessibility service, triggered after the emulator's SystemUI ANR was force-stopped during cold-boot testing. It is not an app-side null service: the app received a real `false` from `performGlobalAction` and reported it. A clean reboot was attempted, but the emulator's display did not recover (black frame while the app held focus), so the system actions could not be re-confirmed on this emulator. They should be validated on a physical device or a healthy emulator; the implementation uses the documented `AccessibilityService.performGlobalAction` calls.

The runtime screenshots were captured with the pre-final 98% panel opacity. The final build defaults to 100% to remove the slight launcher ghosting visible through the panel in `panel.png` / `volume.png`; layout and behavior are otherwise identical. The final APK was rebuilt, unit-tested, shrunk, and re-signed after that change.

## Lint notes

Full lint output: `app/build/reports/lint-results-debug.html`.

Non-fatal warnings:

- Newer AndroidX/Compose versions exist but require AGP 9.1/compileSdk 37; intentionally pinned.
- `enableOnBackInvokedCallback` is API 33+ (harmless on min 30).
- `Configuration.screenWidthDp` is discouraged in favor of `LocalWindowInfo` (cosmetic).
- `getIdentifier` fallback for system-bar dimensions (only used when WindowMetrics insets are unavailable).
- Plural candidates for a few count strings (English-only grammar warning; strings are localized in English and Chinese).

No lint errors, no missing translations, no unused permission findings.

## 1.1.0 update (2026-12-09)

Changes verified on the API 36 emulator (1080×2400 @ 420 dpi, and 1920×720 @ 160 dpi for the car layout):

- About card now matches the width of the other cards and only shows EasyTouch + version.
- Panel edit (header icon and footer button) opens the editor inside a focusable full-screen overlay instead of launching an Activity. This bypasses MIUI/HyperOS and Android 14+ background activity launch restrictions.
- The Apps tile opens the app drawer in the same overlay. Selecting an app launches it while the overlay is visible (and prefers the accessibility-service context when available).
- Panel editor now embeds a searchable installed-app picker; app shortcuts are added, persisted, and shown with their real icons.
- Main screen, panel, editor and app drawer adapt to wide/short car displays. The main and editor top bars are centered to the same max width as the cards.
- App icon and floating bubble now use an AssistiveTouch-style ring + four dots glyph; legacy PNG launcher icons were added alongside the adaptive icon.
- 1920×720 screenshots confirmed: centered main content, 400 dp panel fully on screen, full-width app drawer with 8 columns, no clipping.

Build results:

- `:app:testDebugUnitTest` — SUCCESS (4 tests).
- `:app:assembleRelease` — SUCCESS (R8 + resource shrinking, `lintVitalRelease` passed).
- `dist/EasyTouch-1.1.0.apk` — signed with the debug key, 2.9 MB, SHA-256 `54a750ba01ebbe8edd52bd5aa8ac056760af0a55f20676469dc8899fbf037b8e`.
- Emulator runtime checks: editor opened from the panel, added a Calendar shortcut, returned to the panel, opened the Apps drawer, launched Calendar, and re-rendered correctly after the release install.


## 1.2.0 update (2026-12-09)

Visual refresh requested by the owner: the launcher icon becomes an original design, while the floating bubble comes from the original EasyTouch APK.

### Floating bubble

- Source asset: `analysis/apktool/res/drawable-xhdpi/btn_assistivetouch.png` (96×96) from `easytouch_297964.apk`. The asset is a white disc with a soft grey rim and baked drop shadow — it has **no four-dot glyph**; the previous four-dot bubble was our own drawing.
- Redrawn as a scale-free Android vector drawable, `app/src/main/res/drawable/ic_bubble.xml`: one circle whose fill is a 38-stop radial gradient sampled from the original's measured radial RGBA profile.
- `BubbleView` now draws this vector instead of the old ring + four dots. Removed the palette/active colour and 45° rotation; the bubble keeps only the press scale (0.94) and haptics. `active` still switches the accessibility description.
- `bubbleDiameter` is the visible ball diameter; the 96px asset's visible ball spans 75px, so the view/window is scaled by 96/75 (52dp ball → 66.6dp window). The overlay window size formula was updated to match, so positioning/snapping behave as before.
- Fidelity check: the vector was rendered at 96×96 with librsvg and compared with the original over white / dark / mid-grey backgrounds: mean per-channel error 1.09 / 1.83 / 1.47, p95 5.17 / 10.15 / 7.24. The remaining error is the original's palette/dither noise and its slightly asymmetric rim.
- Side-by-side preview: `docs/icon-preview/bubble-original-vs-vector.png`.

### Launcher icon

- New adaptive icon: mineral teal background (#006A60), light-mint quick-action panel (#9DF2E4) with three dark-teal action dots (#005048), and a white floating orb with a fine rim and soft shadow. The dots are on the panel, not on the orb.
- `ic_launcher_foreground.xml` and `ic_launcher_monochrome.xml` (the monochrome layer cuts the three dots and a circular notch as holes, so the orb keeps a 2.5dp gap in themed-icon mode).
- Legacy density PNGs for `ic_launcher` / `ic_launcher_round` were regenerated from the same design. The release build's resource shrinker keeps only the adaptive icon for minSdk 28.
- Previews: `docs/icon-preview/launcher-full.png` (unmasked) and `launcher-masked.png` (72dp circle mask).

### Build results

- `:app:testDebugUnitTest` — SUCCESS (4 tests).
- `:app:assembleDebug` — SUCCESS.
- `:app:assembleRelease` — SUCCESS (R8 + resource shrinking, `lintVitalRelease` passed).
- `dist/EasyTouch-1.2.0.apk` — signed with the debug key, 2.9 MB, SHA-256 `622fc48a3d3ffb25afe3c3f6ee0b870421341ddcf53c72370982d8a41442e607`.
- `dist/EasyTouch-1.2.0-debug.apk` — 62 MB, SHA-256 `eea67c178903e6d9f3c7b304a37fcc208b737d4ddaf6fc8feca21cbb2c4ffc64`.

This round changed rendering resources/code only; the 1.1.0 runtime flows were not re-run on the emulator. The bubble vector and icon are worth a visual check on a real device after installing 1.2.0.



## 1.2.1 update (2026-12-10)

Owner feedback: use the original EasyTouch launcher icon from the APK, keep the floating bubble unchanged, fix the app-list flicker, and fix main-screen alignment.

### Launcher icon

- The self-designed 1.2.0 orb/panel icon was removed. The launcher icon now uses the original `easytouch_297964.apk` artwork: `res/mipmap-xxxhdpi/ic_launcher.png` (192×192, dark rounded square + grey-blue ring + white button).
- The artwork is upscaled to 384×384 as `drawable-nodpi/app_icon_original.png` and used as the adaptive-icon foreground with 18dp insets (72dp of the 108dp layer), so the original white button/ring keep their proportions inside the launcher mask. The adaptive background is the original base colour `#2E3539`.
- `ic_launcher_monochrome.xml` is the matching ring + disc silhouette. `ic_notification.xml` now uses the same ring + disc instead of the old four-dot glyph.
- Legacy density PNGs were removed: minSdk 28 always uses the adaptive icon. The redundant 1.2.0 designed-icon vectors were removed; the About card now shows the original app icon, and the status card shows the actual `ic_bubble` as a PNG mark.
- Lint's launcher-shape/duplicate-icon warnings are gone.

### App-list flicker

- `AppDrawerScreen` no longer auto-focuses the search field or calls `keyboard.show()` when it opens. Inside the `TYPE_APPLICATION_OVERLAY` editor window that focus request made the system alternate the drawer with Home. Tapping the search field still opens the keyboard.
- The overlay UI window now uses `SOFT_INPUT_ADJUST_NOTHING` and relies on Compose `imePadding()`; `PanelEditorActivity` uses `windowSoftInputMode="adjustResize"`. The previous resize behaviour could re-lay out the overlay repeatedly.
- `openOverlayUi` now ignores a duplicate open of the same page instead of removing and re-adding the window.
- The app drawer count shows “Loading” until the app list is ready instead of briefly showing 0; a failed package query falls back to an empty list instead of loading forever.
- Drawer columns/landscape detection now use `LocalWindowInfo.containerSize` instead of the device configuration, which is correct in split-screen.

### Main-screen and UI alignment

- Permission rows: the action button/check icon and the Required/Optional label are now in a fixed 88dp trailing slot, so Allow / Open settings / notification actions line up. The title and description get the full remaining width; granted rows show only the check icon.
- The permission section is hidden when all three permissions are granted (matches the design spec).
- Panel preview: the first eight icons are centred in four equal columns instead of being packed at the left edge.
- Behaviour card: the long-press row no longer has a leading icon, so its title aligns with the smart-placement/haptics titles.
- Status card: title uses `titleMedium` and can wrap to two lines on narrow/large-font devices; it previously ellipsized.
- Panel card: removed the duplicate “Panel” title (the section header already provides it); the action count remains.
- About card: shows the original app icon.
- Unused strings and the unused `Theme.EasyTouch.Drawer` style were removed; permissions URI creation uses the KTX `toUri()`.

### Build results

- `:app:testDebugUnitTest` — SUCCESS (4 tests).
- `:app:assembleDebug` — SUCCESS.
- `:app:assembleRelease` — SUCCESS (R8 + resource shrinking, `lintVitalRelease` passed).
- `:app:lintDebug` — 0 errors, 20 warnings (dependency versions pinned for compileSdk 36; plural suggestions; `mipmap-anydpi-v26` folder qualifier; `getIdentifier` fallback; API-33/30 manifest attributes).
- `dist/EasyTouch-1.2.1.apk` — signed with the debug key, 3.0 MB, SHA-256 `53aee48219d76c142ac2781da18747db81804a53da0f4289531537a0d6fd6e80`.
- `dist/EasyTouch-1.2.1-debug.apk` — 62 MB, SHA-256 `f28c93935528bff81c10e9f5758c899d0051904373ce3ef3f47ce88a1fd3b1f8`.

The 1.2.0 launcher-icon design is superseded by this section; the 1.2.0 floating-bubble vector remains. The app-list flicker and UI layout changes were build/static verified; a physical-device pass is recommended for the overlay/IME interaction.

## 1.2.2 update (2026-12-13)

Owner feedback: the launcher icon and floating bubble still did not match `easytouch_297964.apk`; the ring read as too large with too little padding.

### Measurements from the original APK

- Launcher icon (`res/mipmap-xxxhdpi/ic_launcher.png`, 192×192): ring outer diameter 149px = 77.6% of the icon, white button 118px = 61.5%, centre at 96px. That leaves 22px (11.5%) of base colour outside the ring. The ring band is #616A6F; the button is #F3F3F3; the base is #2E3539.
- Floating bubble (`res/drawable-xhdpi/btn_assistivetouch.png`, 96×96): the opaque ball (white core plus rim) spans 76px = 79.2%; the white core spans 64px = 66.7%. The remaining 10px on each side is the soft rim/shadow margin.

### Launcher icon

- The 1.2.1 inset of the whole 192px artwork at 72dp filled the 72dp bleed area. On launchers that use the 66dp adaptive-icon safe zone this cropped the ring to 84.7% of the visible icon with only ~7.6% padding, which is the oversized ring the owner saw.
- `ic_launcher_foreground.xml` is now a vector trace of the original ring/button, not an inset PNG. It is centred in the 108dp layer at the 66dp safe-zone size: ring outer radius 25.61dp (51.22dp diameter), white button radius 20.28dp (40.56dp diameter), colours #616A6F / #F3F3F3. The adaptive background stays #2E3539.
- Result: on a 66dp mask the ring is 77.6% of the visible icon (exactly the source proportion, 11.2% padding); on a 72dp mask it is 71.1% (14.5% padding), so the extra breathing room is visible without changing the artwork's internal geometry.
- `ic_launcher_monochrome.xml` uses the same outer/inner radii (25.61dp / 20.28dp) and a 19.28dp centre disc, keeping the 1dp themed-icon gap.
- Previews regenerated: `docs/icon-preview/launcher-full.png` (108dp layer) and `launcher-masked.png` (cropped to a 72dp circular mask).

### Floating bubble

- The vector itself was already pixel-identical to the source: at 384px the original and vector both measure 324px of faint shadow, 298px of rim (alpha>100), 262px of mid-alpha and 254–256px of white. The regenerated side-by-side preview on a neutral background confirms it.
- One real scale error was fixed: the opaque ball is 76px, not 75px. `BubbleView.DRAWABLE_SCALE` is now 96/76, so a configured 52dp ball is exactly 52dp on screen instead of 52.7dp. The extra 0.7dp matters because the bubble sits against the screen edge.
- `docs/icon-preview/bubble-original-vs-vector.png` was regenerated with correct alpha so the original is no longer composited on black.

### Build results

- `:app:assembleDebug` — SUCCESS.
- `:app:assembleRelease` — SUCCESS (R8 + resource shrinking, `lintVitalRelease` passed).
- `dist/EasyTouch-1.2.2.apk` — signed with the debug key (v3 scheme), 3.0 MB, SHA-256 `db6d841dcc79d93c2a139cac9aa218d056d5fe1f180a7dbdf5ed9f9f5b0239f5`.
- `dist/EasyTouch-1.2.2-debug.apk` — 62 MB, SHA-256 `caea5bdab9627060828e44efd4a28fd5df43c38794010f77d1373172e131508c`.

The launcher icon was verified structurally in the built APK (foreground = the 108dp vector, no inset, monochrome = the matching ring/disc). A physical-device pass with both a 66dp and a 72dp launcher mask is still recommended.

## 1.2.4 update (2026-12-21)

- Version bumped to `1.2.4` (`versionCode` 7).
- Added `RECEIVE_BOOT_COMPLETED` and `BootReceiver`, handling `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED` and the vendor `QUICKBOOT_POWERON` action.
- The receiver restores `OverlayService` only when the persisted `serviceEnabled` flag is true, so a fresh install or a user-disabled panel stays off.
- `:app:testDebugUnitTest` — SUCCESS (15 tests, 0 failures).
- `:app:lintDebug` — 0 errors, 13 warnings (no new warnings from the boot receiver or manifest).
- `:app:assembleDebug` — SUCCESS.
- Not yet verified on a physical Android 9 head unit; OEM boot whitelists and sleep-vs-reboot behaviour vary by device.
