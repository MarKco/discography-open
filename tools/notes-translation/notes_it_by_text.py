"""Rebuild notes-it/ of a branch catalog from other catalogs' translations, matched by note text.

usage: notes_it_by_text.py <target catalog> <source catalog>...
Each note of target notes/<id>.json gets the Italian of a source note with the same text
(first source wins); files with nothing translated are removed.
"""
import json, os, sys

target, sources = sys.argv[1], sys.argv[2:]


def pairs(cat):
    nd, idir = os.path.join(cat, 'notes'), os.path.join(cat, 'notes-it')
    if not os.path.isdir(idir):
        return
    for f in os.listdir(idir):
        if not f.endswith('.json') or not os.path.isfile(os.path.join(nd, f)):
            continue
        notes = json.load(open(os.path.join(nd, f)))
        it = json.load(open(os.path.join(idir, f)))
        for pos, lst in it.items():
            orig = notes.get(pos, [])
            for i, t in enumerate(lst):
                if t and i < len(orig):
                    yield orig[i]['text'], t


table = {}
for src in sources:
    for text, it in pairs(src):
        table.setdefault(text, it)

nd, idir = os.path.join(target, 'notes'), os.path.join(target, 'notes-it')
os.makedirs(idir, exist_ok=True)
written = removed = total = done = 0
for f in sorted(os.listdir(nd)):
    if not f.endswith('.json'):
        continue
    notes = json.load(open(os.path.join(nd, f)))
    out = {}
    for pos, lst in notes.items():
        row = [table.get(n['text'], '') for n in lst]
        total += len(row)
        done += sum(1 for r in row if r)
        if any(row):
            out[pos] = row
    path = os.path.join(idir, f)
    if out:
        new = json.dumps(out, ensure_ascii=False, separators=(',', ':'))
        old = open(path).read() if os.path.isfile(path) else None
        if new != old:
            open(path, 'w').write(new)
            written += 1
    elif os.path.isfile(path):
        os.remove(path)
        removed += 1
for f in os.listdir(idir):
    if not os.path.isfile(os.path.join(nd, f)):
        os.remove(os.path.join(idir, f))
        removed += 1
print(f'notes {total}, translated {done} ({100 * done / max(total, 1):.1f}%), files written {written}, removed {removed}')
