"""Donato Zoppo, King Crimson. Islands. Testi commentati (whole career, 1968-2011): album = chtit, song = chtit1. Verses sit in <div class="ext|ext1"> blocks (original in italics + Italian
translation) or, in a few songs, as loose paragraphs: an all-italic paragraph = original, and the translation that follows (it starts with class top-indent and runs until a top-noindent
paragraph) is dropped too. Only the author's prose is kept.
Writes out/islands.json = [{releaseId, position, source, text, kind}] for the owned records that are the book's ALBUM (editions included)."""
import html, json, re, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent))
from catalog_index import CatalogIndex, row, norm

SOURCE = 'Commento di Donato Zoppo, King Crimson. Islands'
HTML = Path(__file__).resolve().parents[1] / 'cache/islands/h/index.html'
ARTIST = r'king crimson'
ALIASES = {   # book spelling -> catalog spelling
    'LIZARD PRINCE RUPERT AWAKES': 'Prince Rupert Awakes', 'DAWN SONG': 'The Battle Of Glass Tears',   # Dawn Song is a part of B3
    'THE POWER TO BELIEVE': 'The Power To Believe I: A Cappella',                                  # the four parts: the note goes on the first
}
ALBUMS = {'THE CONSTRUKCTION OF LIGHT': 'The ReconstruKction Of Light'}   # the owned pressing is the 2019 remix


def t(x):
    x = html.unescape(re.sub(r'<[^>]+>', '', re.sub(r'<br[^>]*>', ' ', x))).replace('\xa0', ' ')
    return re.sub(r'“ | ”', lambda m: m.group(0).strip(), ' '.join(x.split()))


def all_italic(body):
    return bool(re.search(r'<i\b', body)) and not re.sub(r'[\s.,;:!?…”“"’\-–]', '', t(re.sub(r'<i\b[^>]*>.*?</i>', '', body, flags=re.S)))


def commentary(chunk):
    """Prose paragraphs of a song section, without ext blocks and without loose lyrics + translation."""
    chunk = re.sub(r'<div class="(?:ext1?|extract)">.*?</div>', '', chunk, flags=re.S)
    out, in_trans = [], False
    for m in re.finditer(r'<p class="([^"]*)"[^>]*>(.*?)</p>', chunk, re.S):
        cls, body = m.groups()
        if cls.startswith(('chtit', 'partno', 'parttitle', 'bmtit')):
            continue
        if all_italic(body):
            in_trans = True
            continue
        if in_trans and cls != 'top-noindent':
            continue
        in_trans = False
        text = t(body)
        if len(text) > 3:
            out.append(text)
    return out


def sections():
    s = HTML.read_text(encoding='utf-8')
    marks = [(m.start(), m.group(1), t(m.group(2))) for m in re.finditer(r'<p class="(chtit1?|partno|parttitle|bmtit1?)"[^>]*>(.*?)</p>', s, re.S)]
    marks.append((len(s), 'end', ''))
    album = None
    for (pos, cls, title), (end, _, _) in zip(marks, marks[1:]):
        if cls == 'chtit':
            album = re.sub(r'\[\d{4}\]', '', title).strip(' .')
            album = ALBUMS.get(album, album)
            paras = commentary(s[pos:end])
            if paras:
                yield 'album', album, paras
        elif cls == 'chtit1' and album:
            yield 'song', title.strip(' .'), commentary(s[pos:end]), album
        elif cls in ('partno', 'parttitle', 'bmtit', 'bmtit1'):
            if cls.startswith('bmtit'):
                album = None


def main(catalog_dir=None):
    idx = CatalogIndex(catalog_dir) if catalog_dir else CatalogIndex()
    rows, skipped, unowned = [], [], []
    for sec in sections():
        text = '\n\n'.join(sec[2])
        if sec[0] == 'album':
            if len(text) >= 80:
                for r, tr in idx.first_track(sec[1], ARTIST):
                    rows.append(row(r, tr, SOURCE, text, 'album'))
            continue
        _, title, _, album = sec
        if not idx.album_exists(album, ARTIST):
            if album not in unowned:
                unowned.append(album)
            continue
        if len(text) < 80:
            continue
        hits = idx.find(album, ARTIST, ALIASES.get(title, title))
        if not hits:
            skipped.append((album, title))
        for r, tr in hits:
            rows.append(row(r, tr, SOURCE, text))
    out = Path(__file__).resolve().parent / 'out' / 'islands.json'
    json.dump(rows, open(out, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    print(f'{len(rows)} notes ({sum(1 for r in rows if r["kind"] == "album")} of album) -> {out}')
    print('records:', len({r['releaseId'] for r in rows}), '| albums not owned:', unowned)
    print('song sections of owned albums not found:', skipped)
    return rows, skipped


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else None)
