"""Artists with the most tracks that still need a translation (same rules as coverage.py), for one or more catalog folders.
Usage: gaps.py [catalog folder …] [--top N]"""
import json
import sys
from collections import Counter
from pathlib import Path

args = [a for a in sys.argv[1:] if not a.startswith('--')]
top = 40
if '--top' in sys.argv:
    top = int(sys.argv[sys.argv.index('--top') + 1])
    args = [a for a in args if a != str(top)]
roots = [Path(a) for a in args] or [Path(__file__).resolve().parents[2] / 'core/data/src/main/assets/catalog']
need, done = Counter(), Counter()
for root in roots:
    catalog = json.loads((root / 'catalog.json').read_text())
    country = {a['id']: a.get('country') for a in catalog['artists']}

    def load(folder, rid):
        f = root / folder / f'{rid}.json'
        return json.loads(f.read_text()) if f.exists() else {}

    for r in catalog['records']:
        votes = [country.get(a['artistId']) for a in r.get('artists', [])]
        votes = [v for v in votes if v]
        if votes and sum(v == 'IT' for v in votes) > len(votes) / 2:
            continue
        L, T = load('lyrics', r['releaseId']), load('translations', r['releaseId'])
        name = r['artists'][0]['name'] if r.get('artists') else '?'
        for t in r['tracklist']:
            l = L.get(t['position'])
            if not l or (l.get('instrumental') and not (l.get('lrc') or l.get('text'))):
                continue
            (done if t['position'] in T else need)[name] += 1
for name, n in need.most_common(top):
    print(f'{n:4} senza, {done[name]:4} con   {name}')
