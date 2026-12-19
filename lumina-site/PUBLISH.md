# Publish the Lumina Labs app pages (Cloudflare Pages)

One static site with a home page and a privacy policy for Dateback, Sonoreel, Swayloop, NetPace and Earhalo.
Asghar said yes (19 Dec 2026) to these addresses, with labslumina@gmail.com as contact:
dateback.asgharas.dev, sonoreel.asgharas.dev, swayloop.asgharas.dev, netpace.asgharas.dev, earhalo.asgharas.dev (each with /privacy).

1. Build outside any repo: `python3 lumina-site/build_site.py ~/lumina-apps/site`
   It writes the pages, styles.css, app-ads.txt (pub-2306383335966486), robots.txt and _worker.js,
   which sends each subdomain to its app folder (dateback.asgharas.dev/privacy -> /dateback/privacy/).
2. `npx wrangler whoami`. If not logged in, ask Asghar to run `npx wrangler login` himself. Never type a password.
3. If a Pages project named lumina-apps already exists, stop and tell him. Otherwise:
   `npx wrangler pages project create lumina-apps --production-branch main`
   `cd ~/lumina-apps/site && npx wrangler pages deploy . --project-name lumina-apps --branch main`
4. Add the 5 custom domains to lumina-apps (Cloudflare dashboard > Workers & Pages > lumina-apps > Custom domains).
   asgharas.dev is on Cloudflare, so DNS records are added for you. Touch no other DNS records,
   and leave vibecut.asgharas.dev and the other existing subdomains alone.
5. Once active, open https://<app>.asgharas.dev/ and /privacy for all 5, and https://dateback.asgharas.dev/app-ads.txt.
6. Report: the pages.dev address, which of the 11 URLs load, anything that failed.

To change the text, edit build_site.py and run steps 1 and 3 (deploy) again.
