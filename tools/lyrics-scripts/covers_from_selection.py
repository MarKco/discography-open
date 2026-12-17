"""Turns the codes ticked in proposte-testi.html (tools/lyrics-selection.json, "<releaseId>|<position>|<LRCLIB id>") into tools/lyrics-covers.json:
for each track, the words of the ticked candidate (a cover or another version of the same song), read from the LRCLIB answers cached by title_proposals.py.
If several candidates were ticked for one track the first (the one with the closest length) wins. `importer lyrics` merges the file (plain text, flagged "another version").
  python3 covers_from_selection.py [selection.json]"""
import glob, json, os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
sel = json.load(open(sys.argv[1] if len(sys.argv) > 1 else f'{ROOT}/tools/lyrics-selection.json'))
hits = {}
for f in glob.glob(f'{ROOT}/tools/cache/proposals/l-*.json'):
    try:
        for h in json.load(open(f)): hits[h['id']] = h
    except Exception: pass
cat = json.load(open(f'{ROOT}/core/data/src/main/assets/catalog/catalog.json')); info = {r['releaseId']: r for r in cat['records']}
out = {}; skipped = []
for code in sel:
    rid, pos, hid = code.split('|'); rid = int(rid); hid = int(hid); key = f'{rid}|{pos}'
    h = hits.get(hid); r = info.get(rid); t = next((x for x in r['tracklist'] if x['position'] == pos), None) if r else None
    if not h or not t: skipped.append((code, 'candidato o brano non trovato')); continue
    text = (h.get('plainLyrics') or '\n'.join(re.sub(r'^(\s*\[[^\]]*\])+\s*', '', l) for l in (h.get('syncedLyrics') or '').splitlines())).strip()
    if len(text) < 20: skipped.append((code, 'testo troppo corto')); continue
    if len(re.findall(r'\((?:lead |backing )?(?:vocals?|guitars?|bass|drums|keyboards?|saxophone|piano)[^)]*\)', text, re.I)) >= 3: skipped.append((code, 'il testo è un elenco di musicisti (dato sbagliato di LRCLIB)')); continue
    if key in out: skipped.append((code, f'già scelto un altro candidato per {key}')); continue
    out[key] = {'text': text, 'source': hid, 'from': f"{h['artistName']} — {h['trackName']}", 'mine': f"{r['artistsDisplay']} — {t['title']}"}
json.dump(out, open(f'{ROOT}/tools/lyrics-covers.json', 'w'), ensure_ascii=False, indent=1)
print(len(out), 'tracks written to tools/lyrics-covers.json;', len(skipped), 'skipped')
for c, why in skipped: print('  skipped', c, '-', why)
for k, v in out.items(): print(f"  {v['mine'][:44]:44} <- {v['from'][:50]}")
