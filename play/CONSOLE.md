# Dateback: Play Console setup

Written 19 Dec 2026 from the code at the time. Check anything marked as a choice before you submit.

| Field | Value |
|---|---|
| Package | com.luminalabs.datestamp |
| App name (30) | Dateback: Date Stamp on Photos |
| Short description | play/fastlane/metadata/android/en-US/short_description.txt |
| Full description | play/fastlane/metadata/android/en-US/full_description.txt |
| Category | Photography |
| Tags | Photo editor, Camera, Retro (pick the closest from Console's list) |
| Website | https://dateback.asgharas.dev |
| Privacy policy | https://dateback.asgharas.dev/privacy |
| Pro product | datestamp_pro, one-time (non-consumable), $1.99 |
| Foreground service | dataSync (Android 14 and below) and mediaProcessing (15+): stamping a batch of photos the user started. Video: pick photos, press Stamp, show the progress screen and notification. |
| AdMob gradle properties | admobAppId, admobBannerUnit (Pick screen), admobEditorBannerUnit (editor), admobRewardedUnit |
| Play icon | store/icon/play_icon_512.png |
| Feature graphic | store-assets/feature-graphic-1024x500.png |
| Phone screenshots | store-assets/phone-screenshots/ (8, in file order) |

Notes: versionName is 0.1.0 (others are 1.0.0). Fine to ship; 1.0.0 reads better.

## Same for all 5 apps

| Field | Answer |
|---|---|
| Developer contact email | labslumina@gmail.com |
| Default language | English (United States), en-US |
| App or game | App |
| Free or paid | Free (Pro is an in-app product) |
| Contains ads | Yes |
| App access | All functionality available without special access (no login) |
| Target audience | 13-15, 16-17, 18 and over. Not designed for children; does not appeal to children |
| News / Government | No / No |
| Financial features | My app doesn't provide any financial features |
| Health apps | No health features (Earhalo: see its notes) |
| Advertising ID | Yes. Advertising or marketing, Analytics, Fraud prevention, security and compliance |

Content rating (IARC): category "All other app types". No to violence, fear, sexual content, nudity, crude humour, profanity, drugs, alcohol, tobacco, gambling. Users interact or exchange content: No. Shares current location with other users: No. Digital purchases: Yes. Unrestricted web access: No. Expect Everyone / PEGI 3.

Data safety: collects or shares data: Yes (AdMob). Encrypted in transit: Yes. Deletion request: No (no accounts; data lives on the phone).

| Data type | Collected | Shared | Required | Purposes |
|---|---|---|---|---|
| Approximate location (from IP) | Yes | Yes | Required | Advertising or marketing, Analytics, Fraud prevention, security and compliance |
| App interactions | Yes | Yes | Required | same |
| Crash logs | Yes | Yes | Required | same |
| Diagnostics | Yes | Yes | Required | same |
| Device or other IDs | Yes | Yes | Required | same |
| Purchase history (Play Billing, cautious choice) | Yes | No | Required | App functionality |

Not collected (stays on the phone): photos, videos, audio, microphone, recordings, files, app list, network usage. Source: Google's AdMob Play data disclosure page.

## Done by hand vs by script

- By hand (no Google API): Create app, first AAB upload, privacy policy URL, App content forms above, foreground service declaration, countries.
- By script after a service account is invited in Play Console > Users and permissions (Asghar's step): contact details, listing text, icon, feature graphic, screenshots, video URL, Pro product and price, data safety (applications.dataSafety), releases. fastlane supply reads play/fastlane/metadata/android/ in this repo.
- Personal account made before Nov 2023: the 12-tester closed test should not apply. If the Dashboard shows "Apply for production", it does.

## Before upload

1. Real AdMob IDs (the build uses Google test IDs by default). Create the app and units in AdMob (pub-2306383335966486) and set the gradle properties listed above.
2. keystore.properties + upload key for the release AAB.
3. One short screen recording per foreground service type, uploaded unlisted to YouTube.
4. Play listing video: upload store-assets/play-listing-16x9.mp4 to YouTube and use that URL.
