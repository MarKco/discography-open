#!/usr/bin/env python3
"""Italian translation of the Genius notes (core/data/src/main/assets/catalog/notes -> notes-it), done by hand in batches.

  translate.py stats                 how much is translated / left / already Italian
  translate.py batch [CHARS] [OUT]   write the next batch (about CHARS characters, default 24000) to OUT
                                     (default tools/cache/notes-it/batch.json): [{"id": "release|pos|idx", "text": "..."}]
  translate.py chunks N [CHARS]      write N work files tools/cache/notes-it/chunks/c-<n>.json (about CHARS characters each, default 40000) with the next
                                     texts nobody was given yet, for parallel translators (each writes tools/cache/notes-it/out/<chunk>-<k>.json)
  translate.py collect               apply every file in tools/cache/notes-it/out/ (checked), move applied ones to out/done/, chunks that are
                                     complete to chunks/done/; chunks with missing texts are reported
  translate.py export [PARTS]        write everything still to translate for ANOTHER translator (an AI, a person): tools/cache/notes-it/da-tradurre.json, or
                                     da-tradurre-01.json … when PARTS > 1: {"istruzioni": "...", "note": [{"id", "tipo", "frammento", "testo", "italiano": ""}]}
  translate.py import FILE...        read those files back (the "italiano" fields filled in), check and merge them like `apply`
  translate.py apply FILE            merge FILE ({"release|pos|idx": "testo italiano"}) into notes-it/<release>.json

Identical texts are asked once and copied by `apply`. Order of work: whole albums, releases already started first. Notes that already look Italian are
skipped (a stopword count, see looks_italian). Aligned by index with the notes of notes/<release>.json; "" = not translated yet.
Standard library only, resumable: what is in notes-it is never asked again.
"""
import glob, json, os, re, sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
CAT = os.path.join(ROOT, 'core/data/src/main/assets/catalog')
NOTES, IT = os.path.join(CAT, 'notes'), os.path.join(CAT, 'notes-it')
WORK = os.path.join(ROOT, 'tools/cache/notes-it')
SKIPPED = os.path.join(WORK, 'already-italian.json')  # cache of ids that need no translation

IT_WORDS = set('il lo la i gli le un una di del della dei delle che non per con sono è come ma anche questo questa nel nella più quando si ha hanno essere stato'.split())
EN_WORDS = set('the and of to in is that it for with as was this are by on be his her they their he she has have but not from at an or which when'.split())


def looks_italian(text):
    words = re.findall(r"[a-zàèéìòù']+", text.lower())
    if len(words) < 4:
        return False
    it = sum(w in IT_WORDS for w in words)
    en = sum(w in EN_WORDS for w in words)
    return it > en * 1.5 and it >= 2


def load(path):
    try:
        return json.load(open(path))
    except FileNotFoundError:
        return {}


def all_notes():
    """Yield (id, note) in the order of work."""
    items = []
    for f in sorted(glob.glob(os.path.join(NOTES, '*.json'))):
        rid = os.path.basename(f)[:-5]
        for pos, notes in json.load(open(f)).items():
            for i, n in enumerate(notes):
                items.append((f'{rid}|{pos}|{i}', n))
    # Whole albums, song by song: releases that already have translations first (so they get finished), then the others, by release id;
    # inside a release the notes keep the order of the file (track after track, the description first).
    started = {os.path.basename(f)[:-5] for f in glob.glob(os.path.join(IT, '*.json'))}
    order = {}
    for i, _ in items:
        order.setdefault(i.split('|')[0], len(order))
    items.sort(key=lambda x: (x[0].split('|')[0] not in started, int(x[0].split('|')[0]), order[x[0].split('|')[0]]))
    return items


def translated_ids():
    done = set()
    for f in glob.glob(os.path.join(IT, '*.json')):
        rid = os.path.basename(f)[:-5]
        for pos, texts in json.load(open(f)).items():
            for i, t in enumerate(texts):
                if t:
                    done.add(f'{rid}|{pos}|{i}')
    return done


def italian_ids(items):
    cache = set(load(SKIPPED)) if os.path.exists(SKIPPED) else set()
    if not cache:
        cache = {i for i, n in items if looks_italian(n['text'])}
        os.makedirs(WORK, exist_ok=True)
        json.dump(sorted(cache), open(SKIPPED, 'w'))
    return cache


