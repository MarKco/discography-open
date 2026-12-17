import json, re, hashlib, unicodedata, os, random, sys
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
NOTES = re.compile(r'\([^)]*\)|\[[^\]]*\]')
def norm(t):
    t = unicodedata.normalize('NFD', NOTES.sub(' ', t))
    t = ''.join(c for c in t if unicodedata.category(c) != 'Mn').lower()
    t = re.sub(r"['’`]", '', t)
    t = re.sub(r'[^\w]+|_', ' ', t)
    return re.sub(r'\s+', ' ', t).strip()
def norm_artist(a):
    a = norm(re.sub(r'\s*\(\d+\)$', '', a))
    return a[4:] if a.startswith('the ') else a
def key(a, t):
    return hashlib.sha1(f'{norm_artist(a)}|{norm(t)}'.encode()).hexdigest()[:20]
JOIN = re.compile(r'\s*(?:&|/|,|;|\bfeat\.?|\bfeaturing\b|\bwith\b|\band\b|\be\b|\bx\b)\s*', re.I)
def same_artist(w, f):
    return bool(w) and (norm_artist(f) == w or any(norm_artist(p) == w for p in JOIN.split(f)))
def secs(d):
    try:
        p = [int(x) for x in d.strip().split(':')]
    except Exception:
        return None
    if len(p) == 2: return p[0]*60+p[1] or None
    if len(p) == 3: return p[0]*3600+p[1]*60+p[2]
    return None

cat = json.load(open(f'{ROOT}/core/data/src/main/assets/catalog/catalog.json'))
seen, lines = set(), []
for r in cat['records']:
    if r['releaseId'] in seen: continue
    seen.add(r['releaseId'])
    main = (r.get('artists') or [{}])[0].get('name')
    if main and main.lower().startswith('various'): main = None
    for t in r.get('tracklist', []):
        if t.get('type', 'track') != 'track' or not t['title'].strip(): continue
        a = (t.get('artists') or [{}])[0].get('name') or main
        if a: lines.append((a, t['title'], secs(t.get('duration') or ''), r['title'], r['artistsDisplay']))
d = f'{ROOT}/tools/cache/lyrics'
res = dict(found=0, synced=0, plain=0, instr=0, dubious=0, none=0, nocache=0, emptyresp=0)
ex = []
for a, t, s, album, disp in lines:
    f = f'{d}/{key(a, t)}.json'
    if not os.path.exists(f): res['nocache'] += 1; continue
    hits = json.load(open(f))
    if not hits: res['emptyresp'] += 1; res['none'] += 1; continue
    wt = norm(t); wa = norm_artist(a)
    same = [h for h in hits if norm(h.get('trackName', '')) == wt and same_artist(wa, h.get('artistName', '')) and (h.get('instrumental') or h.get('plainLyrics') or h.get('syncedLyrics'))]
    if not same: res['none'] += 1; continue
    fits = same if s is None else [h for h in same if h.get('duration') is None or abs(h['duration'] - s) <= 5]
    if not fits: res['dubious'] += 1; continue
    b = fits[0]
    if not (b.get('syncedLyrics') or b.get('plainLyrics')): res['instr'] += 1; continue
    res['found'] += 1
    if any(h.get('syncedLyrics') for h in fits): res['synced'] += 1
    else: res['plain'] += 1
    ex.append((disp, album, t, fits))
asked = len(lines) - res['nocache']
print('tracks total', len(lines), '| already asked', asked)
print(res)
if asked:
    print('found %.1f%% of asked tracks, synced %.1f%%, none %.1f%%, dubious %.1f%%' % tuple(100*res[k]/asked for k in ('found', 'synced', 'none', 'dubious')))
random.seed(1)
for disp, album, t, fits in random.sample(ex, min(3, len(ex))):
    h = next((h for h in fits if h.get('syncedLyrics')), fits[0])
    txt = h.get('syncedLyrics') or h.get('plainLyrics')
    print('\n---', disp, '|', album, '|', t, '| LRCLIB id', h['id'], '| album on LRCLIB:', h.get('albumName'))
    print('\n'.join(txt.splitlines()[:6]))
