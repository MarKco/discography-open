"""Reads Donato Zoppo, "King Crimson. Islands. Testi commentati" (personal use, from a copy you own): the AZW3 is
converted by calibre (`ebook-convert book.azw3 islands.htmlz`, unzipped to tools/cache/islands/h/index.html). Every song is `<p class="chtit1">TITLE</p>`
followed by `<div class="ext">` blocks (the text can be split by the commentary): italic paragraphs = the original, plain paragraphs = the Italian
translation, `class="top-noindent"` starts a stanza. Standard library only.
read(index_html) -> [{"title", "original": Song, "translation": Song}] for the songs whose two sides have about the same number of lines."""
import html
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from docx_read import Song, clean  # noqa: E402


def _stanzas(lines):
    out, cur = [], []
    for starts, text in lines:
        if starts and cur:
            out.append(cur)
            cur = []
        cur.append((text, [], []))
    if cur:
        out.append(cur)
    return out


def _tokens(section):
    """Top-level pieces of a song's section in order: ('ext'|'ext1', '', inner html) for the quoted/lyric blocks, ('p', class, inner html) for paragraphs."""
    out = []
    for m in re.finditer(r'<div class="(ext1?)">(.*?)</div>|<p class="([^"]*)">(.*?)</p>', section, re.S):
        out.append((m.group(1), '', m.group(2)) if m.group(1) else ('p', m.group(3), m.group(4)))
    return out


def read(path, lyric_words=None):
    """lyric_words(title) -> set of words of the app's lyrics for that song (or None): an ext block after a ':' is lyrics, not a quotation, when most of its English words are there."""
    s = Path(path).read_text(encoding='utf-8')
    songs = []
    marks = [(m.start(), m.group(1)) for m in re.finditer(r'<p class="chtit1?">(.*?)</p>', s, re.S)] + [(len(s), '')]
    for (start, raw), (end, _) in zip(marks, marks[1:]):
        title = clean(html.unescape(re.sub(r'<[^>]+>', '', raw)))
        orig, trans, essay = [], [], []
        last = ''
        for kind, cls, body in _tokens(s[start:end]):
            if kind == 'p':
                text = clean(html.unescape(re.sub(r'<[^>]+>', '', body)))
                if text and not cls.startswith(('chtit', 'bmtit', 'bib')):
                    essay.append(text)
                    last = text
                continue
            paras = [(c, b) for c, b in re.findall(r'<p class="([^"]*)">(.*?)</p>', body, re.S)]
            quote = kind == 'ext1' or last.endswith(':')
            if quote and kind == 'ext' and lyric_words:
                known = lyric_words(title)
                eng = re.findall(r"[a-z']+", ' '.join(re.sub(r'<[^>]+>', '', b) for c, b in paras if b.lstrip().startswith('<i')).lower())
                if known and eng and sum(w in known for w in eng) / len(eng) >= 0.6:
                    quote = False
            if quote:
                # a quotation (an interview, a verse quoted in the commentary): part of the commentary, not of the lyrics
                essay.append('\n'.join(clean(html.unescape(re.sub(r'<[^>]+>', '', b))) for _, b in paras if clean(re.sub(r'<[^>]+>', '', b))))
                last = ''
                continue
            first = True
            for cls2, b in paras:
                text = clean(html.unescape(re.sub(r'<[^>]+>', '', b)))
                if not text:
                    continue
                italic = b.lstrip().startswith('<i')
                new = first or 'top-' in cls2
                first = False
                (orig if italic else trans).append((new, text))
            last = ''
        if len(orig) < 4 or len(trans) < 4:
            continue
        if not 0.8 <= len(trans) / len(orig) <= 1.25:
            print(f'  skip {title}: {len(orig)} original lines, {len(trans)} translated', file=sys.stderr)
            continue
        songs.append({'commentary': '\n\n'.join(essay), 'title': title, 'original': Song('', _stanzas(orig), 'en'), 'translation': Song('', _stanzas(trans), 'it')})
    return songs


if __name__ == '__main__':
    for x in read(sys.argv[1]):
        print(f'{x["title"][:40]:40} {len(x["original"].lines()):3} {len(x["translation"].lines()):3} stanzas {len(x["original"].stanzas)} {len(x["translation"].stanzas)}')
