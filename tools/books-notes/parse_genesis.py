"""Giovanni De Liso, Genesis. Once upon a time. Testi commentati (1969-1974): album = parttitle1, song = chaptitle, the album's own introduction = the chaptitle1 section
after the (empty) chaptitle with the epigraph. Verses (block*, chr, ded1, app) are left out, only the author's prose (indent*, glos*) is kept.
Writes out/genesis.json = [{releaseId, position, source, text, kind}] for the owned records that are the book's ALBUM (editions included)."""
import html, json, re, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent))
from catalog_index import CatalogIndex, row, norm

SOURCE = 'Commento di Giovanni De Liso, Genesis. Once upon a time'
HTML = Path(__file__).resolve().parents[1] / 'cache/books/genesis/h/index.html'
ARTIST = r'genesis'
ALIASES = {   # book spelling -> catalog spelling
    'CARPET CRAWLERS': 'The Carpet Crawlers', 'HERE COMES THE SUPERNATURAL ANAESTHETIST': 'The Supernatural Anaesthetist',
    'THE COLONY OF SLIPPERMEN – ARRIVAL': 'The Arrival', 'THE COLONY OF SLIPPERMEN – A VISIT TO THE DOKTOR': 'A Visit To The Doktor',
    'THE COLONY OF SLIPPERMEN – THE RAVEN': 'The Raven',
}
ALT = {'HAROLD THE BARREL': 'Harrol The Barrel'}
COMMENT = {'indent', 'indent1', 'glos', 'glos1'}


def t(x):
    x = html.unescape(re.sub(r'<[^>]+>', '', re.sub(r'<br[^>]*>', ' ', x))).replace('\xa0', ' ')
    return re.sub(r'“ | ”', lambda m: m.group(0).strip(), ' '.join(x.split()))


def sections():
    s = HTML.read_text(encoding='utf-8')
    marks = [(m.start(), m.group(1), t(m.group(2))) for m in re.finditer(r'<p class="(parttitle1?|partno|chaptitle1?)"[^>]*>(.*?)</p>', s, re.S)]
    marks.append((len(s), 'end', ''))
    album, in_book = None, False
    for (pos, cls, title), (end, _, _) in zip(marks, marks[1:]):
        if cls == 'parttitle1':
            album, in_book = title.strip(' .'), True
            continue
        if cls in ('parttitle', 'partno') or not in_book:
            album = None if cls in ('parttitle', 'partno') else album
            continue
        paras = [t(m.group(2)) for m in re.finditer(r'<p class="([^"]*)"[^>]*>(.*?)</p>', s[pos:end], re.S) if m.group(1) in COMMENT]
        paras = [p for p in paras if len(p) > 3]
        if cls == 'chaptitle1':
            yield 'album', album, paras
        elif title and album:
            yield 'song', title.strip(' .'), paras, album


def main(catalog_dir=None):
    idx = CatalogIndex(catalog_dir) if catalog_dir else CatalogIndex()
    rows, skipped, unowned = [], [], set()
    for sec in sections():
        text = '\n\n'.join(sec[2])
        if len(text) < 80:
            continue
        if sec[0] == 'album':
            album = sec[1]
            if not idx.album_exists(album, ARTIST):
                unowned.add(album)
            for r, tr in idx.first_track(album, ARTIST):
                rows.append(row(r, tr, SOURCE, text, 'album'))
            continue
        _, title, _, album = sec
        if not idx.album_exists(album, ARTIST):
            unowned.add(album)
            continue
        hits = idx.find(album, ARTIST, ALIASES.get(title, title))
        if True:   # the Spanish pressing writes "The Musical Box = La Caja De Música"; one catalog title is misspelt ("Harrol")
            want = {norm(ALIASES.get(title, title)), norm(ALT.get(title, title))}
            done = {r['releaseId'] for r, _ in hits}
            hits += [(r, tr) for r in idx._records(ARTIST, album) if r['releaseId'] not in done for tr in r.get('tracklist', []) if norm(tr['title'].split(' = ')[0]) in want]
        if not hits:
            skipped.append((album, title))
        for r, tr in hits:
            rows.append(row(r, tr, SOURCE, text))
    out = Path(__file__).resolve().parent / 'out' / 'genesis.json'
    json.dump(rows, open(out, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    print(f'{len(rows)} notes ({sum(1 for r in rows if r["kind"] == "album")} of album) -> {out}')
    print('records:', len({r['releaseId'] for r in rows}), '| albums not owned:', sorted(unowned))
    print('song sections of owned albums not found:', skipped)
    return rows, skipped


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else None)
