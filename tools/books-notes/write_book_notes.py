#!/usr/bin/env python3
"""Merges tools/books-notes/out/*.json (rows made by the parse_*.py scripts) into core/data/src/main/assets/catalog/book-notes/<releaseId>.json
= {"<track position>": [{"source": "Commento di …", "text": "…"}]}. The folder is rewritten from scratch (idempotent); only releases that are in the
catalog of the CURRENT branch get a file, so the same rows serve every collection branch (run the parse_*.py scripts on each branch first)."""
import json, shutil, sys
from collections import defaultdict
from pathlib import Path

HERE = Path(__file__).resolve().parent
CAT = HERE.parents[1] / 'core/data/src/main/assets/catalog'
ORDER = ['pizzi', 'u2', 'genesis', 'islands', 'prog']          # a song's notes: specific books first, the general history last


def main():
    releases = {str(r['releaseId']) for r in json.load(open(CAT / 'catalog.json', encoding='utf-8')).get('records', [])}
    out = defaultdict(lambda: defaultdict(list))
    seen = set()
    for name in ORDER + sorted(p.stem for p in (HERE / 'out').glob('*.json') if p.stem not in ORDER):
        f = HERE / 'out' / f'{name}.json'
        if not f.exists():
            continue
        for r in json.load(open(f, encoding='utf-8')):
            rid = str(r['releaseId'])
            key = (rid, r['position'], r['source'], r['text'])
            if rid not in releases or key in seen:
                continue
            seen.add(key)
            out[rid][r['position']].append({'source': r['source'], 'text': r['text']})
    dest = CAT / 'book-notes'
    if dest.exists():
        shutil.rmtree(dest)
    dest.mkdir()
    for rid, tracks in out.items():
        json.dump(tracks, open(dest / f'{rid}.json', 'w', encoding='utf-8'), ensure_ascii=False, indent=0)
    n = sum(len(v) for t in out.values() for v in t.values())
    print(f'{n} notes on {sum(len(t) for t in out.values())} tracks of {len(out)} releases -> {dest}')


if __name__ == '__main__':
    main()
