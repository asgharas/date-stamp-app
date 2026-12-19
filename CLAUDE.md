# Dateback (date stamp app) — notes for agents

Kotlin + Jetpack Compose, single activity, minSdk 29, target/compile 36, package `com.luminalabs.datestamp`.
Versions mirror VibeCut (`asgharas/capcut-clone`): AGP 8.13, Kotlin 2.2.20, Compose BOM 2025.06.01,
Billing 8.0.0, play-services-ads 23.6.0 (UMP comes with it).

## Rules
- Commits are authored as Asghar only. No co-author or tool attribution lines.
- Stamping and date reading run on the device. INTERNET is for ads and Play Billing only.
- Never change the user's original photos. Output is a new copy saved through MediaStore.
- Ads: not greedy, and never in front of an important button. Three spots only:
  1. Banner under the photo strip on the Pick screen (only when photos are picked).
  2. Banner at the end of each editor panel (below the last control, 40 dp gap).
  3. Rewarded video, opt-in, on the unlock sheet: one video = one batch with Pro parts.
     No timer, no 24-hour unlock, nothing stored.
  No banners before the user's first saved batch (`Ads.hasSavedOnce`). No ads on the progress,
  done or unlock screens, or on any sheet. No interstitials. Pro removes every ad. The rewarded
  video is preloaded while a Pro part is in use, so "Watch a video" never waits.
  One-time Pro, low price ($1.99).

## Design
"Camera body", a 2000s compact digicam: brushed aluminium body, a dark LCD screen with
green-white on-screen text (OSD), engraved labels, raised keys, LEDs (orange = Pro or problem,
blue = ready), knobs with a detent click. Parts live in `ui/components/Digicam.kt` (Bezel, Osd,
LcdWindow, RoundKey, AluButton, GlossButton, LedDot, SegmentTrack, ScreenMenu, SlideSwitch,
BlockBar, AluSheet, Dock), `Knob.kt` (Knob, Rocker) and `Chrome.kt` (top bar, menu, snackbar).
Fonts: Saira Semi Condensed for UI, Michroma caps for engraved labels, DSEG7 for counters.
No stock Material 3 sliders, chips or cards. Primary actions are big labelled GlossButtons.

Knobs: drag or tap −/+; each step gives a haptic tick and a click (`Clicker`). The click plays
only with the ringer on normal (silent mode mutes it) and while the Click switch is on.

Motion tokens in `ui/components/Motion.kt` (ease-out 0.23,1,0.32,1; 120/180/280 ms; press
scale 0.97). Reduced motion (`rememberReducedMotion`) turns off blinking and slides.

## Layout
- `data/` — pure Kotlin, JVM-tested: EXIF date parsing, date choice (DateTimeOriginal >
  Digitized > DateTime > MediaStore DATE_TAKEN > modified), batch rules (100 max), LED text.
  `PhotoDateReader` is the Android reader.
- `stamp/` — pure Kotlin, JVM-tested: fonts, colours, effects, date styles, positions, frames,
  looks and settings (`StampModel`), stamp text (`StampText`), placement, frame geometry, decode
  budget, output names (`StampGeometry`). A setting is Pro if any part is (`needsPro`);
  `normalized()` fixes parts that do not fit together (e.g. a month name on a 7-segment font);
  `withoutPro()` swaps in the nearest free parts; `drawn()` prints in ink on paper frames.
  DSEG has no apostrophe or slash: `!` is a blank cell and the year tick is drawn by the renderer.
- `render/StampRenderer` — draws the stamp and frame on a Bitmap. Used for the preview and the output.
  `StampFonts` maps each font to its file and scales size by the font's measured "8" height.
- `ui/style/StampSample` — the small UI stand-in for a stamp (tiles, unlock sheet), same font files.
  `Cameras.kt` maps each look to a made-up camera (name, blurb, `MiniCamera` drawing).
  `StampLabels` holds the string ids for every font, colour, effect, format and position.
- `batch/` — `StampJob` (shared state: Idle / Running / Finished), `StampService` (foreground
  service; type mediaProcessing on 35+, dataSync below; startForeground called directly, not via
  ServiceCompat), `StampProcessor` (ImageDecoder full-res decode with heap budget, JPEG 95,
  EXIF copy with Orientation reset and new size, GPS only if kept, MediaStore IS_PENDING publish).
- `monetize/` — `Entitlements` (cached Pro flag), `PlayBilling` (product `datestamp_pro`),
  `Ads` (UMP consent, then MobileAds; `AdBanner(BannerSpot)`, first-save rule),
  `Rewarded` (preload, show once, IDLE/LOADING/READY/FAILED). Batch processing does not check
  Pro: the gate is in the UI (`App.kt`).
- `ui/App.kt` — shell. No nav library: StampJob state picks Progress/Done; otherwise Pick/Style.
  Screen transitions keyed by screen order (progress updates do not re-animate).
- `ui/pick`, `ui/style`, `ui/progress`, `ui/done`, `ui/pro` — the screens and `UnlockSheet`.
  Unlock flow (App.kt): Stamp with a Pro part and no Pro opens `UnlockSheet` with the batch held.
  Watch a video → the batch starts only if the video ran to the reward. Buy Pro → the held
  batch starts once Pro is confirmed. "Use a free camera instead" → `withoutPro()` on the
  editor settings, then the user checks the preview and taps Stamp again. From the menu or the
  done screen the same sheet opens without a batch (Pro only).
- `settings/StampPrefs` — last-used settings; still reads the first version's look/corner/size keys.

## Environment note
The cloud workspace that wrote this could not reach Google Maven (dl.google.com), so the Android
code was not compiled there. Only `data/` and `stamp/` were compiled and tested (plain JVM build).
Compile on a machine with the Android SDK and fix anything the compiler finds.
