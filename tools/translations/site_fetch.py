"""Downloads the pages of infinititesti.com and testimania.com for the songs of one or more catalogs (no tokens, resumable, one request every 2 s).
infinititesti: the WordPress REST API of the post (content only) -> tools/cache/infinititesti/posts/<id>.json; the list of posts is
tools/cache/infinititesti/index.json (`wp_index.py infinititesti https://www.infinititesti.com`); only posts whose title says "traduzione".
testimania: the song page -> tools/cache/testimania/songs/<id>.html; the list is the letter pages tools/cache/testimania/<L>.html
(fetched here when missing). A song matches when artist AND title of a track are the same after normalizing (case, accents, punctuation, brackets).
Both sites' robots.txt allow it (testimania has none); stops at 403/429 or a challenge.
Usage: site_fetch.py <site|all> <catalog.json> [<catalog.json> ...]     (add --dry to only count)"""
import html
import json
import re
import string
import sys
import time
import unicodedata
import urllib.request
from pathlib import Path

CACHE = Path(__file__).resolve().parent.parent / 'cache'
UA = {'User-Agent': 'DiscographyOfflineImporter/1.0'}


def n(s):
    s = unicodedata.normalize('NFKD', html.unescape(s).lower().replace('’', "'"))
    s = ''.join(c for c in s if not unicodedata.combining(c))
    s = re.sub(r'\(.*?\)|\[.*?\]', '', s)
    return re.sub(r'[^a-z0-9]+', ' ', s).strip()


def get(url):
    try:
        data = urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=60).read()
    except Exception as e:
        print('error', url, e, flush=True)
        if any(c in str(e) for c in ('403', '429')):
            sys.exit('stopped: the site refuses')
        return None
    head = data[:3000].lower()
    if b'cf-challenge' in head or b'just a moment' in head or b'captcha' in head:
        sys.exit('stopped: a challenge')
    time.sleep(2)
    return data


def catalog_keys(paths):
    keys = set()
    for p in paths:
        for r in json.loads(Path(p).read_text())['records']:
            for t in r['tracklist']:
                for a in r.get('artists', []):
                    keys.add((n(a['name']), n(t['title'])))
    return keys


def infinititesti(keys, dry):
    posts = json.loads((CACHE / 'infinititesti' / 'index.json').read_text())
    out = CACHE / 'infinititesti' / 'posts'
    out.mkdir(parents=True, exist_ok=True)
    wanted = {}
    for p in posts:
        t = html.unescape(p['title'])
        m = re.match(r'(.+?)\s+[–-]\s+(.+?)\s*(?:\((testo[^)]*)\)|:\s*(testo.*))\s*$', t)
        if not m or 'traduzione' not in (m.group(3) or m.group(4)) or 'inglese' in (m.group(3) or m.group(4)):
            continue
        if (n(m.group(1)), n(m.group(2))) in keys:
            wanted[p['id']] = t
    todo = [i for i in wanted if not (out / f'{i}.json').exists()]
    print(f'infinititesti: {len(wanted)} posts match, {len(todo)} to download', flush=True)
    if dry:
        return
    for i in todo:
        data = get(f'https://www.infinititesti.com/wp-json/wp/v2/posts/{i}?_fields=id,slug,title,content')
        if data:
            (out / f'{i}.json').write_bytes(data)
    print('infinititesti done', len(list(out.glob('*.json'))), flush=True)


def testimania(keys, dry):
    base = CACHE / 'testimania'
    out = base / 'songs'
    out.mkdir(parents=True, exist_ok=True)
    for letter in ['num'] + list(string.ascii_uppercase):
        f = base / f'{letter}.html'
        if not f.exists() and not dry:
            data = get(f'https://www.testimania.com/traduzioni/{letter}.html')
            if data:
                f.write_bytes(data)
    wanted = {}
    for f in base.glob('*.html'):
        for sid, t in re.findall(r'<a [^>]*href="/testitradotti/(\d+)\.html"[^>]*>(.*?)</a>', f.read_text(encoding='utf-8', errors='replace'), re.S):
            t = html.unescape(re.sub('<[^>]+>', '', t)).strip()
            m = re.match(r'(.+?)\s+-\s+(.+)$', t)
            if m and (n(m.group(1)), n(m.group(2))) in keys:
                wanted[sid] = t
    todo = [i for i in wanted if not (out / f'{i}.html').exists()]
    print(f'testimania: {len(wanted)} pages match, {len(todo)} to download', flush=True)
    if dry:
        return
    for i in todo:
        data = get(f'https://www.testimania.com/testitradotti/{i}.html')
        if data:
            (out / f'{i}.html').write_bytes(data)
    print('testimania done', len(list(out.glob('*.html'))), flush=True)


if __name__ == '__main__':
    args = [a for a in sys.argv[1:] if a != '--dry']
    dry = '--dry' in sys.argv
    keys = catalog_keys(args[1:])
    if args[0] in ('infinititesti', 'all'):
        infinititesti(keys, dry)
    if args[0] in ('testimania', 'all'):
        testimania(keys, dry)
