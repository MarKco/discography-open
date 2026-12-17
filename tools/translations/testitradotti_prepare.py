"""testitradotti.it (Italian translations of foreign lyrics, by author): measures and downloads what a catalog needs.
robots.txt allows everything except the submit forms; its /disclaimer says the material is for personal use. User-Agent DiscographyOfflineImporter/1.0,
one request every 2 s, stops at 403/429 or a challenge, resumable. Cache (git-ignored): tools/cache/testitradotti/{authors/<letter>.html, artists/<slug>.html, songs/<slug>__<song>.html}.
Phases: 1) the 27 letter pages (all authors) 2) the author pages of the catalog's artists (names matched like antiwarsongs) 3) with --songs, the song pages whose title is on a track
of that artist. Usage: testitradotti_prepare.py <catalog.json> [more catalogs…] [--songs]"""
import html
import json
import re
import string
import sys
import time
import unicodedata
import urllib.request
from pathlib import Path

CACHE = Path(__file__).resolve().parent.parent / 'cache' / 'testitradotti'
UA = {'User-Agent': 'DiscographyOfflineImporter/1.0'}
BASE = 'https://www.testitradotti.it'


def norm(x):
    x = unicodedata.normalize('NFKD', html.unescape(x)).encode('ascii', 'ignore').decode().lower().strip()
    x = re.sub(r'^the |, the$', '', x)
    return re.sub(r'[^a-z0-9]+', '', x)


def title_key(t):
    return ' '.join(re.findall(r'[a-z0-9]+', unicodedata.normalize('NFKD', re.sub(r'\(.*?\)|\[.*?\]', '', html.unescape(t)).lower().replace('’', "'")).encode('ascii', 'ignore').decode()))


def fetch(path, dest):
    if dest.exists():
        return True
    dest.parent.mkdir(parents=True, exist_ok=True)
    try:
        data = urllib.request.urlopen(urllib.request.Request(BASE + path, headers=UA), timeout=30).read()
    except Exception as e:
        print('error', path, e, flush=True)
        if any(c in str(e) for c in ('403', '429')):
            sys.exit('stopped: the site refuses')
        if '404' in str(e):
            dest.write_bytes(b'')
        time.sleep(2)
        return False
    if b'Just a moment' in data[:3000] or b'challenge' in data[:3000].lower():
        sys.exit('stopped: a challenge')
    dest.write_bytes(data)
    time.sleep(2)
    return True


def main(argv):
    songs = '--songs' in argv
    catalogs = [json.loads(Path(p).read_text()) for p in argv if p != '--songs']
    authors = {}
    for letter in ['0'] + list(string.ascii_lowercase):
        f = CACHE / 'authors' / f'{letter}.html'
        fetch(f'/autori/{letter}', f)
        s = f.read_text(encoding='utf-8', errors='replace') if f.exists() else ''
        for m in re.finditer(r'<h4 class="card-title">([^<]*)</h4>.*?href="/canzoni/([^"/]+)"', s, re.S):
            authors.setdefault(norm(m.group(1)), []).append((m.group(2), html.unescape(m.group(1))))
    print('authors on the site', sum(len(v) for v in authors.values()), flush=True)
    names = {}
    for c in catalogs:
        for r in c['records']:
            for a in r.get('artists', []):
                names[a['artistId']] = a['name']
    matched = {}
    for aid, name in names.items():
        found = authors.get(norm(name))
        if found:
            matched[aid] = found
    print('catalog artists', len(names), 'on the site', len(matched), flush=True)
    for aid, lst in matched.items():
        for slug, _ in lst:
            fetch(f'/canzoni/{slug}', CACHE / 'artists' / f'{slug}.html')
    wanted = {}   # (author slug, song slug) -> [(release, position, title)]
    for c in catalogs:
        for r in c['records']:
            for a in r.get('artists', []):
                for slug, _ in matched.get(a['artistId'], []):
                    f = CACHE / 'artists' / f'{slug}.html'
                    if not f.exists():
                        continue
                    page = f.read_text(encoding='utf-8', errors='replace')
                    titles = {}
                    for sslug, t in re.findall(r'href="/canzoni/' + re.escape(slug) + r'/([^"/]+)"[^>]*>\s*([^<]+?)\s*<', page):
                        titles.setdefault(title_key(t), sslug)
                    for t in r['tracklist']:
                        sslug = titles.get(title_key(t['title']))
                        if sslug:
                            wanted.setdefault((slug, sslug), []).append((r['releaseId'], t['position'], t['title']))
    print('songs on the site with a title in the catalog(s):', len(wanted), '| tracks', sum(len(v) for v in wanted.values()), flush=True)
    (CACHE / 'wanted.json').write_text(json.dumps([[a, b, v] for (a, b), v in wanted.items()]))
    if songs:
        for (slug, sslug) in sorted(wanted):
            fetch(f'/canzoni/{slug}/{sslug}', CACHE / 'songs' / f'{slug}__{sslug}.html')
        print('done')


if __name__ == '__main__':
    main(sys.argv[1:])
