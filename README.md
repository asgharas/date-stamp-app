# Dateback

Play title: **Dateback: Date Stamp on Photos** (30 characters, the Play limit). Package id stays `com.luminalabs.datestamp`.

Android app by Lumina Labs. Puts the real taken-date on photos the user already has,
in the style of a film camera's date back. Stamping runs on the phone; photos are never uploaded.

## Flow

The app looks and works like a 2000s compact digital camera: aluminium body, LCD screen,
knobs with a click.

1. **Photos**: pick up to 100 photos (system photo picker or "Share to Dateback").
   Each photo shows the date that will be stamped, and flags estimated or missing dates.
2. **Editor**: a live preview on the user's own photos, drawn by the same renderer
   that makes the final file (A/B shows the photo without the stamp), and four tabs:
   - **Camera**: 19 cameras (9 free, 10 Pro). A camera sets font, colour, effect, date format and frame.
   - **Stamp**: 17 fonts (8 free, 9 Pro); 15 colours (7 free, 8 Pro) plus any mixed colour (Pro);
     effects glow, soft, shadow, flat (free) and bloom, outline, label (Pro) with strength;
     8 date formats, 3 orders, time off / with date / only, 12-hour clock; 9 positions, size, edge.
   - **Frame**: none (free); white print border, instant print, film negative (Pro).
   - **Copy**: keep location on/off, a date for photos that have none, knob click on/off.

   Pro parts can be tried freely. Stamp with a Pro part opens the unlock sheet:
   watch one video to stamp this one batch, buy Pro once for every batch, or
   "Use a free camera instead" (each Pro part becomes the nearest free one, the user keeps
   the rest). On a paper frame the stamp prints in ink, not light.
3. **Progress**: the batch runs in a foreground service (keeps going if the user leaves).
4. **Done**: the stamped copies, with Share and Open in gallery.

Copies are saved as new JPEGs in `Pictures/Dateback`. Originals are only read.

## Build

Open the folder in Android Studio (or run `./gradlew :app:assembleDebug`). Needs JDK 17+ and Android SDK 36.

Unit tests (date logic, stamp text and layout): `./gradlew :app:testDebugUnitTest`.

## Icon

"Stamped print": a dusk photo print, tilted, with the orange LED date `'98` burned into its corner. The launcher icon is an adaptive icon made of PNG layers in `app/src/main/res/mipmap-*/ic_launcher_{background,foreground,monochrome}.png` (PNG because the date's glow needs a real blur, which vector drawables cannot draw). The monochrome layer (frame, sun and a bold date) is for themed icons. `store/icon/play_icon_512.png` is the 512 x 512 Play Store icon. All of them come from `store/icon/make_icon.py` (needs `cairosvg` and Pillow): change the design there and run it again from the repo root.

## Before release (owner's steps)

- **AdMob**: make the app and three ad units (two adaptive banners: photos screen and editor;
  one rewarded), then put the ids in `~/.gradle/gradle.properties`:
  ```
  admobAppId=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY
  admobBannerUnit=ca-app-pub-XXXXXXXXXXXXXXXX/1111111111
  admobEditorBannerUnit=ca-app-pub-XXXXXXXXXXXXXXXX/2222222222
  admobRewardedUnit=ca-app-pub-XXXXXXXXXXXXXXXX/3333333333
  ```
  Without them the app uses Google's test ids. Debug builds always use test ads.
- **Play Console**: one-time in-app product `datestamp_pro` (suggested price $1.99).
  Declare ads, the advertising ID, and the foreground service types (dataSync on Android 10 to 14,
  mediaProcessing on 15+: "processing photos the user selected, started by the user").
- **Signing**: `keystore.properties` + upload key, same layout as VibeCut (kept out of git).

## Third-party

Fonts are bundled in `app/src/main/res/font`; each licence is in `third_party/`.

- DSEG7 / DSEG14 by keshikan, SIL OFL 1.1 (`DSEG-LICENSE.txt`). Unmodified files.
- IBM Plex Mono (Medium) and Instrument Serif (Italic) as stamp fonts, SIL OFL 1.1
  (`IBMPlexMono-LICENSE.txt`, `InstrumentSerif-LICENSE.txt`).
- Saira Semi Condensed and Michroma (UI), SIL OFL 1.1
  (`SairaSemiCondensed-LICENSE.txt`, `Michroma-LICENSE.txt`).
- VT323, DotGothic16, Silkscreen, Orbitron, Courier Prime, Space Mono, Bebas Neue, Caveat:
  SIL OFL 1.1 (`<Name>-LICENSE.txt`). Orbitron is the unmodified variable font, because
  "Orbitron" is a Reserved Font Name and a subset could not keep that name.
- Special Elite, Permanent Marker, Homemade Apple: Apache 2.0 (`<Name>-LICENSE.txt`).

The knob click (`res/raw/knob_click.wav`) is generated for this app; it is not a recording.
