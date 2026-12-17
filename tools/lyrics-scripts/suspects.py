"""Lists texts in the bundled lyrics that look wrong, to be taken out by hand with tools/lyrics-overrides.json.
Heuristics (no network): empty or under 25 characters, a script (CJK, Cyrillic, Arabic) that the title doesn't have, three or more
"(guitar, vocals)"-style credits (a list of musicians instead of words), a "lyrics not available" placeholder.
Texts in Arabic are often right (Area, Battiato and Eno/Byrne sing in Arabic): look before removing. Prints "<releaseId>|<position>" first."""
import json, os, re, glob
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
cat = json.load(open(f'{ROOT}/core/data/src/main/assets/catalog/catalog.json'))
info = {r['releaseId']: r for r in cat['records']}
def plain(v):
    if v.get('text'): return v['text']
    return '\n'.join(re.sub(r'^(\s*\[[^\]]*\])+\s*', '', l) for l in (v.get('lrc') or '').splitlines())
cjk = re.compile(r'[぀-ヿ一-鿿가-힯]'); cyr = re.compile(r'[Ѐ-ӿ]'); ar = re.compile(r'[؀-ۿ]')
credit = re.compile(r'\((?:lead |backing )?(?:vocals?|guitars?|bass|drums|keyboards?|saxophone|piano)[^)]*\)', re.I)
cands = []
for f in glob.glob(f'{ROOT}/core/data/src/main/assets/catalog/lyrics/[0-9]*.json'):
    rid = int(os.path.basename(f)[:-5]); r = info.get(rid)
    if not r: continue
    for pos, v in json.load(open(f)).items():
        if v.get('instrumental'): continue
        t = plain(v); tr = next((x['title'] for x in r['tracklist'] if x['position'] == pos), ''); why = []
        if len(t.strip()) < 25: why.append('empty or tiny')
        n = len(t)
        if n and len(cjk.findall(t)) / n > 0.2 and not cjk.search(tr + r['title'] + r['artistsDisplay']): why.append('CJK')
        if n and len(cyr.findall(t)) / n > 0.2 and not cyr.search(tr + r['title']): why.append('Cyrillic')
        if n and len(ar.findall(t)) / n > 0.2 and not ar.search(tr + r['title']): why.append('Arabic (often right)')
        if len(credit.findall(t)) >= 3: why.append('list of musicians')
        if re.search(r'(?i)\b(?:lyrics|testo)\b.{0,20}\b(?:not available|non disponibile)', t): why.append('placeholder')
        if why: cands.append((f'{rid}|{pos}', r['artistsDisplay'], r['title'], tr, '; '.join(why), v.get('site') or 'LRCLIB', t[:70].replace('\n', ' / ')))
print(len(cands), 'candidates')
for c in sorted(cands): print(f'{c[0]}  {c[1]} – {c[2]} · {c[3]}  [{c[5]}]  ({c[4]})  «{c[6]}»')
