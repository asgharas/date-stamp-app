import os, html, sys, shutil
OUT = sys.argv[1]
EMAIL = "labslumina@gmail.com"
DOMAIN = "asgharas.dev"
EFFECTIVE = "December 19, 2026"
PUB = "pub-2306383335966486"

COMMON_ADS = """
<h2>Advertising (free version)</h2>
<p>The free version shows a small number of ads through Google AdMob: banners in a few places and an optional reward video that you choose to watch. To show ads, measure them and prevent fraud, Google's Mobile Ads SDK collects and shares with Google:</p>
<ul>
<li>your device's IP address, which can be used to estimate your general location;</li>
<li>ad interactions, such as app launches, taps and video views;</li>
<li>diagnostic information, such as crash logs and app performance;</li>
<li>device identifiers, such as the Android advertising ID and app set ID.</li>
</ul>
<p>This data is sent encrypted (TLS). We do not receive it, and we do not use it to identify you. How Google uses it is described at <a href="https://policies.google.com/technologies/partner-sites">policies.google.com/technologies/partner-sites</a>. You can reset or delete your advertising ID in your phone's settings.</p>
<p>Buying Pro removes all ads, and with them all AdMob data collection.</p>
<h2>Your consent choices</h2>
<p>If you are in the European Economic Area, the UK or Switzerland, or where local law requires it, the app shows Google's consent form before any ads load. You can change your choice at any time from the privacy choices entry in the app's menu or settings.</p>
<h2>Purchases</h2>
<p>Pro is a one-time purchase handled by Google Play. Google processes the payment; we never see or store your card or payment details. The app only asks Google Play whether you own Pro, and keeps that answer on your phone. Refunds follow Google Play's policies.</p>
"""

COMMON_TAIL = """
<h2>Data deletion</h2>
<p>Everything the app keeps is stored on your phone. Clearing the app's data or uninstalling the app deletes it. We hold nothing about you on any server, so there is nothing for us to delete. Files you saved to your gallery or folders stay there until you delete them.</p>
<h2>Children</h2>
<p>The app is not directed at children under 13. We do not knowingly collect personal information from anyone, including children.</p>
<h2>Changes</h2>
<p>If this policy changes, the new version will be posted at this address with a new date.</p>
<h2>Contact</h2>
<p>Lumina Labs (Asghar Ali Shah), Pakistan · <a href="mailto:{email}">{email}</a></p>
"""

