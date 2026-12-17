"""For the tracks still without lyrics (records with a voice only), looks on LRCLIB for songs with the SAME TITLE by other artists and writes
tools/cache/lyrics/proposte-testi.md: a table to edit by hand, putting an X in the first column of the rows where the record's track is a cover of the candidate
(so that candidate's words fit). tools/lyrics-scripts/covers_from_md.py reads the X back into tools/lyrics-covers.json.
  python3 title_proposals.py            candidates only (fast: ~8 minutes, answers cached under tools/cache/proposals/)
  python3 title_proposals.py --authors  also the writer of each candidate from MusicBrainz (3 requests each, 1 a second: slow, resumable)"""
import json, os, re, sys, time, hashlib, unicodedata, urllib.request, urllib.parse, collections
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
CACHE = os.path.join(ROOT, 'tools', 'cache', 'proposals'); os.makedirs(CACHE, exist_ok=True)
OUT = os.path.join(ROOT, 'tools', 'cache', 'lyrics', 'proposte-testi.md')
UA = 'DiscographyOfflineImporter/1.0 (personal offline vinyl catalog)'
AUTHORS = '--authors' in sys.argv
VOICE = {'Rock', 'Pop', 'Folk, World, & Country', 'Funk / Soul', 'Reggae', 'Hip Hop', 'Blues', 'Latin', "Children's", 'Stage & Screen', 'Non-Music'}
GENERIC = {'intro', 'outro', 'interlude', 'untitled', 'medley', 'improvisation', 'prelude', 'prologue', 'epilogue', 'overture', 'reprise', 'finale', 'theme', 'bonus', 'jam', 'solo', 'drum solo', 'encore', 'band introduction', 'introduction', 'a', 'i', 'ii', 'iii'}
last = {'lrclib': 0.0, 'mb': 0.0}

def norm(t, notes=True):
    if notes: t = re.sub(r'\((?!\s*(?:part|pt|parte|[ivx]+\b|\d+\)|intro|outro|reprise|prelude|interlude)).*?\)|\[[^\]]*\]', ' ', t, flags=re.I)
    t = unicodedata.normalize('NFD', t); t = ''.join(c for c in t if unicodedata.category(c) != 'Mn').lower()
    return re.sub(r'[^\w]+', ' ', re.sub(r"['’`]", '', t)).strip()
def get(site, interval, name, url):
    f = os.path.join(CACHE, name)
    if os.path.exists(f): return open(f, encoding='utf-8').read()
    w = interval - (time.time() - last[site])
    if w > 0: time.sleep(w)
    last[site] = time.time()
    try:
        with urllib.request.urlopen(urllib.request.Request(url, headers={'User-Agent': UA}), timeout=40) as r: body = r.read().decode('utf-8', 'replace')
    except urllib.error.HTTPError as e:
        if e.code == 404: body = '[]'
        elif e.code in (429, 503): time.sleep(8); return None
        else: return None
    except Exception: return None
    open(f, 'w', encoding='utf-8').write(body); return body
def secs(d):
    try: p = [int(x) for x in d.split(':')]
    except Exception: return None
    return p[0] * 60 + p[1] if len(p) == 2 else None

cat = json.load(open(f'{ROOT}/core/data/src/main/assets/catalog/catalog.json'))
L = f'{ROOT}/core/data/src/main/assets/catalog/lyrics'
tracks = []; seen = set()
for r in cat['records']:
    if r['releaseId'] in seen: continue
    seen.add(r['releaseId'])
    if not (set(r.get('genres', [])) & VOICE): continue          # only records with a voice
    d = json.load(open(f'{L}/{r["releaseId"]}.json')) if os.path.exists(f'{L}/{r["releaseId"]}.json') else {}
    names = {norm(a['name'], False) for a in r.get('artists', [])}
    for t in r['tracklist']:
        if t.get('type', 'track') != 'track' or t['position'] in d: continue
        n = norm(t['title'])
        if len(n) < 4 or n in GENERIC: continue
        tracks.append((r, t, n, names))
print(len(tracks), 'tracks to look for', flush=True)
by_title = collections.defaultdict(list)
for x in tracks: by_title[x[2]].append(x)
cand = {}
for i, (n, items) in enumerate(by_title.items()):
    title = items[0][1]['title']
    key = 'l-' + hashlib.sha1(n.encode()).hexdigest()[:20] + '.json'
    body = get('lrclib', 0.3, key, 'https://lrclib.net/api/search?track_name=' + urllib.parse.quote(title))
    try: hits = json.loads(body) if body else []
    except Exception: hits = []
    good = [h for h in hits if norm(h.get('trackName', '')) == n and (h.get('plainLyrics') or h.get('syncedLyrics')) and not h.get('instrumental')]
    cand[n] = good
    if (i + 1) % 100 == 0: print(f'  {i + 1}/{len(by_title)} titles', flush=True)