def stats():
    items = all_notes(); done = translated_ids(); ita = italian_ids(items)
    todo = [(i, n) for i, n in items if i not in done and i not in ita]
    ch = lambda l: sum(len(n['text']) for _, n in l)
    print(f'notes {len(items)}  translated {len(done)}  already Italian {len(ita)}  left {len(todo)} ({ch(todo)} chars)')
    d = [(i, n) for i, n in todo if n.get('description')]
    print(f'descriptions left {len(d)} ({ch(d)} chars)')


def batch(limit, out):
    items = all_notes(); done = translated_ids(); ita = italian_ids(items)
    chosen, size, seen = [], 0, set()
    for i, n in items:
        if i in done or i in ita or n['text'] in seen:  # identical texts (other editions) are translated once, `apply` copies them
            continue
        seen.add(n['text'])
        if chosen and size + len(n['text']) > limit:
            break
        chosen.append({'id': i, 'text': n['text']}); size += len(n['text'])
    os.makedirs(os.path.dirname(out), exist_ok=True)
    json.dump(chosen, open(out, 'w'), ensure_ascii=False, indent=0)
    print(f'{len(chosen)} notes, {size} chars -> {out}')


def check(src, tr):
    """Why a translation is not acceptable ('' = fine)."""
    if not tr.strip(): return 'empty'
    if tr.strip() == src.strip(): return 'same as original'
    for u in re.findall(r'https?://\S+', src):
        if u not in tr: return 'url lost'
    if len(tr) < len(src) * 0.4 or len(tr) > len(src) * 2.2: return 'odd length'
    return ''


def chunks(n, limit):
    items = all_notes(); done = translated_ids(); ita = italian_ids(items)
    cdir = os.path.join(WORK, 'chunks'); os.makedirs(cdir, exist_ok=True)
    taken = set(); last = 0
    for f in glob.glob(os.path.join(cdir, '**', 'c-*.json'), recursive=True):
        last = max(last, int(os.path.basename(f)[2:-5]))
        taken |= {x['text'] for x in json.load(open(f))}
    cur, size, made = [], 0, 0
    def flush():
        nonlocal cur, size, made, last
        if cur:
            last += 1; made += 1
            json.dump(cur, open(os.path.join(cdir, f'c-{last}.json'), 'w'), ensure_ascii=False, indent=0)
            cur, size = [], 0
    for i, note in items:
        if made >= n: break
        t = note['text']
        if i in done or i in ita or t in taken: continue
        taken.add(t)
        if cur and size + len(t) > limit: flush()
        if made >= n: break
        cur.append({'id': i, 'text': t}); size += len(t)
    if made < n: flush()
    print(f'{made} chunks written in {cdir}')


def collect():
    odir = os.path.join(WORK, 'out'); os.makedirs(os.path.join(odir, 'done'), exist_ok=True)
    cdir = os.path.join(WORK, 'chunks'); os.makedirs(os.path.join(cdir, 'done'), exist_ok=True)
    srcs = {}
    for f in glob.glob(os.path.join(cdir, 'c-*.json')):
        for x in json.load(open(f)): srcs[x['id']] = x['text']
    good, bad = {}, {}
    files = sorted(glob.glob(os.path.join(odir, '*.json')))
    for f in files:
        try: data = json.load(open(f))
        except Exception as e: print('unreadable', f, e); continue
        for k, v in data.items():
            if k not in srcs: bad[k] = 'unknown id'; continue
            why = check(srcs[k], v)
            if why: bad[k] = why
            else: good[k] = v
    if good:
        tmp = os.path.join(WORK, 'collected.json'); json.dump(good, open(tmp, 'w'), ensure_ascii=False)
        apply(tmp)
    for f in files: os.replace(f, os.path.join(odir, 'done', os.path.basename(f)))
    for f in glob.glob(os.path.join(cdir, 'c-*.json')):
        ids = [x['id'] for x in json.load(open(f))]
        left = [i for i in ids if i not in translated_ids_cache()]
        if not left: os.replace(f, os.path.join(cdir, 'done', os.path.basename(f)))
        else: print(f'{os.path.basename(f)}: {len(left)} of {len(ids)} still missing')
    if bad: print('rejected:', len(bad), dict(list(bad.items())[:10]))


_ti = None
def translated_ids_cache():
    global _ti
    _ti = translated_ids()
    return _ti


