import json, os, re
src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'stats.py')).read().split("cat = json.load")[0]
exec(src)
cat = json.load(open(f'{ROOT}/core/data/src/main/assets/catalog/catalog.json'))
d = f'{ROOT}/tools/cache/lyrics'
def last_stamp(lrc):
    m=re.findall(r'\[(\d+):(\d+)', lrc or '')
    return int(m[-1][0])*60+int(m[-1][1]) if m else None
def mmss(x): return f'{int(x)//60}:{int(x)%60:02d}'
seen=set(); rows=[]; tol=12
for r in cat['records']:
    if r['releaseId'] in seen: continue
    seen.add(r['releaseId'])
    main=(r.get('artists') or [{}])[0].get('name')
    if main and main.lower().startswith('various'): main=None
    for t in r.get('tracklist',[]):
        if t.get('type','track')!='track' or not t['title'].strip(): continue
        a=(t.get('artists') or [{}])[0].get('name') or main
        if not a: continue
        f=f'{d}/{key(a,t["title"])}.json'
        if not os.path.exists(f): continue
        hits=json.load(open(f)); wt=norm(t['title']); wa=norm_artist(a); s=secs(t.get('duration') or '')
        same=[h for h in hits if norm(h.get('trackName',''))==wt and same_artist(wa,h.get('artistName','')) and (h.get('instrumental') or h.get('plainLyrics') or h.get('syncedLyrics')) and h.get('duration')]
        if not same or s is None: continue
        if any(abs(h['duration']-s)<=tol for h in same): continue   # accepted now
        # reference = the hit closest in duration, album match first
        ra=norm(r['title'])
        same.sort(key=lambda h:(abs(h['duration']-s)))
        b=same[0]; dl=b['duration']-s; ratio=abs(dl)/s*100
        album_ok = bool(b.get('albumName')) and norm(b['albumName'])==ra
        any_album=[h for h in same if h.get('albumName') and norm(h['albumName'])==ra]
        end=last_stamp(b.get('syncedLyrics'))
        ends_in = (end is not None and end<=s+2)
        versions=len({round(h['duration']/5) for h in same})
        score=0
        score+= 2 if ratio<=20 else (0 if ratio<=40 else -2)
        score+= 2 if album_ok else 0
        score+= 1 if ends_in else (-1 if end is not None else 0)
        score+= 1 if versions<=2 else 0
        verdict='PLAUSIBILE' if score>=3 else ('DA VALUTARE' if score>=1 else 'PROBABILE ALTRA VERSIONE')
        rows.append(dict(abs=abs(dl),dl=dl,ratio=ratio,verdict=verdict,score=score,line=f"{r['artistsDisplay']} – {r['title']} · {t['position']} {t['title']}",ours=s,b=b,album_ok=album_ok,end=end,ends_in=ends_in,versions=versions,n=len(same),r=r))
rows.sort(key=lambda x:(x['abs']))
from collections import Counter
c=Counter(x['verdict'] for x in rows)
out=[f"BRANI DUBBI dopo la soglia di {tol}s: {len(rows)}  ({', '.join(f'{k}: {v}' for k,v in c.items())})",
"""
Come leggere ogni voce
  nostra durata   = durata sul disco (Discogs)
  riferimento     = il testo LRCLIB che userei: stesso titolo e artista, durata più vicina alla nostra (#id su lrclib.net/api/get/<id>)
  scarto          = durata LRCLIB meno la nostra (+ = LRCLIB più lunga), e in % della nostra
  album uguale    = l'album di LRCLIB è lo stesso del nostro disco
  il testo finisce a = ultimo tempo del testo sincronizzato: se cade entro la nostra durata, il testo ci sta (versione più corta/uguale)
  versioni        = quante durate diverse (a gruppi di 5 s) ha LRCLIB per questo titolo: tante = studio, live, edit mischiati
Verdetto (punteggio): scarto <=20% +2, 20-40% 0, >40% -2; album uguale +2; testo finisce entro la nostra durata +1 (oltre -1); <=2 versioni +1
  PLAUSIBILE (>=3) = userei il testo, i tempi vanno ritoccati con + / -
  DA VALUTARE (1-2) = dipende dal brano
  PROBABILE ALTRA VERSIONE (<=0) = non lo userei
"""]
for x in rows:
    b=x['b']
    out.append(f"[{x['verdict']} {x['score']:+d}] {x['line']}\n"
      f"    nostra durata {mmss(x['ours'])}  |  riferimento #{b['id']} \"{b.get('trackName','')}\" — {b.get('artistName','')} — album \"{b.get('albumName','')}\" — {mmss(b['duration'])}\n"
      f"    scarto {x['dl']:+.0f}s ({x['ratio']:.0f}%)  |  album uguale: {'sì' if x['album_ok'] else 'no'}  |  sincronizzato: {'sì' if b.get('syncedLyrics') else 'no'}  |  il testo finisce a {mmss(x['end']) if x['end'] else '-'} ({'dentro' if x['ends_in'] else 'oltre' if x['end'] else '-'} la nostra durata)  |  versioni: {x['versions']} ({x['n']} risultati)")
open(os.path.join(ROOT,'tools','cache','lyrics','report-dubious.txt'),'w').write('\n'.join(out))
print(out[0]); 
for k,v in c.items():
    ex=[x for x in rows if x['verdict']==k]
    print(k, v, '| scarto mediano', sorted(e['abs'] for e in ex)[len(ex)//2] if ex else '-')
print(); print('\n'.join(out[2+0:2+0]) )
print([o for o in out[2:5]][0][:0])
for o in out[2:6]: print(o)