def writers(artist, title):
    """Lyricist/composer of the song as performed by `artist` (MusicBrainz: recording -> work -> artist relations), '' when unknown."""
    key = 'w-' + hashlib.sha1((norm(artist, False) + '|' + norm(title)).encode()).hexdigest()[:20] + '.json'
    f = os.path.join(CACHE, key)
    if os.path.exists(f): return json.load(open(f))
    out = ''
    q = urllib.parse.quote(f'recording:"{title}" AND artist:"{artist}"')
    s = get('mb', 1.1, 's-' + key, f'https://musicbrainz.org/ws/2/recording?query={q}&fmt=json&limit=3')
    try: recs = json.loads(s).get('recordings', []) if s else []
    except Exception: recs = []
    for rec in recs[:2]:
        if rec.get('score', 0) < 85: continue
        rr = get('mb', 1.1, 'r-' + rec['id'] + '.json', f'https://musicbrainz.org/ws/2/recording/{rec["id"]}?inc=work-rels&fmt=json')
        try: rels = json.loads(rr).get('relations', []) if rr else []
        except Exception: rels = []
        wid = next((x['work']['id'] for x in rels if x.get('work')), None)
        if not wid: continue
        ww = get('mb', 1.1, 'k-' + wid + '.json', f'https://musicbrainz.org/ws/2/work/{wid}?inc=artist-rels&fmt=json')
        try: rels = json.loads(ww).get('relations', []) if ww else []
        except Exception: rels = []
        ly = sorted({x['artist']['name'] for x in rels if x.get('type') == 'lyricist' and x.get('artist')})
        wr = sorted({x['artist']['name'] for x in rels if x.get('type') in ('writer', 'composer') and x.get('artist')})
        out = ('testo: ' + ', '.join(ly) if ly else '') + (' · ' if ly and wr else '') + ('musica/autori: ' + ', '.join(wr) if wr else '')
        if out: break
    json.dump(out, open(f, 'w')); return out

rows = collections.OrderedDict(); n_cand = 0; with_cand = 0
for r, t, n, names in sorted(tracks, key=lambda x: (x[0]['artistsDisplay'], x[0]['title'], x[1]['position'])):
    dur = secs(t.get('duration') or '')
    ok = [h for h in cand.get(n, []) if norm(h.get('artistName', ''), False) not in names]
    seen_artist = set(); pick = []
    for h in sorted(ok, key=lambda h: (abs((h.get('duration') or 0) - dur) if dur and h.get('duration') else 999, h.get('albumName') is None)):
        a = norm(h['artistName'], False)
        if a in seen_artist: continue
        seen_artist.add(a); pick.append(h)
        if len(pick) == 2: break
    if not pick: continue
    with_cand += 1; n_cand += len(pick)
    rows.setdefault((r['artistsDisplay'], r['title'], r['releaseId'], r.get('year')), []).append((t, pick))

md = ['# Proposte di testi per i brani senza testo', '',
      f'{with_cand} brani dei dischi con voce hanno almeno un candidato con lo stesso titolo ({n_cand} voci). **Come usarlo**: spunta la casella (`- [x]`) delle voci in cui il tuo brano è una cover (o una versione) del candidato: quel testo andrà bene. Nell\'anteprima di Markdown puoi cliccare le caselle; altrimenti cambia `[ ]` in `[x]` a mano. Lascia vuote le altre. Poi dimmelo e applico le voci spuntate.', '',
      'Il candidato viene da LRCLIB (stesso titolo, artista diverso, con testo). Per ogni voce: **artista — brano** come nel tuo database, poi **chi lo esegue** nella versione trovata (album, durata)' + (' e **l\'autore** secondo MusicBrainz.' if AUTHORS else ' (l\'autore secondo MusicBrainz non è ancora calcolato).') + ' Il codice tra apici in fondo serve a me: non toccarlo.', '']
for (artist, title, rid, year), items in rows.items():
    md += [f'## {artist} — {title} ({year or "?"})', '']
    for t, pick in items:
        for h in pick:
            au = writers(h['artistName'], t['title']) if AUTHORS else ''
            dur = f"{int(h['duration']) // 60}:{int(h['duration']) % 60:02d}" if h.get('duration') else '?'
            mine = ', '.join(x['name'] for x in t.get('artists', []) if x.get('name')) or artist   # the track's own artist on a compilation, else the record's
            md.append(f"- [ ] **{mine} — {t['position']} {t['title']}** ({t.get('duration') or '?'}) ← _{h['artistName']}_" + (f" — {h['albumName']}" if h.get('albumName') else '') + f" ({dur})" + (f" — {au}" if au else '') + f" `{rid}|{t['position']}|{h['id']}`")
    md.append('')
