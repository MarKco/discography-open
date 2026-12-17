"""Prints how many tracks of a catalog have a translation, leaving out what needs none: instrumentals and records by Italian artists
(nationality by the majority of the main artists' MusicBrainz countries, as the app does: a tie or no country is not Italian).
Usage: coverage.py [catalog folder]   (default: the repository's catalog)"""
import json
import sys
from pathlib import Path

root = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).resolve().parents[2] / 'core/data/src/main/assets/catalog'
catalog = json.loads((root / 'catalog.json').read_text())
country = {a['id']: a.get('country') for a in catalog['artists']}


def italian(record):
    votes = [country.get(a['artistId']) for a in record.get('artists', [])]
    votes = [v for v in votes if v]
    it = sum(v == 'IT' for v in votes)
    return bool(votes) and it > len(votes) - it


def load(folder, rid):
    f = root / folder / f'{rid}.json'
    return json.loads(f.read_text()) if f.exists() else {}


rows = {'tot': 0, 'ins': 0, 'none': 0, 'it': 0, 'need': 0, 'done': 0}
for r in catalog['records']:
    L, T, it = load('lyrics', r['releaseId']), load('translations', r['releaseId']), italian(r)
    for t in r['tracklist']:
        rows['tot'] += 1
        l = L.get(t['position'])
        if l and l.get('instrumental') and not (l.get('lrc') or l.get('text')):
            rows['ins'] += 1
        elif it:
            rows['it'] += 1
        elif l is None:
            rows['none'] += 1          # no text in the app: nothing to translate yet
        else:
            rows['need'] += 1
            rows['done'] += t['position'] in T


def pct(a, b):
    return f'{100 * a / b:.1f}%' if b else '-'


print(f'tracce totali                         {rows["tot"]:6}')
print(f'  strumentali (escluse)               {rows["ins"]:6}  {pct(rows["ins"], rows["tot"])}')
print(f'  di artisti italiani (escluse)       {rows["it"]:6}  {pct(rows["it"], rows["tot"])}')
print(f'  senza testo nell\'app (non traducibili) {rows["none"]:4}  {pct(rows["none"], rows["tot"])}')
print(f'tracce che servirebbe tradurre        {rows["need"] + 0:6}  {pct(rows["need"], rows["tot"])} del totale')
print(f'  con traduzione                      {rows["done"]:6}  {pct(rows["done"], rows["need"])} di quelle da tradurre')
print(f'  senza traduzione                    {rows["need"] - rows["done"]:6}  {pct(rows["need"] - rows["done"], rows["need"])}')
