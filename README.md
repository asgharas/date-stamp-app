# Date Stamp (working name)

Android app by Lumina Labs. Puts the real taken-date on photos the user already has,
in the style of a film camera's date back. Everything runs on the phone; nothing is uploaded.

## Status

Screen 1 (build the batch) is written. Next: stamp styles and preview, then batch stamping and saving.

## Build

Open the folder in Android Studio (or run `./gradlew :app:assembleDebug`). Needs JDK 17+ and the Android SDK 36.

Unit tests for the date and batch logic: `./gradlew :app:testDebugUnitTest`.

## Third-party

- DSEG7 Classic font by keshikan, SIL Open Font License 1.1 (`third_party/DSEG-LICENSE.txt`).
