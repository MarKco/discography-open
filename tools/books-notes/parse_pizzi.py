"""Michele Pizzi, Frank Zappa For President! Testi e Storie 1964-1993 (Wannaboo, 2015): one section per song, the commentary of an album in its first section.
Writes out/pizzi.json = [{releaseId, position, source, text, kind}] for the records of the catalog that are the book's ALBUM (editions included)."""
import html, json, re, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent))
from catalog_index import CatalogIndex, row

SOURCE = 'Commento di Michele Pizzi, Frank Zappa For President!'
HTML = Path(__file__).resolve().parents[1] / 'cache/books/zappa/h/index.html'
t = lambda x: html.unescape(re.sub(r'<[^>]+>', '', x)).replace('\xa0', ' ').strip()
DATE = re.compile(r'\[[^\]]*\d{4}\]')
CAPTION = re.compile(r'©|archivio|photo|foto', re.I)


INDEX = CatalogIndex()


def sections():
    s = HTML.read_text(encoding='utf-8')
    album = None
    for b in re.split(r'<div class="body"[^>]*>', s)[1:]:
        direct = ' '.join(t(re.sub(r'<(p|span)[^>]*>.*?</\1>', '', b, flags=re.S)).split())
        paras = [t(m.group(1)) for m in re.finditer(r'<p class="[^"]*"[^>]*>(.*?)</p>', b, re.S)]
        paras = [p for p in paras if p]
        spans = [t(m.group(1)) for m in re.finditer(r'<span class="calibre7">(.*?)</span>', b, re.S)]
        if spans and not direct:                          # an album heading written as a span (a few of them)
            album = spans[0]
            yield 'album', album, paras
        elif direct and any(DATE.fullmatch(p) for p in paras[:4]):   # an album: its title and the release date [27 giugno 1967]
            album = direct
            if len(direct.split()) > 6:                      # a quotation in front of the title ("It just might be a one-shot deal  THE GRAND WAZOO")
                words = direct.split()
                album = next((' '.join(words[i:]) for i in range(1, len(words)) if INDEX.album_exists(' '.join(words[i:]))), direct)
            yield 'album', album, paras
        elif direct and paras:
            yield 'song', direct, paras, album


def main(catalog_dir=None):
    idx = CatalogIndex(catalog_dir) if catalog_dir else CatalogIndex()
    zap = r'zappa|mothers'
    rows, skipped = [], []
    for sec in sections():
        if sec[0] == 'album':
            _, album, paras = sec
            body = [p for p in paras if not DATE.fullmatch(p) and not CAPTION.search(p) and len(p) > 80]
            if body:
                for r, tr in idx.first_track(album, zap):
                    rows.append(row(r, tr, SOURCE, '\n\n'.join(body), 'album'))
            continue
        _, title, paras, album = sec
        body = [p for p in paras if not CAPTION.search(p) or len(p) > 200]
        text = '\n\n'.join(body)
        if not album or len(text) < 80:
            continue
        hits = idx.find(album, zap, title)
        if not hits:
            skipped.append((album, title))
        for r, tr in hits:
            rows.append(row(r, tr, SOURCE, text))
    out = Path(__file__).resolve().parent / 'out' / 'pizzi.json'
    json.dump(rows, open(out, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    print(f'{len(rows)} notes ({sum(1 for r in rows if r["kind"] == "album")} of album) -> {out}')
    owned = {r['releaseId'] for r in rows}
    print('records:', len(owned), '| song sections not found on an owned edition of their album:', len(skipped))
    return rows, skipped


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else None)