APPS = [
 dict(slug="dateback", name="Dateback", title="Dateback: Date Stamp on Photos", pkg="com.luminalabs.datestamp",
  tagline="Put the real date on your photos, with retro digicam looks.",
  summary="Dateback adds a date stamp to copies of your photos. It reads the date each photo was taken and draws the stamp on your phone. Your photos are never uploaded, there is no account, and the only data that leaves your phone is what Google needs for ads in the free version and for purchases.",
  body="""
<h2>What happens on your phone</h2>
<ul>
<li>You pick photos with Android's photo picker. The app can only see the photos you pick.</li>
<li>The app reads each photo's date from the information saved in the file (EXIF) and draws the stamp on your phone.</li>
<li>It saves a new, stamped copy to Pictures/Dateback. Your original photos are never changed.</li>
<li>Photos can hold a location (GPS) in their EXIF data. The copy keeps it only if you choose to keep it in the app's settings. The location never leaves your phone through the app.</li>
<li>Your style settings are stored on your phone.</li>
<li>Notifications are used only to show the progress of a batch you started.</li>
</ul>
<h2>What we don't collect</h2>
<p>We do not collect, upload or share your photos, their dates or locations, or anything else you do in the app. We have no accounts, no servers that receive your data, and no analytics of our own.</p>
"""),
 dict(slug="sonoreel", name="Sonoreel", title="Sonoreel: Audio to Video", pkg="com.luminalabs.sonoreel",
  tagline="Turn any sound into a video with moving sound waves and captions.",
  summary="Sonoreel turns an audio file into a video on your phone. Your audio, photos, captions and videos are never uploaded, and there is no account. The only data that leaves your phone is what Google needs for ads and purchases, and the download of a speech model if you choose to make captions.",
  body="""
<h2>What happens on your phone</h2>
<ul>
<li>You pick an audio file, and an optional photo, with Android's file and photo pickers. The app can only see the files you pick.</li>
<li>Sound waves, captions and the final video are all made on your phone. The finished video is saved to your gallery.</li>
<li>Captions are made by a speech recognition model that runs on your phone. Your audio is never sent anywhere to be transcribed.</li>
<li>Notifications are used only to show the progress of an export or download you started.</li>
</ul>
<h2>Speech model downloads</h2>
<p>The first time you make captions in a language, the app asks you to download a speech model for it. The model comes from public model hosts: alphacephei.com (Vosk models) and huggingface.co. Like any download, the host can see your IP address while it sends the file. Nothing about you or your audio is sent with the request. After the download, captions work offline. You can remove a downloaded model in the app.</p>
<h2>What we don't collect</h2>
<p>We do not collect, upload or share your audio, photos, captions or videos, or anything else you do in the app. We have no accounts, no servers that receive your data, and no analytics of our own.</p>
"""),
 dict(slug="swayloop", name="Swayloop", title="Swayloop: Video Live Wallpaper", pkg="com.luminalabs.videowallpaper",
  tagline="Turn your own videos and GIFs into a smooth, looping live wallpaper.",
  summary="Swayloop turns a video, GIF or motion photo from your phone into a live wallpaper. Your videos are never uploaded, and there is no account. The only data that leaves your phone is what Google needs for ads in the free version and for purchases.",
  body="""
<h2>What happens on your phone</h2>
<ul>
<li>You pick a video, GIF or motion photo with Android's photo picker. The app can only see what you pick.</li>
<li>The app prepares a copy of the part you chose and keeps it in its own private storage, so it can play as your wallpaper. Your original file is never changed.</li>
<li>Your wallpaper library and settings are stored on your phone.</li>
<li>On Samsung phones you can ask the app to save a short copy to your gallery, to use as a lock screen in the Gallery app. It is saved only when you ask.</li>
<li>Sound plays only if you turn it on.</li>
<li>Notifications are used only to show the progress of a wallpaper being prepared.</li>
</ul>
<h2>What we don't collect</h2>
<p>We do not collect, upload or share your videos or anything else you do in the app. We have no accounts, no servers that receive your data, and no analytics of our own.</p>
"""),
 dict(slug="netpace", name="NetPace", title="NetPace: Net Speed & Data", pkg="com.luminalabs.netspeed",
  tagline="Live internet speed in your status bar, plus daily mobile and Wi-Fi data use.",
  summary="NetPace shows your live internet speed and counts the data you use. All of it is measured and stored on your phone. Nothing is sent to a server, and there is no account. The only data that leaves your phone is what Google needs for ads in the free version and for purchases.",
  body="""
<h2>What happens on your phone</h2>
<ul>
<li>The live speed comes from Android's network byte counters. The app counts how much data moves, not what it is. It never sees the websites you visit or the content of your traffic.</li>
<li>Daily totals and your data plan settings are stored on your phone.</li>
<li>If you give Usage access, the app reads Android's own network usage records to show how much data each app used, with each app's name and icon. This stays on your phone. Usage access is optional, and you can turn it off at any time in Android's settings.</li>
<li>Exporting your history to a CSV file happens only when you tap Export, and the file goes only where you choose to save it.</li>
<li>Notifications show the live speed while the meter is on, and alerts when you reach your plan's warning level or limit. The meter restarts after a reboot only if you left it on.</li>
</ul>
<h2>What we don't collect</h2>
<p>We do not collect, upload or share your usage data, your app list, your plan or anything else you do in the app. We have no accounts, no servers that receive your data, and no analytics of our own.</p>
"""),
 dict(slug="earhalo", name="Earhalo", title="Earhalo: Sound Amplifier", pkg="com.luminalabs.amplifier",
  tagline="Hear voices and sounds around you more clearly through your earphones.",
  summary="Earhalo uses your phone's microphone to make the sounds around you clearer and louder in your earphones. All sound processing happens on your phone, in real time. Nothing you hear is uploaded, and there is no account. The only data that leaves your phone is what Google needs for ads in the free version and for purchases.",
  body="""
<h2>Microphone</h2>
<ul>
<li>Earhalo uses the microphone only while you are listening, after you press Listen. A notification shows while it is on, and you can stop it from there.</li>
<li>Sound from the microphone is processed on your phone and played straight to your earphones. It is not stored and never leaves your phone.</li>
<li>Recording happens only when you press Record. Recordings are kept in the app's private storage until you delete them. If you save or share a recording, it goes only where you choose.</li>
<li>Personal tuning (Pro) plays soft tones and asks you to tap when you hear them, to adjust the sound for each ear. Your answers and the resulting tuning are stored on your phone only.</li>
<li>Your sound profiles and settings are stored on your phone.</li>
</ul>
<h2>Not a medical device</h2>
<p>Earhalo is a sound amplifier for everyday listening. It is not a medical device or a hearing aid, and it does not diagnose or treat hearing loss. Personal tuning only adjusts the sound to your liking; it is not a hearing test. If you have trouble hearing, see a hearing care professional.</p>
<h2>What we don't collect</h2>
<p>We do not collect, upload or share audio, recordings or anything else you do in the app. We have no accounts, no servers that receive your data, and no analytics of our own.</p>
"""),
]

