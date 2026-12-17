"""Lists the posts (slug, title, link) of a WordPress site through its public REST API (wp-json/wp/v2/posts, 100 a page, one request every 2 s) into
tools/cache/<name>/index.json (git-ignored). Used to measure what the translation blogs hold before reading any text.
Usage: wp_index.py <name> <base url>"""
import json
import sys
import time
import urllib.request
from pathlib import Path

name, base = sys.argv[1], sys.argv[2].rstrip('/')
out = Path(__file__).resolve().parent.parent / 'cache' / name
out.mkdir(parents=True, exist_ok=True)
dest = out / 'index.json'
posts, page = [], 1
while True:
    url = f'{base}/wp-json/wp/v2/posts?per_page=100&page={page}&_fields=id,slug,title,link'
    try:
        r = urllib.request.urlopen(urllib.request.Request(url, headers={'User-Agent': 'DiscographyOfflineImporter/1.0'}), timeout=60)
    except Exception as e:
        if '400' in str(e):   # past the last page
            break
        print('error', page, e, flush=True)
        if any(c in str(e) for c in ('403', '429')):
            sys.exit('stopped: the site refuses')
        break
    batch = json.loads(r.read())
    posts += [{'id': p['id'], 'slug': p['slug'], 'title': p['title']['rendered'], 'link': p['link']} for p in batch]
    total = int(r.headers.get('X-WP-TotalPages', 1))
    print(name, 'page', page, 'of', total, flush=True)
    if page >= total:
        break
    page += 1
    time.sleep(2)
dest.write_text(json.dumps(posts))
print('done', len(posts))
