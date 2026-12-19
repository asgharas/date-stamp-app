# Pushing the Play listing by script

`play_push.py` sends this app's store listing, images, Pro product and data safety to Play
through the Google Play Developer API. Settings are in `play.json`; the listing text is in
`fastlane/metadata/android/en-US/`. Every Console answer is in `CONSOLE.md`.

## One-time setup (Asghar)

1. Create the app in Play Console and upload the first signed AAB by hand.
2. In Google Cloud, create a service account and a JSON key. Keep the key outside every repo.
3. Play Console > Users and permissions > Invite new users: the service account's email, with
   access to this app (release management, store presence, monetization, app content).
4. `pip install -r play/requirements.txt`

## Push

Run from the repo root:

    export PLAY_JSON_KEY=~/keys/play-service-account.json
    python3 play/play_push.py all --dry-run    # prints every request, sends nothing
    python3 play/play_push.py all              # listing, images, Pro product (+ data safety if the CSV exists)

Or one part at a time: `listing`, `images`, `product`, `datasafety`.

- `listing`: title, short and full description, YouTube video (set `video` in play.json once
  the listing video is uploaded), contact email and website.
- `images`: replaces the Play icon, feature graphic and phone screenshots (file order).
- `product`: creates or updates the Pro one-time product, prices it from the USD price in
  play.json (Play converts it for every region), and activates it.
- `datasafety`: Play only takes data safety as a CSV in its own template. In Console > App
  content > Data safety > Import from CSV, download the template, fill it from the table in
  CONSOLE.md, save it here as `play/data_safety.csv`, then run `datasafety`. After that the
  script can re-send it whenever it changes.

Not by script: creating the app, the first AAB, App content forms (content rating, target
audience, ads, foreground service declaration), countries and submitting for review.

## Foreground service video

`foreground-service.mp4` is the screen recording for the Console's foreground service
declaration (Android 16 emulator). Upload it unlisted to YouTube and paste the link in the form.
