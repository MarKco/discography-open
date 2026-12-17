"""Reads a cached page of antiwarsongs.org (`canzone.php?id=N`, saved by antiwarsongs_fetch.py): the original text and the versions/translations below it.
Standard library only. A page = one `boxsong` (comment + original) and several `boxvers` (language, a comment that says who made it, the text).
Text: `<br>` separates lines, a blank line separates stanzas, a first stanza of one line is the title."""
import html
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from docx_read import Song, clean  # noqa: E402

BOX = re.compile(r'<div class="(boxsong|boxvers)[^"]*">')
TESTO = re.compile(r'<div class="testo[^"]*">(.*?)</div>', re.S)
COMMENTO = re.compile(r'<div class="commento[^"]*">(.*?)</div>', re.S)
LINGUA = re.compile(r'<div class="boxlingua">Lingua:\s*(.*?)</div>', re.S)


def _plain(fragment):
    return clean(html.unescape(re.sub(r'<[^>]+>', '', fragment)))


def song_of(raw, default_title):
    """Raw HTML of a `testo` div -> Song (title, stanzas of (text, [], []))."""
    raw = re.sub(r'<a id="[^"]*"></a>', '', raw)
    raw = re.sub(r'<(?:i|b|em|strong|span|a)\b[^>]*>|</(?:i|b|em|strong|span|a)>', '', raw)
    lines = [html.unescape(re.sub(r'<[^>]+>', '', l)).replace('\xa0', ' ') for l in re.split(r'<br\s*/?>', raw)]
    stanzas, cur = [], []
    for l in lines:
        l = clean(l)
        if l:
            cur.append((l, [], []))
        elif cur:
            stanzas.append(cur)
            cur = []
    if cur:
        stanzas.append(cur)
    title = default_title
    if len(stanzas) > 1 and len(stanzas[0]) == 1 and len(stanzas[0][0][0]) <= 70:
        title = stanzas[0][0][0]
        stanzas = stanzas[1:]
    return Song(title, stanzas, '')


def read(path):
    """-> {"original": Song|None, "versions": [{"language", "credit", "song": Song}]}"""
    s = Path(path).read_text(encoding='utf-8', errors='replace')
    marks = [(m.start(), m.group(1)) for m in BOX.finditer(s)] + [(len(s), '')]
    original, versions = None, []
    for (start, kind), (end, _) in zip(marks, marks[1:]):
        block = s[start:end]
        t = TESTO.search(block)
        if not t:
            continue
        if kind == 'boxsong':
            if original is None:
                original = song_of(t.group(1), '')
                original.lang = (re.search(r'lang="([a-z]+)"', t.group(1)) or [None, ''])[1]
        else:
            lang = LINGUA.search(block)
            comment = COMMENTO.search(block)
            versions.append({'language': _plain(lang.group(1)) if lang else '', 'credit': _plain(comment.group(1)) if comment else '',
                             'song': song_of(t.group(1), '')})
    return {'original': original, 'versions': versions}


if __name__ == '__main__':
    for p in sys.argv[1:]:
        r = read(p)
        o = r['original']
        print(p.split('/')[-1], '|', o.title if o else None, len(o.lines()) if o else 0)
        for v in r['versions']:
            print('   ', v['language'][:12], '|', v['credit'][:90], '|', v['song'].title[:30], len(v['song'].lines()))
