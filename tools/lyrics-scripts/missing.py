"""Lists the tracks that have no lyrics and are not known as instrumental (a track an importer step marked instrumental is left out),
grouped by artist and record, in tools/cache/lyrics/missing-lyrics.txt (git-ignored). Read-only. Run again after any change to the lyrics."""
import json, os, collections
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
cat = json.load(open(f'{ROOT}/core/data/src/main/assets/catalog/catalog.json'))
L = f'{ROOT}/core/data/src/main/assets/catalog/lyrics'
by = collections.OrderedDict(); total = have = instr = 0; seen = set()
for r in cat['records']:
    if r['releaseId'] in seen: continue
    seen.add(r['releaseId'])
    f = f'{L}/{r["releaseId"]}.json'; d = json.load(open(f)) if os.path.exists(f) else {}
    artist = r['artistsDisplay']
    for t in r['tracklist']:
        if t.get('type', 'track') != 'track': continue
        total += 1; v = d.get(t['position'])
        if v is None: by.setdefault(artist, collections.OrderedDict()).setdefault((r['title'], r.get('year'), r['releaseId'], ', '.join(r.get('genres', []))), []).append((t['position'], t['title'], t.get('duration') or ''))
        elif v.get('instrumental'): instr += 1
        else: have += 1
missing = sum(len(t) for a in by.values() for t in a.values())
out = [f'BRANI SENZA TESTO E NON NOTI COME STRUMENTALI: {missing}  (con testo {have}, strumentali {instr}, totale {total})',
       f'{len(by)} artisti, {sum(len(a) for a in by.values())} dischi. Ordinati per numero di brani mancanti.', '']
for artist, albums in sorted(by.items(), key=lambda x: -sum(len(t) for t in x[1].values())):
    n = sum(len(t) for t in albums.values())
    out.append(f'== {artist}  ({n} brani)')
    for (title, year, rid, genres), tracks in albums.items():
        out.append(f'  {title} ({year or "?"}) [release {rid}; {genres or "-"}] — {len(tracks)} brani')
        out += [f'      {p:5} {t}  {dur}'.rstrip() for p, t, dur in tracks]
    out.append('')
path = os.path.join(ROOT, 'tools', 'cache', 'lyrics', 'missing-lyrics.txt')
open(path, 'w').write('\n'.join(out))
print(out[0]); print(out[1]); print('written:', path)
