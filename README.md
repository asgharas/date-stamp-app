# Date Stamp (working name)

Android app by Lumina Labs. Puts the real taken-date on photos the user already has,
in the style of a film camera's date back. Stamping runs on the phone; photos are never uploaded.

## Flow

1. **Light table**: pick up to 100 photos (system photo picker or "Share to Date Stamp").
   Each frame shows the date that will be stamped, and flags estimated or missing dates.
2. **Style the stamp**: a live preview on the user's own photos, drawn by the same renderer
   that makes the final file, and eight tabs:
   - **Looks**: 19 ready-made looks (9 free, 10 Pro). A look sets font, colour, effect, date format and frame.
   - **Font**: 17 fonts in 5 groups (camera LCD, digital, type, caption, handwritten). 8 free, 9 Pro.
   - **Colour**: 15 colours (7 free, 8 Pro) plus any colour the user mixes (Pro).
   - **Effect**: glow, soft, shadow, flat (free); bloom, outline, label (Pro). Plus strength (opacity).
   - **Date**: 8 formats, 3 orders, time off / with date / only, 12-hour clock for fonts with letters.
   - **Place**: 9 positions, size, margin.
   - **Frame**: none (free); white print border, instant print, film negative (Pro).
   - **Copy**: keep location on/off, and a date for photos that have none.

   Pro parts can be tried before unlock. The Stamp button then asks for Pro, and
   "Use free" swaps each Pro part for the nearest free one. On a paper frame the stamp
   prints in ink, not light.
3. **Darkroom**: the batch runs in a foreground service (keeps going if the user leaves).
4. **Developed**: the stamped copies as a film strip, with Share and Open in gallery.

Copies are saved as new JPEGs in `Pictures/Date Stamp`. Originals are only read.

## Build

Open the folder in Android Studio (or run `./gradlew :app:assembleDebug`). Needs JDK 17+ and Android SDK 36.

Unit tests (date logic, stamp text and layout): `./gradlew :app:testDebugUnitTest`.

## Before release (owner's steps)

- **AdMob**: make the app and two ad units (one adaptive banner, one 300 x 250 medium rectangle),
  then put the ids in `~/.gradle/gradle.properties`:
  ```
  admobAppId=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY
  admobBannerUnit=ca-app-pub-XXXXXXXXXXXXXXXX/1111111111
  admobRectUnit=ca-app-pub-XXXXXXXXXXXXXXXX/2222222222
  ```
  Without them the app uses Google's test ids. Debug builds always use test ads.
- **Play Console**: one-time in-app product `datestamp_pro` (suggested price $1.99).
  Declare ads, the advertising ID, and the foreground service types (dataSync on Android 10 to 14,
  mediaProcessing on 15+: "processing photos the user selected, started by the user").
- **Signing**: `keystore.properties` + upload key, same layout as VibeCut (kept out of git).

## Third-party

Fonts are bundled in `app/src/main/res/font`; each licence is in `third_party/`.

- DSEG7 / DSEG14 by keshikan, SIL OFL 1.1 (`DSEG-LICENSE.txt`). Unmodified files.
- IBM Plex Mono, SIL OFL 1.1 (`IBMPlexMono-LICENSE.txt`).
- Instrument Serif, SIL OFL 1.1 (`InstrumentSerif-LICENSE.txt`).
- VT323, DotGothic16, Silkscreen, Orbitron, Courier Prime, Space Mono, Bebas Neue, Caveat:
  SIL OFL 1.1 (`<Name>-LICENSE.txt`). Orbitron is the unmodified variable font, because
  "Orbitron" is a Reserved Font Name and a subset could not keep that name.
- Special Elite, Permanent Marker, Homemade Apple: Apache 2.0 (`<Name>-LICENSE.txt`).