# The same proposals as a page to open in the browser (real checkboxes, search, export): tools/cache/lyrics/proposte-testi.html
data = []
for (artist, title, rid, year), items in rows.items():
    group = {'disco': f'{artist} — {title} ({year or "?"})', 'voci': []}
    for t, pick in items:
        for h in pick:
            mine = ', '.join(x['name'] for x in t.get('artists', []) if x.get('name')) or artist
            dur = f"{int(h['duration']) // 60}:{int(h['duration']) % 60:02d}" if h.get('duration') else '?'
            group['voci'].append({'codice': f"{rid}|{t['position']}|{h['id']}", 'mio': f"{mine} — {t['position']} {t['title']}", 'mia_durata': t.get('duration') or '?',
                                  'esecutore': h['artistName'], 'album': h.get('albumName') or '', 'durata': dur, 'autore': (writers(h['artistName'], t['title']) if AUTHORS else '')})
    data.append(group)
PAGE = """<!doctype html><html lang="it"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Proposte di testi</title>
<style>body{font:15px/1.4 system-ui,sans-serif;margin:0;color:#222;background:#faf7f2}header{position:sticky;top:0;background:#fff;border-bottom:1px solid #ddd;padding:10px 16px;z-index:2}
h1{font-size:18px;margin:0 0 6px}input[type=search]{width:min(420px,60%);padding:6px 8px;font-size:15px}button{padding:6px 12px;font-size:14px;margin-left:6px;cursor:pointer}
main{padding:8px 16px 80px;max-width:1100px}h2{font-size:16px;margin:22px 0 6px;color:#7a3b1d}label.row{display:flex;gap:10px;align-items:flex-start;padding:6px 8px;border-radius:6px}
label.row:hover{background:#f0e8dc}label.row input{margin-top:4px;transform:scale(1.3)}.mio{font-weight:600}.sub{color:#555}.aut{color:#2b6b3a}.sel{background:#e3f1e1}small{color:#777}
@media(prefers-color-scheme:dark){body{background:#1c1b19;color:#eee}header{background:#252320;border-color:#444}h2{color:#e0a07f}label.row:hover{background:#2e2b27}.sub{color:#bbb}.sel{background:#243424}.aut{color:#8fd19e}}</style></head><body>
<header><h1>Proposte di testi</h1><input type="search" id="q" placeholder="Cerca artista, brano, esecutore..."> <button id="exp">Esporta le X</button> <button id="cp">Copia i codici</button> <span id="n"></span><br>
<small>Spunta le voci in cui il tuo brano è una cover (o una versione) del candidato. La selezione resta salvata in questo browser; "Esporta" scarica proposte-selezionate.json da passare a `covers_from_selection.py`.</small></header><main id="m"></main>
<script>const DATA=__DATA__;const KEY="proposte-testi-v1";let sel=new Set(JSON.parse(localStorage.getItem(KEY)||"[]"));
const m=document.getElementById("m"),q=document.getElementById("q"),n=document.getElementById("n");
function esc(s){return String(s).replace(/[&<>"]/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]))}
function render(){const f=q.value.trim().toLowerCase();m.innerHTML="";for(const g of DATA){const v=g.voci.filter(x=>!f||(g.disco+" "+x.mio+" "+x.esecutore+" "+x.album).toLowerCase().includes(f));if(!v.length)continue;
const h=document.createElement("h2");h.textContent=g.disco;m.appendChild(h);for(const x of v){const l=document.createElement("label");l.className="row"+(sel.has(x.codice)?" sel":"");
l.innerHTML='<input type="checkbox" '+(sel.has(x.codice)?"checked":"")+'><span><span class="mio">'+esc(x.mio)+'</span> <small>('+esc(x.mia_durata)+')</small><br><span class="sub">← '+esc(x.esecutore)+(x.album?" — "+esc(x.album):"")+" ("+esc(x.durata)+")</span>"+(x.autore?'<br><span class="aut">'+esc(x.autore)+"</span>":"")+"</span>";
l.querySelector("input").onchange=e=>{e.target.checked?sel.add(x.codice):sel.delete(x.codice);localStorage.setItem(KEY,JSON.stringify([...sel]));l.className="row"+(e.target.checked?" sel":"");cnt()};m.appendChild(l)}}cnt()}
function cnt(){n.textContent=sel.size+" selezionate"}
q.oninput=render;document.getElementById("exp").onclick=()=>{const a=document.createElement("a");a.href=URL.createObjectURL(new Blob([JSON.stringify([...sel],null,1)],{type:"application/json"}));a.download="proposte-selezionate.json";a.click()};
document.getElementById("cp").onclick=()=>navigator.clipboard.writeText(JSON.stringify([...sel])).then(()=>alert("Copiati "+sel.size+" codici"));render();</script></body></html>"""
open(os.path.join(ROOT, 'tools', 'cache', 'lyrics', 'proposte-testi.html'), 'w').write(PAGE.replace('__DATA__', json.dumps(data, ensure_ascii=False)))
open(OUT, 'w').write('\n'.join(md)); print('written', OUT, '|', with_cand, 'tracks with candidates,', n_cand, 'rows')
