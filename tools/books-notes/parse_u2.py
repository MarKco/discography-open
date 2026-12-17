"""Andrea Morandi, U2. The name of love. Testi commentati: one section per song (chap_title1), album = chap_title; the verses sit in <div class="extract|ext*"> blocks and are left out.
Writes out/u2.json = [{releaseId, position, source, text, kind}] for the owned records that are the book's ALBUM (editions included)."""
import html, json, re, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent))
from catalog_index import CatalogIndex, row, norm

SOURCE = 'Commento di Andrea Morandi, U2. The name of love'
HTML = Path(__file__).resolve().parents[1] / 'cache/books/u2/h/index.html'
ARTIST = r'u2'
ALIASES = {  # book spelling -> catalog spelling (only orthography)
    'NEW YEARS’DAY': "New Year's Day", '“40”': '40', 'THE ELECTRIC CO.': 'The Electric Co.',
    'THE U NFORGETTABLE F IRE': 'The Unforgettable Fire',
}
COMMENT = {'indent', 'indent1', 'noindent', 'noindent1', 'bnoindent', 'bnoindent1'}
def body(x):
    return re.sub(r'\b([B-DF-HJ-Z]) ([A-Z]{2,})\b', r'\1\2', t(x))      # small caps come out as "B OY"


def t(x):
    x = html.unescape(re.sub(r'<[^>]+>', '', re.sub(r'<br[^>]*>', ' ', x))).replace('\xa0', ' ')
    x = ' '.join(x.split())
    return re.sub(r'“ | ”', lambda m: m.group(0).strip(), x)


def sections():
    s = HTML.read_text(encoding='utf-8')
    s = re.sub(r'<div class="(?:ext1?|extract)">.*?</div>', '', s, flags=re.S)
    marks = [(m.start(), m.group(1), t(m.group(2))) for m in re.finditer(r'<p class="(chap_title1?|chap_title2|title_para|center_para)"[^>]*>(.*?)</p>', s, re.S)]
    marks.append((len(s), 'end', ''))
    album, i = None, 0
    while i < len(marks) - 1:
        pos, cls, title = marks[i]
        if cls not in ('chap_title', 'chap_title1'):
            i += 1
            continue
        j = i + 1
        while marks[j][1] in ('chap_title2', 'title_para', 'center_para'):
            if cls == 'chap_title1' and marks[j][1] == 'chap_title2':
                title += ' ' + marks[j][2]
            j += 1
        paras = [body(m.group(2)) for m in re.finditer(r'<p class="([^"]*)"[^>]*>(.*?)</p>', s[marks[j - 1][0] if j > i + 1 else pos:marks[j][0]], re.S) if m.group(1) in COMMENT]
        paras = [p for p in paras if len(p) > 3]
        if cls == 'chap_title':
            album = title.strip(' .')
            yield 'album', album, paras
        else:
            yield 'song', title.strip(' .'), paras, album
        i = j


def main(catalog_dir=None):
    idx = CatalogIndex(catalog_dir) if catalog_dir else CatalogIndex()
    rows, skipped, unowned = [], [], set()
    for sec in sections():
        if sec[0] == 'album':
            _, album, paras = sec
            text = '\n\n'.join(paras)
            if len(text) >= 80:
                for r, tr in idx.first_track(album, ARTIST):
                    rows.append(row(r, tr, SOURCE, text, 'album'))
            continue
        _, title, paras, album = sec
        text = '\n\n'.join(paras)
        if not album or len(text) < 80:
            continue
        if not idx.album_exists(album, ARTIST):
            unowned.add(album)
            continue
        hits = idx.find(album, ARTIST, ALIASES.get(title, title))
        if not hits:   # tracks the catalog writes in parentheses, "(Freedom For My People)": norm() empties them
            want = norm(ALIASES.get(title, title))
            hits = [(r, tr) for r in idx._records(ARTIST, album) for tr in r.get('tracklist', []) if norm(tr['title'].replace('(', '').replace(')', '')) == want]
        if not hits:
            skipped.append((album, title))
        for r, tr in hits:
            rows.append(row(r, tr, SOURCE, text))
    out = Path(__file__).resolve().parent / 'out' / 'u2.json'
    json.dump(rows, open(out, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    print(f'{len(rows)} notes ({sum(1 for r in rows if r["kind"] == "album")} of album) -> {out}')
    print('records:', len({r['releaseId'] for r in rows}), '| albums not owned:', sorted(unowned))
    print('song sections of owned albums not found:', skipped)
    return rows, skipped


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else None)
