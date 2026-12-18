# Date Stamp — notes for agents

Kotlin + Jetpack Compose, single activity, minSdk 29, target/compile 36, package `com.luminalabs.datestamp`.
Versions mirror VibeCut (`asgharas/capcut-clone`): AGP 8.13, Kotlin 2.2.20, Compose BOM 2025.06.01,
Billing 8.0.0, play-services-ads 23.6.0 (UMP comes with it).

## Rules
- Commits are authored as Asghar only. No co-author or tool attribution lines.
- Stamping and date reading run on the device. INTERNET is for ads and Play Billing only.
- Never change the user's original photos. Output is a new copy saved through MediaStore.
- Ads: exactly 2 placements (MREC on the progress screen, banner at the foot of the done screen).
  No interstitials, nothing on the grid or look picker, none for Pro. One-time Pro, low price.

## Design
"Light table / contact sheet": warm paper ground with grain, black film strips with sprocket
holes, orange edge-print frame numbers, orange LED for the stamp and counters. Instrument Serif
(italic) for headings, IBM Plex Mono caps for labels, system sans for body. One dark screen
(progress, "darkroom"). Motion tokens in `ui/components/Motion.kt` (ease-out 0.23,1,0.32,1;
120/180/280 ms; press scale 0.97). Do not drift to stock Material looks.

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
- `ui/style/StampSample` — the small UI stand-in for a stamp (tiles, Pro sheet), same font files.
  `StampLabels` holds the string ids for every font, colour, effect, format and position.
- `batch/` — `StampJob` (shared state: Idle / Running / Finished), `StampService` (foreground
  service; type mediaProcessing on 35+, dataSync below; startForeground called directly, not via
  ServiceCompat), `StampProcessor` (ImageDecoder full-res decode with heap budget, JPEG 95,
  EXIF copy with Orientation reset and new size, GPS only if kept, MediaStore IS_PENDING publish).
- `monetize/` — `Entitlements` (cached Pro flag), `PlayBilling` (product `datestamp_pro`),
  `Ads` (UMP consent, then MobileAds; `AdBanner`, `AdRect` composables).
- `ui/App.kt` — shell. No nav library: StampJob state picks Progress/Done; otherwise Pick/Style.
  Screen transitions keyed by screen order (progress updates do not re-animate).
- `ui/pick`, `ui/style`, `ui/progress`, `ui/done`, `ui/pro` — the screens and the Pro sheet.
- `settings/StampPrefs` — last-used settings; still reads the first version's look/corner/size keys.

## Environment note
The cloud workspace that wrote this could not reach Google Maven (dl.google.com), so the Android
code was not compiled there. Only `data/` and `stamp/` were compiled and tested (plain JVM build, 62 tests).
Compile on a machine with the Android SDK and fix anything the compiler finds.
