# Date Stamp — notes for agents

Kotlin + Jetpack Compose, single activity, minSdk 26, target/compile 36, package `com.luminalabs.datestamp`.
Versions mirror VibeCut (`asgharas/capcut-clone`): AGP 8.13, Kotlin 2.2.20, Compose BOM 2025.06.01.

## Rules
- Commits are authored as Asghar only. No co-author or tool attribution lines.
- All processing on the device. No network permission, no uploads.
- Never change the user's original photos. Output is a new copy saved through MediaStore.
- Ads: at most 1–2 placements, never before or during the main action. One-time Pro, low price.

## Layout
- `data/` — pure Kotlin logic, unit-tested on the JVM (no Android types except `PhotoDateReader`).
  - `ExifDateParser` parses EXIF date strings defensively (placeholders, NULs, odd separators).
  - `DateResolver` picks the date: DateTimeOriginal > DateTimeDigitized > DateTime (estimate) >
    MediaStore DATE_TAKEN (estimate) > last-modified (estimate). EXIF stays camera-local time.
  - `PhotoDateReader` reads EXIF via file descriptor (seekable, HEIC-safe), stream as fallback.
  - `Selection` batch rules (100 max, dedupe, order kept). `LedDate` text for the DSEG7 font.
- `ui/pick/` — screen 1. `PickViewModel` keeps the URI list in SavedStateHandle and takes
  persistable read access for picker URIs (released on remove/clear).
- `ui/components/LedDateText` — LED imprint with unlit "88" ghost segments and glow.
- `ui/theme/` — dark warm "camera body" palette; LED orange is the only accent.

## Photo input
- System photo picker (no storage permission). Limit capped to `MediaStore.getPickImagesMaxLimit()`
  where the system picker exists; single-photo contract when only 1 slot is left.
- Share sheet: `SEND` / `SEND_MULTIPLE` `image/*`, handled in `onCreate` (fresh start only) and
  via `addOnNewIntentListener` (singleTop).

## Planned (next screens)
- Styles: 6–8 film looks, position, size, colour. Preview on a real photo.
- Stamping: full-resolution decode, bake EXIF orientation, draw stamp on Canvas, high-quality JPEG,
  copy all EXIF to the output with Orientation reset to normal and new dimensions, save via
  MediaStore (pattern from VibeCut `export/ExportService`). Foreground work for large batches.
- Monetization: reuse VibeCut `monetize/` (Entitlements, Play Billing, ads with UMP consent).

## Environment note
The cloud workspace that wrote this could not reach Google Maven (dl.google.com), so the Android
build was not compiled there. Only the `data/` logic was compiled and tested (plain JVM build).
