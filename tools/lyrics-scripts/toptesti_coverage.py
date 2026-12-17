import json, re, os, time, unicodedata, collections, urllib.request, urllib.parse, hashlib
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))); CACHE=f'{ROOT}/tools/cache/toptesti'
UA='DiscographyOfflineImporter/1.0 (personal offline vinyl catalog)'
last=[0.0]
def fetch(name,url,data=None):
    f=f'{CACHE}/{name}'
    if os.path.exists(f): return open(f,encoding='utf-8',errors='replace').read()
    w=1.1-(time.time()-last[0]); 
    if w>0: time.sleep(w)
    last[0]=time.time()
    req=urllib.request.Request(url,data=urllib.parse.urlencode(data).encode() if data else None,headers={'User-Agent':UA})
    try:
        with urllib.request.urlopen(req,timeout=40) as r: body=r.read().decode('utf-8',errors='replace')
    except urllib.error.HTTPError as e:
        body='' if e.code==404 else None
        if body is None: print('  !',url,e.code); return None
    except Exception as e:
        print('  !',url,e); return None
    open(f,'w',encoding='utf-8').write(body); return body
def norm(t):
    t=unicodedata.normalize('NFD',t); t=''.join(c for c in t if unicodedata.category(c)!='Mn').lower()
    t=re.sub(r"['’`]","",t); return re.sub(r'[^\w]+',' ',t).strip()
def clean(t):
    t=re.sub(r'\([^)]*\)|\[[^\]]*\]',' ',t)
    t=re.sub(r'^\s*(?:part|pt\.?|parte)\s*\w+\s*[:.\-–]\s*','',t,flags=re.I); t=re.sub(r'^\s*\d{1,2}\s*[.)\-–]\s+','',t)
    for sep in [' = ',' - ',' – ',' / ',' : ']: t=t.split(sep)[0]
    return norm(t)
cat=json.load(open(f'{ROOT}/core/data/src/main/assets/catalog/catalog.json'))
missing=collections.defaultdict(list); seen=set()
for r in cat['records']:
    if r['releaseId'] in seen: continue
    seen.add(r['releaseId'])
    a=(r.get('artists') or [{}])[0].get('name','')
    if not a or a.lower().startswith('various'): continue
    f=f'{ROOT}/core/data/src/main/assets/catalog/lyrics/{r["releaseId"]}.json'
    have=set(json.load(open(f)).keys()) if os.path.exists(f) else set()
    for t in r['tracklist']:
        if t.get('type','track')=='track' and t['position'] not in have: missing[a].append((r['releaseId'],t['position'],t['title'],r['title']))
print(sum(len(v) for v in missing.values()),'missing tracks,',len(missing),'artists')
found_artists=0; strict=0; loose=0; matches={}
for n,(a,tracks) in enumerate(sorted(missing.items(),key=lambda x:-len(x[1]))):
    body=fetch('s-'+hashlib.sha1(norm(a).encode()).hexdigest()[:16]+'.json','https://www.toptesti.it/SrvRicerca',{'parola':a,'azione':'1'})
    try: res=json.loads(body) if body else []
    except Exception: res=[]
    art=[x for x in res if x.get('idTesto') in ('-1',-1) and norm(x.get('artista',''))==norm(a)]
    if not art: continue
    found_artists+=1
    page=fetch('a-'+art[0]['urlPagina'].strip('/')+'.html','https://www.toptesti.it'+art[0]['urlPagina'])
    songs=re.findall(r'<a[^>]*href="(/testo_[^"]+)"[^>]*>(.*?)</a>',page or '',re.S)
    songs=[(u,re.sub(r'\s+',' ',re.sub(r'<[^>]+>','',t)).strip()) for u,t in songs]
    s={norm(t):u for u,t in songs}; l={clean(t):u for u,t in songs}
    for rid,pos,title,album in tracks:
        if norm(title) in s: strict+=1; matches[f'{rid}|{pos}']=('strict',s[norm(title)])
        elif len(clean(title))>=3 and clean(title) in l: loose+=1; matches[f'{rid}|{pos}']=('loose',l[clean(title)])
    if (n+1)%25==0: print(f'  {n+1}/{len(missing)} artists asked: {found_artists} on toptesti, {strict} strict + {loose} loose matches so far')
json.dump(matches,open(f'{CACHE}/matches-preview.json','w'))
print(f'DONE artists on toptesti: {found_artists}/{len(missing)} | tracks matched strict {strict}, loose {loose}')
