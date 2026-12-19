#!/usr/bin/env python3
"""Push this app's Play listing, images, Pro product and data safety with the Play Developer API.

Run from the repo root, after a service account has been invited in Play Console
(Users and permissions) and its JSON key is saved outside the repo:

    pip install -r play/requirements.txt
    export PLAY_JSON_KEY=~/keys/play-service-account.json
    python3 play/play_push.py listing      # title, descriptions, video, contact details
    python3 play/play_push.py images       # icon, feature graphic, phone screenshots
    python3 play/play_push.py product      # Pro one-time product, priced from USD, then activated
    python3 play/play_push.py datasafety   # needs play/data_safety.csv (see play/README.md)
    python3 play/play_push.py all          # listing, images, product (data safety only if the CSV exists)

Add --dry-run to print every request without sending anything. Settings live in
play/play.json. The app must already exist in Play Console with one AAB uploaded.
"""
import argparse
import glob
import json
import os
import sys

API = "https://androidpublisher.googleapis.com/androidpublisher/v3/applications"
UPLOAD = "https://androidpublisher.googleapis.com/upload/androidpublisher/v3/applications"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
META = os.path.join(ROOT, "play", "fastlane", "metadata", "android", "en-US")


def read(path):
    with open(os.path.join(ROOT, path), encoding="utf-8") as f:
        return f.read().strip()


class Play:
    def __init__(self, cfg, dry):
        self.cfg, self.dry, self.pkg = cfg, dry, cfg["package"]
        self.http = None
        if not dry:
            key = os.environ.get("PLAY_JSON_KEY")
            if not key:
                sys.exit("Set PLAY_JSON_KEY to the service account's JSON key file.")
            from google.oauth2 import service_account
            from google.auth.transport.requests import AuthorizedSession
            creds = service_account.Credentials.from_service_account_file(
                os.path.expanduser(key), scopes=["https://www.googleapis.com/auth/androidpublisher"])
            self.http = AuthorizedSession(creds)

    def call(self, method, url, body=None, params=None, data=None, ctype=None):
        print(f"{method} {url}" + (f" {params}" if params else ""))
        if self.dry:
            if body is not None:
                print("  " + json.dumps(body)[:600])
            if data is not None:
                print(f"  <{len(data)} bytes {ctype}>")
            return {"id": "DRY-RUN-EDIT", "convertedRegionPrices": {}, "convertedOtherRegionsPrice": {}}
        headers = {"Content-Type": ctype} if ctype else None
        r = self.http.request(method, url, json=body, params=params, data=data, headers=headers)
        if r.status_code >= 300:
            sys.exit(f"  failed {r.status_code}: {r.text[:800]}")
        return r.json() if r.content else {}

    # ---- edits: listing text, contact details, images ------------------------------------

    def edit(self, work):
        base = f"{API}/{self.pkg}/edits"
        edit_id = self.call("POST", base, body={})["id"]
        work(f"{base}/{edit_id}", f"{UPLOAD}/{self.pkg}/edits/{edit_id}")
        self.call("POST", f"{base}/{edit_id}:commit")

    def listing(self):
        c = self.cfg

        def work(e, _):
            body = {"language": "en-US", "title": read(f"{META}/title.txt"),
                    "shortDescription": read(f"{META}/short_description.txt"),
                    "fullDescription": read(f"{META}/full_description.txt")}
            if c.get("video"):
                body["video"] = c["video"]
            self.call("PUT", f"{e}/listings/en-US", body=body)
            self.call("PUT", f"{e}/details", body={"defaultLanguage": "en-US", "contactEmail": c["contactEmail"],
                                                   "contactWebsite": c["contactWebsite"]})
        self.edit(work)

    def images(self):
        c = self.cfg
        shots = sorted(glob.glob(os.path.join(ROOT, c["screenshots"], "*.png")))
        groups = [("icon", [os.path.join(ROOT, c["icon"])]),
                  ("featureGraphic", [os.path.join(ROOT, c["featureGraphic"])]),
                  ("phoneScreenshots", shots)]

        def work(e, up):
            for kind, files in groups:
                self.call("DELETE", f"{e}/listings/en-US/{kind}")
                for f in files:
                    with open(f, "rb") as fh:
                        self.call("POST", f"{up}/listings/en-US/{kind}", params={"uploadType": "media"},
                                  data=fh.read(), ctype="image/png")
        self.edit(work)

    # ---- Pro: one-time product -----------------------------------------------------------

    def product(self):
        p = self.cfg["pro"]
        dollars, cents = p["usd"].split(".")
        usd = {"currencyCode": "USD", "units": dollars, "nanos": int(cents.ljust(2, "0")) * 10_000_000}
        conv = self.call("POST", f"{API}/{self.pkg}/pricing:convertRegionPrices", body={"price": usd})
        regions = [{"regionCode": code, "price": v["price"], "availability": "AVAILABLE"}
                   for code, v in sorted(conv.get("convertedRegionPrices", {}).items())]
        other = conv.get("convertedOtherRegionsPrice", {})
        option = {"purchaseOptionId": "buy", "buyOption": {"legacyCompatible": True},
                  "regionalPricingAndAvailabilityConfigs": regions}
        if other.get("usdPrice") and other.get("eurPrice"):
            option["newRegionsConfig"] = {"usdPrice": other["usdPrice"], "eurPrice": other["eurPrice"],
                                          "availability": "AVAILABLE"}
        body = {"packageName": self.pkg, "productId": p["id"],
                "listings": [{"languageCode": "en-US", "title": p["title"], "description": p["description"]}],
                "purchaseOptions": [option]}
        self.call("PATCH", f"{API}/{self.pkg}/onetimeproducts/{p['id']}", body=body,
                  params={"allowMissing": "true", "updateMask": "listings,purchaseOptions",
                          "regionsVersion.version": p.get("regionsVersion", "2022/02")})
        self.call("POST", f"{API}/{self.pkg}/oneTimeProducts/{p['id']}/purchaseOptions:batchUpdateStates",
                  body={"requests": [{"activatePurchaseOptionRequest": {
                      "packageName": self.pkg, "productId": p["id"], "purchaseOptionId": "buy"}}]})

    # ---- data safety -----------------------------------------------------------------------

    def datasafety(self, required=True):
        path = os.path.join(ROOT, "play", "data_safety.csv")
        if not os.path.exists(path):
            if required:
                sys.exit("play/data_safety.csv is missing. See play/README.md.")
            print("skip data safety: play/data_safety.csv not there yet")
            return
        with open(path, encoding="utf-8") as f:
            self.call("POST", f"{API}/{self.pkg}/dataSafety", body={"safetyLabels": f.read()})


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("what", choices=["listing", "images", "product", "datasafety", "all"])
    ap.add_argument("--dry-run", action="store_true", help="print the requests, send nothing")
    a = ap.parse_args()
    with open(os.path.join(ROOT, "play", "play.json"), encoding="utf-8") as f:
        play = Play(json.load(f), a.dry_run)
    if a.what in ("listing", "all"):
        play.listing()
    if a.what in ("images", "all"):
        play.images()
    if a.what in ("product", "all"):
        play.product()
    if a.what == "datasafety":
        play.datasafety()
    if a.what == "all":
        play.datasafety(required=False)


if __name__ == "__main__":
    main()
