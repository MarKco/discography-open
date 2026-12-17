"""How many Genius notes find their line with the exact phrase (as layoutNotes did before the fallback). Python replica of core:model LyricNotes.kt, read-only; see fallback.py for the head/tail fallback."""
import json,os,re,sys,unicodedata,collections
ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
root=ROOT+'/core/data/src/main/assets/catalog/'
def norm(t):
    t=unicodedata.normalize('NFD',t); t=re.sub(r'\p{Mn}+','',t) if False else ''.join(c for c in t if unicodedata.category(c)!='Mn')
    t=t.lower(); t=re.sub(r"['’`]",'',t); return re.sub(r'[^\w]+',' ',t).replace('_',' ').strip()
def lines(tl):
    if tl.get('lrc'):
        out=[]
        for raw in tl['lrc'].splitlines():
            raw=raw.strip()
            if not raw: continue
            m=re.match(r'^(\[\d+:\d+(?:[.:]\d+)?\])+',raw)
            if m: out.append(raw[m.end():].strip())
            elif re.match(r'^\[[a-z]+:.*\]$',raw,re.I): pass
            else: out.append(raw)
        return out
    return (tl.get('text') or '').replace('\r\n','\n').strip().split('\n')
stats=collections.Counter(); misses=[]
for f in sorted(x for x in os.listdir(root+'notes') if x.endswith('.json')):
    rid=f[:-5]; notes=json.load(open(root+'notes/'+f)); lp=root+'lyrics/'+f
    L=json.load(open(lp)) if os.path.exists(lp) else {}
    for pos,ns in notes.items():
        tl=L.get(pos)
        has=bool(tl and (tl.get('lrc') or tl.get('text')))
        if not has: stats['brani senza testo (note solo generali)']+=1; stats['note su brani senza testo']+=len(ns); continue
        ls=lines(tl); whole=' '+' '.join(w for w in (norm(l) for l in ls) if w)+' '
        stats['brani con testo e note']+=1
        for n in ns:
            if n.get('description'): stats['descrizioni']+=1; continue
            fr=norm(n.get('fragment',''))
            if len(fr)<4: stats['senza frammento/intestazione']+=1; continue
            if (' '+fr+' ') in whole or (' '+fr) in whole: stats['agganciate']+=1
            else:
                stats['frammento non trovato']+=1
                if len(misses)<400: misses.append((rid,pos,fr,tl.get('other'),n.get('votes')))
tot=sum(stats[k] for k in ['agganciate','frammento non trovato','senza frammento/intestazione'])
for k,v in stats.items(): print(f'{v:6d} {k}')
print('totale note con testo e frammento:',tot,' agganciate: %.1f%%'%(100*stats['agganciate']/max(1,tot)))
