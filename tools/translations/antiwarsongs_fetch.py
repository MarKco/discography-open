"""Downloads the pages of antiwarsongs.org songs listed in a JSON file of ids into tools/cache/antiwarsongs/songs/ (resumable).
robots.txt only disallows /admin/; one request every 2 s, stops at 403/429 or a challenge. Usage: antiwarsongs_fetch.py ids.json"""
import json, sys, time, urllib.request
from pathlib import Path

out = Path(__file__).resolve().parent.parent / 'cache' / 'antiwarsongs' / 'songs'
out.mkdir(parents=True, exist_ok=True)
for k in json.load(open(sys.argv[1])):
    f = out / f'{k}.html'
    if f.exists():
        continue
    try:
        r = urllib.request.Request(f'https://www.antiwarsongs.org/canzone.php?id={k}&lang=it', headers={'User-Agent': 'DiscographyOfflineImporter/1.0'})
        d = urllib.request.urlopen(r, timeout=30).read()
    except Exception as e:
        print('error', k, e)
        if any(c in str(e) for c in ('403', '429')):
            break
        continue
    if b'challenge' in d[:3000].lower():
        print('challenge, stop'); break
    f.write_bytes(d)
    time.sleep(2)
print('done', len(list(out.glob('*.html'))))
