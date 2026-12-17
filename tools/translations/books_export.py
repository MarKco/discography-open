"""Exports the content of the "Testi commentati" books (personal use) as ONE asset file, `catalog/books/books.json`, so the app can lay a book's
translation over a record added later (Kotlin side: BookTranslations). Keyed by artist + title (normalized like `_site_key`): the app looks the
tracks of a new record up in it and runs the same placement and gate as the importer.

    python3 -I tools/translations/books_export.py [--catalog <folder>]… [--out <file>]

The catalogs only serve to decide which blocks of a book are lyrics and not quotations (lyric_words) and, for Pizzi, which song a pair belongs to.
"""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import book_read  # noqa: E402
import build_translation as bt  # noqa: E402


def _stanzas(song):
    return [[line[0] for line in st] for st in song.stanzas]


def main(argv):
    catalogs, out = [], bt.DEFAULT_CATALOG / 'books' / 'books.json'
    i = 0
    while i < len(argv):
        if argv[i] == '--catalog':
            catalogs.append(Path(argv[i + 1])); i += 2
        elif argv[i] == '--out':
            out = Path(argv[i + 1]); i += 2
        else:
            i += 1
    catalogs = catalogs or [bt.DEFAULT_CATALOG]
    loaded = [(c, bt._tracks_by_key(bt.load_catalog(c))) for c in catalogs]
    items = []

    def lyric_words_for(artist):
        def f(title):
            import re
            words = set()
            key = bt._site_key(re.split(r'\s+including\s+', title, flags=re.I)[0])
            for c, by_key in loaded:
                for record, track in by_key.get((artist, key), []):
                    t = bt.lyrics_of(c, record['releaseId']).get(track['position']) or {}
                    words |= set(re.findall(r"[a-z']+", ((t.get('lrc') or '') + ' ' + (t.get('text') or '')).lower()))
            return words
        return f

    for site, (label, folder, style, artist, credit) in bt.BOOKS.items():
        import re
        for song in book_read.read(bt.SITE_CACHE / 'books' / folder / 'h' / 'index.html', style, lyric_words_for(artist)):
            title = re.split(r'\s+including\s+', song['title'], flags=re.I)[0]
            items.append({'artist': artist, 'title': bt._site_key(title), 'shown': title, 'label': label, 'credit': credit,
                          'original': _stanzas(song['original']), 'italian': _stanzas(song['translation']), 'commentary': song['commentary']})
    # Pizzi: the pairs have no title, a song is told by its lyrics in the catalogs (as cmd_site 'zappabook').
    import re
    label, credit = 'Pizzi', 'Traduzione da Michele Pizzi, Frank Zappa For President! Testi e storie 1964-1993'
    norm = lambda x: ' '.join(bt.words(x))  # noqa: E731
    cands = {}
    for c, by_key in loaded:
        for (ak, tk), found in by_key.items():
            if ak != 'frank zappa':
                continue
            lines = cands.setdefault(tk, (found[0][1]['title'], set()))[1]
            for record, track in found:
                for l in bt.app_lines(bt.lyrics_of(c, record['releaseId']).get(track['position'])) or []:
                    lines.add(norm(l['text'] if isinstance(l, dict) else getattr(l, 'text', str(l))))
    per = {}
    for pair in book_read.read_pairs(bt.SITE_CACHE / 'books' / 'zappa' / 'h' / 'index.html'):
        en = [norm(x) for x in pair['en']]
        best = max(cands.items(), key=lambda kv: sum(1 for x in en if x in kv[1][1]), default=None)
        if not best or sum(1 for x in en if x in best[1][1]) < max(3, 0.6 * len(en)):
            continue
        e = per.setdefault(best[0], {'en': [], 'it': [], 'essay': []})
        e['en'] += [(k == 0, x) for k, x in enumerate(pair['en'])]
        e['it'] += [(k == 0, x) for k, x in enumerate(pair['it'])]
        e['essay'] += pair['after']
    for tk, e in per.items():
        items.append({'artist': 'frank zappa', 'title': tk, 'shown': cands[tk][0], 'label': label, 'credit': credit,
                      'original': _stanzas_pairs(e['en']), 'italian': _stanzas_pairs(e['it']), 'commentary': '\n\n'.join(e['essay'])})
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(items, ensure_ascii=False, separators=(',', ':')) + '\n', encoding='utf-8')
    print(f'{len(items)} songs -> {out} ({out.stat().st_size // 1024} KB)')


def _stanzas_pairs(lines):
    out = []
    for starts, text in lines:
        if starts or not out:
            out.append([])
        out[-1].append(text)
    return out


if __name__ == '__main__':
    main(sys.argv[1:])
