"""Cross-check bundled lyrics against toptesti.it and rockit.it (independent sites) where those have the same song.
Targets: (A) every text flagged as another version, (B) a random sample of strict LRCLIB texts (error-rate estimate).
Reuses the importer's caches (tools/cache/toptesti, tools/cache/rockit), same file names; one request a second per site."""
import json, os, re, random, time, hashlib, unicodedata, urllib.request, urllib.parse, collections, sys
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
L = f'{ROOT}/core/data/src/main/assets/catalog/lyrics'
OUT = os.path.join(ROOT, 'tools', 'cache', 'lyrics')
UA = 'DiscographyOfflineImporter/1.0 (personal offline vinyl catalog)'
SAMPLE = 150
last = collections.defaultdict(float)

def decode(b):
    try: return b.decode('utf-8')
    except UnicodeDecodeError: return b.decode('latin-1')

def get(site, cachedir, name, url, form=None):
    f = f'{cachedir}/{name}'
    if os.path.exists(f): return open(f, encoding='utf-8', errors='replace').read()
    w = 1.1 - (time.time() - last[site])
    if w > 0: time.sleep(w)
    last[site] = time.time()
    req = urllib.request.Request(url, data=urllib.parse.urlencode(form).encode() if form else None, headers={'User-Agent': UA})
    try:
        with urllib.request.urlopen(req, timeout=40) as r: body = decode(r.read())
    except urllib.error.HTTPError as e:
        if e.code != 404: print('  !', url, e.code); return None
        body = ''
    except Exception as e:
        print('  !', url, e); return None
    os.makedirs(cachedir, exist_ok=True); open(f, 'w', encoding='utf-8').write(body); return body

def name_key(s):
    s = unicodedata.normalize('NFD', s); s = ''.join(c for c in s if unicodedata.category(c) != 'Mn').lower()
    s = re.sub(r"['’`]", '', s); return re.sub(r'[^\w]+', ' ', s).strip()
def h16(s): return hashlib.sha1(s.encode()).hexdigest()[:16]
def exact(t):
    t = unicodedata.normalize('NFD', t); t = ''.join(c for c in t if unicodedata.category(c) != 'Mn').lower()
    return re.sub(r'[^\w]+', ' ', re.sub(r"['’`]", '', t)).strip()
def clean(t):
    t = re.sub(r'\([^)]*\)|\[[^\]]*\]', ' ', t)
    t = re.sub(r'^\s*(?:part|pt\.?|parte)\s*\w+\s*[:.\-–]\s*', '', t, flags=re.I); t = re.sub(r'^\s*\d{1,2}\s*[.)\-–]\s+', '', t)
    for sep in [' = ', ' - ', ' – ', ' / ']: t = t.split(sep)[0]
    return exact(t)
def unesc(s):
    return (s.replace('&amp;', '&').replace('&quot;', '"').replace('&#039;', "'").replace('&#39;', "'").replace('&apos;', "'").replace('&nbsp;', ' '))

# ---- the two sites
TT = f'{ROOT}/tools/cache/toptesti'; RK = f'{ROOT}/tools/cache/rockit'
os.makedirs(TT, exist_ok=True); os.makedirs(RK, exist_ok=True)
SONG = re.compile(r'<a[^>]*href="(/testo_[^"]+)"[^>]*>(.*?)</a>', re.S)
def toptesti_text(artist, title):
    body = get('tt', TT, f'search-{h16(name_key(artist))}.json', 'https://www.toptesti.it/SrvRicerca', {'parola': artist, 'azione': '1'})
    try: res = json.loads(body) if body else []
    except Exception: res = []
    art = [x for x in res if str(x.get('idTesto')) == '-1' and name_key(x.get('artista', '')) == name_key(artist)]
    if not art: return None
    page = art[0]['urlPagina']
    html = get('tt', TT, f"artist-{page.strip('/')}.html", 'https://www.toptesti.it' + page) or ''
    songs = [(u, re.sub(r'\s+', ' ', unesc(re.sub(r'<[^>]+>', '', t))).strip()) for u, t in SONG.findall(html)]
    pick = next((u for u, t in songs if exact(t) == exact(title)), None) or next((u for u, t in songs if len(clean(title)) >= 3 and clean(t) == clean(title)), None)
    if not pick: return None
    p = get('tt', TT, f"song-{pick.strip('/')}.html", 'https://www.toptesti.it' + pick) or ''
    m = re.search(r'<p class="testo" id="testoOriginale">(.*?)</p>', p, re.S)
    if not m: return None
    t = unesc(re.sub(r'<[^>]+>', '', re.sub(r'<br\s*/?>', '\n', m.group(1), flags=re.I)))
    lines = [x.strip() for x in t.splitlines()]
    if lines and lines[0].startswith('(') and lines[0].endswith(')'): lines = lines[1:]
    return '\n'.join(lines).strip() or None

