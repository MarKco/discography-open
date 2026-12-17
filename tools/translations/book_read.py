"""Reads the "Testi commentati" books (personal use: from copies you own) after calibre made them HTML
(`ebook-convert book.epub book.htmlz`, unzipped to tools/cache/books/<name>/h/index.html). In all of them a song's lyrics come in pieces between the
commentary: the original in italics, the Italian translation right after it in plain type.
  style "extract"  (Zoppo, Morandi U2): song = <p class="chtit1|chap_title1">TITLE</p>; pieces are <div class="ext|extract"> blocks (a block after a paragraph
                   that ends with ':' may be a quotation: it is lyrics only when most of its English words are in the lyrics the app already has);
  style "blocks"   (De Liso, Genesis): song = <p class="chaptitle">; pieces are runs of <p class="block1|block2|block3"> (block1 starts a stanza);
                   the book quotes verses ("[...]" marks a cut), so the translation often covers only part of the song.
Standard library only. read(path, style, lyric_words) -> [{"title", "original": Song, "translation": Song, "commentary": str}]."""
import html
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from docx_read import Song, clean  # noqa: E402

STYLES = {
    'extract': dict(title=r'<p class="(?:chtit1?|chap_title1)">(.*?)</p>(?:\s*<p class="chap_title2">(.*?)</p>)?', album=r'<p class="chap_title">(.*?)</p>',
                    div=r'<div class="(ext1?|extract)">(.*?)</div>'),
    'blocks': dict(title=r'<p class="chaptitle"[^>]*>(.*?)</p>()', album=None, div=None),
}


def _text(x):
    return clean(html.unescape(re.sub(r'<[^>]+>', '', x)))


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


def _cut(text):
    return clean(re.sub(r'\s*\[\.\.\.\]\s*$', '', text))


def read(path, style='extract', lyric_words=None):
    st = STYLES[style]
    s = Path(path).read_text(encoding='utf-8')
    marks = [(m.start(), _text(m.group(1)) + (' ' + _text(m.group(2)) if m.group(2) else ''), True) for m in re.finditer(st['title'], s, re.S)]
    if st['album']:
        marks += [(m.start(), '', False) for m in re.finditer(st['album'], s, re.S)]
    marks.sort()
    marks.append((len(s), '', False))
    songs = []
    for (start, title, is_song), (end, _, _) in zip(marks, marks[1:]):
        if not is_song or not title:
            continue
        section = s[start:end]
        orig, trans, essay = [], [], []
        last = ''
        if style == 'extract':
            pieces = re.finditer(st['div'] + r'|<p class="([^"]*)">(.*?)</p>', section, re.S)
            for m in pieces:
                if m.group(1):
                    kind, body = m.group(1), m.group(2)
                    paras = re.findall(r'<p class="([^"]*)">(.*?)</p>', body, re.S)
                    quote = kind == 'ext1' or last.endswith(':')
                    italic_lines = [b for c, b in paras if b.lstrip().startswith('<i')]
                    if quote and kind != 'ext1' and lyric_words and italic_lines:
                        known = lyric_words(title)
                        eng = re.findall(r"[a-z']+", ' '.join(re.sub(r'<[^>]+>', '', b) for b in italic_lines).lower())
                        if known and eng and sum(w in known for w in eng) / len(eng) >= 0.6:
                            quote = False
                    if quote or not italic_lines:
                        text = '\n'.join(_text(b) for _, b in paras if _text(b))
                        if text:
                            essay.append(text)
                        last = ''
                        continue
                    first = True
                    for cls2, b in paras:
                        text = _text(b)
                        if not text:
                            continue
                        new = first or 'top-' in cls2
                        first = False
                        (orig if b.lstrip().startswith('<i') else trans).append((new, _cut(text)))
                    last = ''
                else:
                    cls, body = m.group(3), m.group(4)
                    text = _text(body)
                    if text and not cls.startswith(('chtit', 'chap_title', 'bmtit', 'bib', 'toc')):
                        essay.append(text)
                        last = text
        else:
            run_start = True
            for m in re.finditer(r'<p class="([^"]*)">(.*?)</p>', section, re.S):
                cls, body = m.group(1), m.group(2)
                text = _text(body)
                if not text:
                    continue
                if cls.startswith('block'):
                    new = cls == 'block1' or run_start
                    run_start = False
                    (orig if body.lstrip().startswith('<i') else trans).append((new, _cut(text)))
                elif cls not in ('chaptitle', 'toc', 'glos'):
                    essay.append(text)
                    run_start = True
        # A piece of the original is followed by its translation: stanza starts must agree, so mark the first line of each run on both sides.
        if len(orig) < 3 or len(trans) < 3:
            continue
        if not 0.7 <= len(trans) / len(orig) <= 1.4:
            print(f'  skip {title}: {len(orig)} original lines, {len(trans)} translated', file=sys.stderr)
            continue
        songs.append({'title': title.strip(' .'), 'commentary': '\n\n'.join(essay), 'original': Song('', _stanzas(orig), 'en'), 'translation': Song('', _stanzas(trans), 'it')})
    return songs


if __name__ == '__main__':
    for x in read(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else 'extract'):
        print(f'{x["title"][:40]:40} {len(x["original"].lines()):3} {len(x["translation"].lines()):3} commentary {len(x["commentary"])//1000}k')


def read_pairs(path):
    """Pizzi, "Frank Zappa For President! Testi e Storie": no song headings; an English stanza block is followed by its Italian block, the commentary of the album
    runs around them. -> [{"en": [lines], "it": [lines], "after": [commentary paragraphs until the next pair]}]; which song a pair belongs to is decided by the caller."""
    from docx_read import language
    s = Path(path).read_text(encoding='utf-8')
    paras = [(m.group(1), clean(html.unescape(re.sub(r'<[^>]+>', '', m.group(2)))).replace('\xa0', ' ').strip()) for m in re.finditer(r'<p class="([^"]*)"[^>]*>(.*?)</p>', s, re.S)]
    lyric = {'s14', 's20', 's9', 's8'}
    chunks, cur = [], []
    for cls, text in paras:
        if cls in lyric:
            if text:
                cur.append(text)
            elif cur:
                chunks.append(('lyric', cur))
                cur = []
        else:
            if cur:
                chunks.append(('lyric', cur))
                cur = []
            if text:
                chunks.append(('comm', [text]))
    if cur:
        chunks.append(('lyric', cur))
    out = []
    i = 0
    while i < len(chunks):
        kind, lines = chunks[i]
        if kind == 'lyric' and i + 1 < len(chunks) and chunks[i + 1][0] == 'lyric' and language(lines) == 'en' and language(chunks[i + 1][1]) == 'it' and len(lines) >= 3:
            pair = {'en': lines, 'it': chunks[i + 1][1], 'after': []}
            out.append(pair)
            i += 2
            while i < len(chunks) and chunks[i][0] == 'comm':
                pair['after'] += chunks[i][1]
                i += 1
            continue
        if kind == 'comm' and out:
            out[-1]['after'] += lines
        i += 1
    return out
