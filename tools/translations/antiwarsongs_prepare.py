"""Prepares the antiwarsongs.org pages for a catalog: matches its main artists to the site's authors (normalized name; "Surname Name" too), downloads the
author pages (the list of that author's songs) and then the pages of the songs whose title is on a track of that artist in the catalog.
Everything lands in tools/cache/antiwarsongs/ (git-ignored): authors.html (listabiografie.php, the <select> of all authors), aw_matched.json
({collection artist id: [name, [[site author id, site name]]]}, one file for every catalog: Discogs artist ids are global), artists/, songs/.
robots.txt only disallows /admin/; User-Agent DiscographyOfflineImporter/1.0; one request every 2 s, stops at 403/429 or a challenge; resumable.
Usage: antiwarsongs_prepare.py <catalog.json>   (then build_translation.py aws --catalog <catalog folder> [--write])"""
import html
import json
import re
import sys
import time
import unicodedata
import urllib.request
from pathlib import Path

CACHE = Path(__file__).resolve().parent.parent / 'cache' / 'antiwarsongs'
UA = {'User-Agent': 'DiscographyOfflineImporter/1.0'}


def norm(x):
    x = unicodedata.normalize('NFKD', html.unescape(x)).encode('ascii', 'ignore').decode().lower().strip()
    x = re.sub(r'^the |, the$', '', x)
    return re.sub(r'[^a-z0-9]+', '', x)


def title_key(t):
    return ' '.join(re.findall(r'[a-z0-9]+', unicodedata.normalize('NFKD', re.sub(r'\(.*?\)|\[.*?\]', '', html.unescape(t)).lower().replace('’', "'")).encode('ascii', 'ignore').decode()))


def fetch(url, dest):
    if dest.exists():
        return True
    try:
        data = urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=30).read()
    except Exception as e:
        print('error', url, e)
        if any(c in str(e) for c in ('403', '429')):
            sys.exit('stopped: the site refuses')
        return False
    if b'challenge' in data[:3000].lower():
        sys.exit('stopped: a challenge')
    dest.write_bytes(data)
    time.sleep(2)
    return True


def main(catalog_path):
    (CACHE / 'artists').mkdir(parents=True, exist_ok=True)
    (CACHE / 'songs').mkdir(parents=True, exist_ok=True)
    authors_html = CACHE / 'authors.html'
    fetch('https://www.antiwarsongs.org/listabiografie.php?lang=it', authors_html)
    authors = {}
    for v, n in re.findall(r'<option value="(\d+)">\s*([^<]*?)\s*(?=<option|</select)', authors_html.read_text(encoding='utf-8', errors='replace')):
        authors.setdefault(norm(n), []).append((v, html.unescape(n)))
    catalog = json.loads(Path(catalog_path).read_text())
    names = {a['artistId']: a['name'] for r in catalog['records'] for a in r.get('artists', [])}
    matched_file = CACHE / 'aw_matched.json'
    matched = json.loads(matched_file.read_text()) if matched_file.exists() else {}
    for aid, name in names.items():
        if str(aid) in matched:
            continue
        found = authors.get(norm(name))
        if not found and len(name.split()) == 2:
            p = name.split()
            found = authors.get(norm(p[1] + p[0]))
        if found:
            matched[str(aid)] = [name, [list(f) for f in found]]
    matched_file.write_text(json.dumps(matched))
    mine = {str(a): matched[str(a)] for a in names if str(a) in matched}
    print('artists', len(names), 'with an author page', len(mine))
    for _, (name, lst) in mine.items():
        for awid, _ in lst:
            fetch(f'https://www.antiwarsongs.org/do_search.php?lang=it&idartista={awid}&stesso=1', CACHE / 'artists' / f'{awid}.html')
    songs_of = {}
    for aid, (name, lst) in mine.items():
        titles = songs_of.setdefault(int(aid), {})
        for awid, _ in lst:
            f = CACHE / 'artists' / f'{awid}.html'
            if f.exists():
                for sid, t in re.findall(r'<a href="canzone\.php\?id=(\d+)&amp;lang=it" class="link">([^<]+)</a>', f.read_text(encoding='utf-8', errors='replace')):
                    titles[title_key(t)] = sid
    wanted = set()
    for r in catalog['records']:
        for a in r.get('artists', []):
            for t in r['tracklist']:
                sid = songs_of.get(a['artistId'], {}).get(title_key(t['title']))
                if sid:
                    wanted.add(sid)
    missing = [s for s in sorted(wanted, key=int) if not (CACHE / 'songs' / f'{s}.html').exists()]
    print('songs with a title in the catalog', len(wanted), 'to download', len(missing))
    for s in missing:
        fetch(f'https://www.antiwarsongs.org/canzone.php?id={s}&lang=it', CACHE / 'songs' / f'{s}.html')
    print('done')


if __name__ == '__main__':
    main(sys.argv[1])