bands = {re.sub(r'[^a-z0-9]', '', unicodedata.normalize('NFD', x).lower()): x for x in re.findall(r'<loc>https://www.rockit.it/([^/<]+)</loc>', open(f'{RK}/sitemap-band.xml').read())}
LIST = re.compile(r"""<a href="(https://www\.rockit\.it/[^/"]+/canzone/[^"]+)" class='list'><span class='tito'>(.*?) testo</span>""", re.S)
def rockit_text(artist, title):
    band = bands.get(re.sub(r'[^a-z0-9]', '', ''.join(c for c in unicodedata.normalize('NFD', artist).lower() if unicodedata.category(c) != 'Mn')))
    if not band: return None
    lst = get('rk', RK, f'testi-{band}.html', f'https://www.rockit.it/{band}/testi') or ''
    items = [(u, unesc(t).strip()) for u, t in LIST.findall(lst)]
    pick = next((u for u, t in items if exact(t) == exact(title)), None)
    if not pick: return None
    p = get('rk', RK, f"song-{pick.rsplit('/', 1)[1]}.html", pick) or ''
    m = re.search(r'<h2>TESTO</h2>(.*?)<h2>ALBUM E INFORMAZIONI</h2>', p, re.S)
    if not m: return None
    t = unesc(re.sub(r'<[^>]+>', '', re.sub(r'<br\s*/?>[ \t]*\r?\n?', '\n', m.group(1)).replace('</p>', '\n\n')))
    t = re.sub(r'(?<=[^\W\d_])\?(?=[^\W\d_])', "'", t).strip()
    return None if not t or t.lower() == '(instrumental)' else t

# ---- targets
cat = json.load(open(f'{ROOT}/core/data/src/main/assets/catalog/catalog.json'))
info = {r['releaseId']: r for r in cat['records']}
def plain(v):
    if v.get('text'): return v['text']
    return '\n'.join(re.sub(r'^(\s*\[[^\]]*\])+\s*', '', l) for l in (v.get('lrc') or '').splitlines())
A, B = [], []
for rid, r in info.items():
    f = f'{L}/{rid}.json'
    if not os.path.exists(f): continue
    artist = (r.get('artists') or [{}])[0].get('name', '')
    if not artist or artist.lower().startswith('various'): continue
    for pos, v in json.load(open(f)).items():
        if v.get('instrumental') or v.get('site'): continue
        tr = next((t for t in r['tracklist'] if t['position'] == pos), None)
        if not tr: continue
        row = (rid, pos, artist, tr['title'], r['title'], plain(v), bool(v.get('other')))
        (A if v.get('other') else B).append(row)
random.Random(7).shuffle(B); B = B[:SAMPLE]
print(f'targets: {len(A)} other-version texts, {len(B)} random strict texts', flush=True)

def words(t): return [w for w in re.findall(r'\w+', exact(t)) if len(w) > 1]
def sim(a, b):
    x, y = set(words(a)), set(words(b))
    return len(x & y) / len(x | y) if x and y else 0.0

rows = []
for group, name in ((A, 'altra versione'), (B, 'campione LRCLIB')):
    for i, (rid, pos, artist, title, album, text, other) in enumerate(group):
        for site, fn in (('toptesti', toptesti_text), ('rockit', rockit_text)):
            other_text = fn(artist, title)
            if other_text: rows.append(dict(group=name, site=site, rid=rid, pos=pos, artist=artist, title=title, album=album, sim=sim(text, other_text), ours=text[:140].replace('\n', ' / '), theirs=other_text[:140].replace('\n', ' / ')))
        if (i + 1) % 25 == 0: print(f'  {name}: {i + 1}/{len(group)}, {len(rows)} comparisons', flush=True)

def verdict(s): return 'accordo' if s >= 0.75 else ('parziale' if s >= 0.5 else 'DISACCORDO')
out = []
for g in ('altra versione', 'campione LRCLIB'):
    rs = [r for r in rows if r['group'] == g]
    c = collections.Counter(verdict(r['sim']) for r in rs)
    tracks = {(r['rid'], r['pos']) for r in rs}
    out.append(f'{g}: {len(tracks)} brani confrontabili con almeno un sito, {len(rs)} confronti -> {dict(c)}')
out.append('\nDISACCORDI e PARZIALI (somiglianza < 0.75):')
for r in sorted(rows, key=lambda r: r['sim']):
    if r['sim'] >= 0.75: continue
    out.append(f"[{verdict(r['sim'])} {r['sim']:.2f}] {r['group']} | {r['site']} | {r['artist']} – {r['album']} · {r['pos']} \"{r['title']}\" (release {r['rid']})\n    nostro:  {r['ours']}\n    {r['site']}: {r['theirs']}")
open(os.path.join(OUT, 'crosscheck-report.txt'), 'w').write('\n'.join(out))
json.dump(rows, open(os.path.join(OUT, 'crosscheck-rows.json'), 'w'), ensure_ascii=False)
print('\n'.join(out[:3]))
