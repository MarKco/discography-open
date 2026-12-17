"""Tracks that have Genius notes but no lyrics text (they open the "notes only" page in the app), grouped by artist and record,
in tools/cache/lyrics/note-senza-testo.md (git-ignored). Read-only. Run again after `genius-notes --build-only` or a change to the lyrics."""
import json, os, collections
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
CAT = f'{ROOT}/core/data/src/main/assets/catalog'
cat = json.load(open(f'{CAT}/catalog.json'))
by = collections.OrderedDict(); seen = set(); tracks = notes_total = 0
for r in cat['records']:
    rid = r['releaseId']
    if rid in seen: continue
    seen.add(rid)
    nf = f'{CAT}/notes/{rid}.json'
    if not os.path.exists(nf): continue
    notes = json.load(open(nf))
    lf = f'{CAT}/lyrics/{rid}.json'
    lyrics = json.load(open(lf)) if os.path.exists(lf) else {}
    titles = {t['position']: t['title'] for t in r['tracklist']}
    for pos, ns in notes.items():
        v = lyrics.get(pos) or {}
        if v.get('lrc') or v.get('text'): continue
        tracks += 1; notes_total += len(ns)
        by.setdefault(r['artistsDisplay'], collections.OrderedDict()).setdefault((r['title'], r.get('year'), rid), []).append(
            (pos, titles.get(pos, '?'), len(ns), 'strumentale' if v.get('instrumental') else 'senza testo'))
out = [f'# Brani con note Genius ma senza testo', '', f'{tracks} brani, {notes_total} note, {len(by)} artisti.', '']
for artist, albums in sorted(by.items(), key=lambda x: -sum(len(t) for t in x[1].values())):
    out.append(f'## {artist}')
    for (title, year, rid), ts in albums.items():
        out.append(f'- **{title}** ({year or "?"}) — release {rid}')
        out += [f'  - {p} {t}: {n} note ({why})' for p, t, n, why in ts]
    out.append('')
path = f'{ROOT}/tools/cache/lyrics/note-senza-testo.md'
open(path, 'w').write('\n'.join(out))
print(f'{tracks} brani, {notes_total} note -> {path}')
