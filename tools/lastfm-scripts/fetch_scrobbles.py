import json, sys, time, urllib.request, urllib.parse
key_file, user, out = sys.argv[1], sys.argv[2], sys.argv[3]
key = next(l.strip() for l in open(key_file) if l.strip())
UA = "DiscographyOfflineImporter/1.0"
def page(p):
    q = urllib.parse.urlencode(dict(method="user.getrecenttracks", user=user, api_key=key, format="json", limit=200, page=p))
    for attempt in range(8):
        try:
            req = urllib.request.Request("https://ws.audioscrobbler.com/2.0/?" + q, headers={"User-Agent": UA})
            with urllib.request.urlopen(req, timeout=30) as r:
                d = json.load(r)
            if "error" in d:
                if d["error"] in (8, 11, 16, 29):  # transient / rate limit
                    time.sleep(2 * (attempt + 1)); continue
                raise SystemExit(f"API error {d['error']}: {d.get('message')}")
            return d["recenttracks"]
        except (OSError, ValueError):
            time.sleep(2 * (attempt + 1))
    raise SystemExit(f"page {p}: giving up")
first = page(1)
total_pages = int(first["@attr"]["totalPages"])
print("pages", total_pages, flush=True)
n = 0
with open(out, "w") as f:
    for p in range(1, total_pages + 1):
        rt = first if p == 1 else page(p)
        for t in rt["track"]:
            if t.get("@attr", {}).get("nowplaying"): continue
            f.write(json.dumps([int(t["date"]["uts"]), t["artist"]["#text"], t["album"]["#text"], t["name"], t["album"]["mbid"]], ensure_ascii=False) + "\n"); n += 1
        if p % 50 == 0: print(p, n, flush=True)
        time.sleep(0.3)
print("done", n, flush=True)