CSS = """:root{--bg:#f7f7f5;--fg:#1b1b1a;--muted:#5d5d58;--line:#e2e1dc;--accent:#2f5bd3}
@media (prefers-color-scheme:dark){:root{--bg:#121211;--fg:#ececea;--muted:#a3a39d;--line:#2a2a28;--accent:#8aa8ff}}
*{box-sizing:border-box}html{-webkit-text-size-adjust:100%}
body{margin:0;background:var(--bg);color:var(--fg);font:17px/1.6 system-ui,-apple-system,"Segoe UI",Roboto,sans-serif}
main{max-width:720px;margin:0 auto;padding:48px 22px 64px}
h1{font-size:2rem;line-height:1.2;margin:0 0 8px;letter-spacing:-.01em}
h2{font-size:1.15rem;margin:36px 0 8px}
p,li{color:var(--fg)} ul{padding-left:1.2em} li{margin:6px 0}
.meta{color:var(--muted);font-size:.95rem;margin:0 0 28px}
.lead{font-size:1.08rem;padding:16px 18px;border:1px solid var(--line);border-radius:12px}
a{color:var(--accent)} nav{display:flex;gap:18px;margin-bottom:32px;font-size:.95rem}
footer{margin-top:56px;padding-top:18px;border-top:1px solid var(--line);color:var(--muted);font-size:.9rem}
.apps{list-style:none;padding:0}.apps li{padding:14px 0;border-bottom:1px solid var(--line)}
.apps b{display:block}
"""

def page(title, inner, root=""):
    return f"""<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>{html.escape(title)}</title><meta name="robots" content="index,follow">
<link rel="stylesheet" href="/styles.css"></head>
<body><main>{inner}
<footer>© 2026 Lumina Labs · <a href="mailto:{EMAIL}">{EMAIL}</a></footer></main></body></html>
"""

if os.path.exists(OUT): shutil.rmtree(OUT)
os.makedirs(OUT)
open(f"{OUT}/styles.css","w").write(CSS)
open(f"{OUT}/app-ads.txt","w").write(f"google.com, {PUB}, DIRECT, f08c47fec0942fa0\n")
open(f"{OUT}/robots.txt","w").write("User-agent: *\nAllow: /\n")
items = ""
for a in APPS:
    s=a["slug"]; d=f"{OUT}/{s}"; os.makedirs(f"{d}/privacy")
    play=f"https://play.google.com/store/apps/details?id={a['pkg']}"
    home = f"""<nav><a href="/privacy">Privacy policy</a><a href="mailto:{EMAIL}">Support</a></nav>
<h1>{a['name']}</h1><p class="meta">by Lumina Labs</p>
<p class="lead">{html.escape(a['tagline'])}</p>
<p>{html.escape(a['summary'])}</p>
<h2>Get it</h2><p><a href="{play}">{html.escape(a['title'])} on Google Play</a></p>
<h2>Support</h2><p>Questions, bugs or refund help: <a href="mailto:{EMAIL}?subject={a['name']}">{EMAIL}</a>. Please include your phone model and Android version.</p>"""
    open(f"{d}/index.html","w").write(page(f"{a['name']} by Lumina Labs", home))
    pol = f"""<nav><a href="/">{a['name']}</a></nav>
<h1>Privacy Policy</h1>
<p class="meta">{html.escape(a['title'])} (Android, {a['pkg']}), by Lumina Labs · Effective {EFFECTIVE}</p>
<p class="lead">{html.escape(a['summary'])}</p>
{a['body']}{COMMON_ADS}{COMMON_TAIL.format(email=EMAIL)}"""
    open(f"{d}/privacy/index.html","w").write(page(f"Privacy Policy · {a['name']}", pol))
    items += f'<li><b><a href="https://{s}.{DOMAIN}/">{a["name"]}</a></b>{html.escape(a["tagline"])} · <a href="https://{s}.{DOMAIN}/privacy">Privacy</a></li>'
open(f"{OUT}/index.html","w").write(page("Lumina Labs apps", f"<h1>Lumina Labs</h1><p class='meta'>Small, private Android tools by Asghar Ali Shah</p><ul class='apps'>{items}</ul>"))
slugs = [a["slug"] for a in APPS]
open(f"{OUT}/_worker.js","w").write("""// Routes <app>.%s to the /<app>/ folder. apps.%s/<app>/... also works.
const APPS = %s;
export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const sub = url.hostname.split(".")[0];
    const shared = ["/styles.css", "/app-ads.txt", "/robots.txt"];
    if (APPS.includes(sub) && !shared.includes(url.pathname) && !url.pathname.startsWith("/" + sub + "/")) {
      url.pathname = "/" + sub + (url.pathname === "/" ? "/" : url.pathname);
      if (!url.pathname.endsWith("/") && !url.pathname.includes(".")) url.pathname += "/";
      return env.ASSETS.fetch(new Request(url, request));
    }
    return env.ASSETS.fetch(request);
  },
};
""" % (DOMAIN, DOMAIN, slugs))
print("ok", os.listdir(OUT))