def apply(path):
    new = json.load(open(path))
    # The same original text elsewhere (another edition of the album, a reissue) gets the same translation.
    originals = {}
    for i, n in all_notes():
        originals.setdefault(n['text'], []).append(i)
    done = translated_ids()
    for key in list(new):
        rid, pos, idx = key.split('|')
        text = json.load(open(os.path.join(NOTES, rid + '.json')))[pos][int(idx)]['text']
        for other in originals[text]:
            if other not in new and other not in done:
                new[other] = new[key]
    by = {}
    for key, text in new.items():
        rid, pos, idx = key.split('|'); by.setdefault(rid, {}).setdefault(pos, {})[int(idx)] = text
    for rid, positions in by.items():
        src = json.load(open(os.path.join(NOTES, rid + '.json')))
        cur = load(os.path.join(IT, rid + '.json'))
        for pos, d in positions.items():
            lst = cur.get(pos, [])
            lst += [''] * (len(src[pos]) - len(lst))
            for i, t in d.items():
                assert i < len(src[pos]), (rid, pos, i)
                lst[i] = t.strip()
            cur[pos] = lst
        os.makedirs(IT, exist_ok=True)
        with open(os.path.join(IT, rid + '.json'), 'w') as f:
            json.dump(cur, f, ensure_ascii=False, separators=(',', ':'))
    print(f'{len(new)} translations merged into {len(by)} files')


INSTRUCTIONS = (
    "Traduci in italiano il campo \"testo\" di ogni nota e scrivi il risultato nel campo \"italiano\" della stessa voce. Sono note di Genius ai testi di canzoni "
    "(tipo \"descrizione\" = introduzione alla canzone, \"nota\" = commento a un verso). \"frammento\" è il verso commentato: serve solo come contesto, NON tradurlo e NON "
    "scriverlo nel risultato. Regole: italiano naturale e scorrevole; non aggiungere né togliere informazioni; lascia invariati nomi propri, titoli di canzoni e di dischi, "
    "citazioni di versi tra virgolette, URL e marcatori; mantieni gli a capo; nessun commento tuo. Non cambiare, non riordinare e non cancellare le voci né i campi \"id\", "
    "\"tipo\", \"frammento\", \"testo\": restituisci lo stesso file JSON con i soli campi \"italiano\" compilati (anche a pezzi: le voci rimaste vuote vengono saltate)."
)


def export(parts):
    items = all_notes(); done = translated_ids(); ita = italian_ids(items)
    seen, out = set(), []
    for i, n in sorted(items, key=lambda x: not x[1].get('description')):  # descriptions first, then the file order (stable sort)
        t = n['text']
        if i in done or i in ita or t in seen: continue
        seen.add(t)
        out.append({'id': i, 'tipo': 'descrizione' if n.get('description') else 'nota', 'frammento': n.get('fragment') or '', 'testo': t, 'italiano': ''})
    os.makedirs(WORK, exist_ok=True)
    per = -(-len(out) // parts)
    for k in range(parts):
        chunk = out[k * per:(k + 1) * per]
        name = 'da-tradurre.json' if parts == 1 else f'da-tradurre-{k + 1:02d}.json'
        path = os.path.join(WORK, name)
        json.dump({'istruzioni': INSTRUCTIONS, 'note': chunk}, open(path, 'w'), ensure_ascii=False, indent=1)
        print(f'{len(chunk)} notes, {sum(len(x["testo"]) for x in chunk)} chars -> {path}')


def import_files(paths):
    good, bad, empty = {}, {}, 0
    for path in paths:
        for e in json.load(open(path))['note']:
            if not e.get('italiano', '').strip(): empty += 1; continue
            why = check(e['testo'], e['italiano'])
            if why: bad[e['id']] = why
            else: good[e['id']] = e['italiano']
    if good:
        tmp = os.path.join(WORK, 'imported.json'); json.dump(good, open(tmp, 'w'), ensure_ascii=False)
        apply(tmp)
    print(f'{len(good)} accepted, {empty} still empty, {len(bad)} rejected', dict(list(bad.items())[:10]) if bad else '')


if __name__ == '__main__':
    a = sys.argv[1:]
    if a[:1] == ['stats']: stats()
    elif a[:1] == ['batch']: batch(int(a[1]) if len(a) > 1 else 24000, a[2] if len(a) > 2 else os.path.join(WORK, 'batch.json'))
    elif a[:1] == ['chunks']: chunks(int(a[1]), int(a[2]) if len(a) > 2 else 40000)
    elif a[:1] == ['collect']: collect()
    elif a[:1] == ['export']: export(int(a[1]) if len(a) > 1 else 1)
    elif a[:1] == ['import']: import_files(a[1:])
    elif a[:1] == ['apply']: apply(a[1])
    else: print(__doc__)
