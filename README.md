# Date Stamp (working name)

Android app by Lumina Labs. Puts the real taken-date on photos the user already has,
in the style of a film camera's date back. Stamping runs on the phone; photos are never uploaded.

## Flow

1. **Light table**: pick up to 100 photos (system photo picker or "Share to Date Stamp").
   Each frame shows the date that will be stamped, and flags estimated or missing dates.
2. **Choose a look**: 8 stamp looks (3 of them Pro), date order, corner, size, time on/off,
   keep location on/off. Live preview on the user's own photos, drawn by the same renderer
   that makes the final file.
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

- DSEG7 / DSEG14 Classic fonts by keshikan, SIL Open Font License 1.1 (`third_party/DSEG-LICENSE.txt`).
- Instrument Serif, SIL Open Font License 1.1 (`third_party/InstrumentSerif-LICENSE.txt`).
- IBM Plex Mono, SIL Open Font License 1.1 (`third_party/IBMPlexMono-LICENSE.txt`).
