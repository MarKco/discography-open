import json, os, collections
src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'stats.py')).read().split("cat = json.load")[0]
exec(src)
cat = json.load(open(f'{ROOT}/core/data/src/main/assets/catalog/catalog.json'))
d = f'{ROOT}/tools/cache/lyrics'
seen=set(); R=collections.Counter(); dub=[]; none=[]; per_rel=collections.defaultdict(lambda:[0,0]); deltas=[]
for r in cat['records']:
    if r['releaseId'] in seen: continue
    seen.add(r['releaseId'])
    main=(r.get('artists') or [{}])[0].get('name')
    if main and main.lower().startswith('various'): main=None
    for t in r.get('tracklist',[]):
        if t.get('type','track')!='track' or not t['title'].strip(): continue
        a=(t.get('artists') or [{}])[0].get('name') or main
        if not a: R['no_artist']+=1; continue
        f=f'{d}/{key(a,t["title"])}.json'
        if not os.path.exists(f): R['not_asked_yet']+=1; continue
        per_rel[r['releaseId']][1]+=1
        hits=json.load(open(f)); wt=norm(t['title']); wa=norm_artist(a); s=secs(t.get('duration') or '')
        same=[h for h in hits if norm(h.get('trackName',''))==wt and same_artist(wa,h.get('artistName','')) and (h.get('instrumental') or h.get('plainLyrics') or h.get('syncedLyrics'))]
        label=f"{r['artistsDisplay']} – {r['title']} · {t['position']} {t['title']}"
        if not same: R['none']+=1; none.append(label); continue
        fits=same if s is None else [h for h in same if h.get('duration') is None or abs(h['duration']-s)<=5]
        if not fits:
            best=min(same,key=lambda h:abs(h['duration']-s)); dl=abs(best['duration']-s); deltas.append(dl)
            R['dubious']+=1; dub.append((dl,label,s,best['duration'],bool(best.get('syncedLyrics')))); continue
        b=fits[0]
        if b.get('syncedLyrics') or b.get('plainLyrics'):
            R['found']+=1; R['synced' if any(h.get('syncedLyrics') for h in fits) else 'plain']+=1; per_rel[r['releaseId']][0]+=1
        else: R['instrumental']+=1
asked=sum(v for k,v in R.items() if k in('none','dubious','found','instrumental'))
print(dict(R)); print('asked',asked)
for lo,hi in [(5,8),(8,12),(12,20),(20,40),(40,10**6)]:
    print(f'dubious {lo}-{hi}s:', sum(1 for x in deltas if lo<x<=hi))
print('releases with >=1 lyric:', sum(1 for v in per_rel.values() if v[0]>0), 'of', len(per_rel), '| fully covered:', sum(1 for v in per_rel.values() if v[1] and v[0]==v[1]))
dub.sort()
open(os.path.join(ROOT,'tools','cache','lyrics','report-dubious.txt'),'w').write('\n'.join(f'{dl:5.1f}s  ours {s}s vs {b:.0f}s  synced={sy}  {lab}' for dl,lab,s,b,sy in dub))
open(os.path.join(ROOT,'tools','cache','lyrics','report-none.txt'),'w').write('\n'.join(none))
print('\nclosest dubious (likely fine):'); [print(f'  {dl:4.1f}s {lab}') for dl,lab,s,b,sy in dub[:6]]
print('farthest dubious (likely other version):'); [print(f'  {dl:4.0f}s {lab}') for dl,lab,s,b,sy in dub[-4:]]
print('sample not found:'); [print('  ',x) for x in none[::max(1,len(none)//8)][:8]]
