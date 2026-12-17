"""Reads a cached post of infinititesti.com (`posts/<id>.json`, the REST answer with the rendered content, saved by site_fetch.py).
A post has the sections "Testo." (the original), "Traduzione." (Italian, title on the first line, stanzas = paragraphs, numbered footnotes "(1)" at the
end of a line, "(Traduzione a cura di X)" at the end) and "Note." (paragraphs that start with "(n)"). Standard library only.
read() -> {"original": Song, "translation": Song, "comments": {id: ('', text)}, "credit": str} or None when the post has no usable pair."""
import html
import json
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from docx_read import Song, clean  # noqa: E402

HEADING = re.compile(r'<h[1-6][^>]*>(.*?)</h[1-6]>', re.S)
MARK = re.compile(r'\s*\((\d{1,2})\)')
ANCHOR_WORDS = 5


def _plain(fragment):
    return clean(html.unescape(re.sub(r'<[^>]+>', '', fragment)))


def sections(content):
    content = re.sub(r'<script.*?</script>|<div id="infin.*?</div>|<!--.*?-->', '', content, flags=re.S)
    content = re.sub(r'<p[^>]*>\s*<strong>\s*(Testo|Traduzione|Note)\.?\s*</strong>\s*</p>', r'<h3>\1.</h3>', content)
    parts = re.split(r'(<h[1-6][^>]*>.*?</h[1-6]>)', content, flags=re.S)
    out, cur = {}, None
    for p in parts:
        m = HEADING.fullmatch(p)
        if m:
            cur = _plain(m.group(1)).rstrip('.').strip()
            out.setdefault(cur, '')
        elif cur is not None:
            out[cur] += p
    return out


def lines_of(section_html):
    """Paragraphs -> list of stanzas (list of line texts); a <br> ends a line, a paragraph ends a stanza."""
    stanzas = []
    for p in re.findall(r'<p[^>]*>(.*?)</p>', section_html, re.S):
        lines = [_plain(l) for l in re.split(r'<br\s*/?>', p)]
        lines = [l for l in lines if l]
        if lines:
            stanzas.append(lines)
    return stanzas


def strip_quotes(stanzas):
    if stanzas and stanzas[0]:
        stanzas[0][0] = re.sub(r'^[“"«]\s*', '', stanzas[0][0])
    if stanzas and stanzas[-1]:
        stanzas[-1][-1] = re.sub(r'\s*[”"»]\.?$', '', stanzas[-1][-1])
    return stanzas


def commentary(content):
    """The post's own essay (from "Significato e citazioni" to the publisher's closing line) as plain text: sub-headings on their own line, a blank line
    between paragraphs; the byline and the song data are left out. '' when there is none."""
    content = re.sub(r'<script.*?</script>|<div id="infin.*?</div>|<!--.*?-->', '', content, flags=re.S)
    m = re.search(r'Significato e citazioni\.?', content)
    if not m:
        return ''
    body = content[m.end():]
    end = re.search(r'InfinitiTesti Edizioni|Per segnalare errori', body)
    if end:
        body = body[:end.start()]
    out = []
    for kind, frag in re.findall(r'<(h[1-6]|p)[^>]*>(.*?)</\1>', body, re.S):
        text = _plain(frag)
        if not text or re.search(r'InfinitiTesti\.?$', text) or text.startswith(('Scheda brano', 'Rassegne')):
            continue
        out.append(text)
    return '\n\n'.join(out)


def read(path):
    post = json.loads(Path(path).read_text())
    sec = sections(post['content']['rendered'])
    if 'Testo' not in sec or 'Traduzione' not in sec:
        return None
    original = strip_quotes(lines_of(sec['Testo']))
    translated = strip_quotes(lines_of(sec['Traduzione']))
    credit = ''
    # The translator's line closes the text; what follows it (song data, links) is not part of it.
    for k, st in enumerate(translated):
        m = re.match(r'\(?\s*Traduzione (?:a cura di|di)\s+(.*?)\s*\)?\.?$', ' '.join(st))
        if m:
            credit = m.group(1)
            translated = translated[:k]
            break
    else:
        for k, st in enumerate(translated):
            if st[0].startswith(('Album:', 'Per altri testi', 'Per segnalare')):
                translated = translated[:k]
                break
    translated = strip_quotes(translated)
    comments = {}
    if 'Note' in sec:
        number = None
        for p in re.findall(r'<p[^>]*>(.*?)</p>', sec['Note'], re.S):
            m = re.match(r'\s*<strong>\s*\((\d{1,2})\)\s*</strong>(.*)$', p, re.S)
            if m:
                number = m.group(1)
                comments[number] = ('', _plain(m.group(2)))
            elif number is not None and _plain(p):
                comments[number] = ('', comments[number][1] + '\n' + _plain(p))
    title = ''
    if translated and len(translated[0]) == 1 and len(translated[0][0]) <= 70 and (len(translated) > len(original) or (original and len(original[0]) > 1)):
        title = clean(MARK.sub('', translated.pop(0)[0]))

    def song(stanzas, name):
        out = []
        for st in stanzas:
            cur = []
            for text in st:
                ids, anchors = [], []
                for m in MARK.finditer(text):
                    if m.group(1) in comments:
                        ids.append(f'{post["id"]}#{m.group(1)}')
                        anchors.append(' '.join(clean(MARK.sub('', text[:m.start()])).split()[-ANCHOR_WORDS:]))
                text = clean(MARK.sub('', text))
                if text:
                    cur.append((text, ids, anchors))
            if cur:
                out.append(cur)
        return Song(name, out, '')

    original_song, it_song = song(original, ''), song(translated, title)
    if not original_song.lines() or not it_song.lines():
        return None
    return {'commentary': commentary(post['content']['rendered']), 'original': original_song, 'translation': it_song, 'credit': credit,
            'comments': {f'{post["id"]}#{k}': v for k, v in comments.items()}, 'title': _plain(post['title']['rendered'])}


if __name__ == '__main__':
    for p in sys.argv[1:]:
        r = read(p)
        if not r:
            print(p.split('/')[-1], 'unusable')
            continue
        o, t = r['original'], r['translation']
        print(p.split('/')[-1], '|', r['title'][:45], '| stanzas', len(o.stanzas), len(t.stanzas), '| lines', len(o.lines()), len(t.lines()),
              '| notes', len(r['comments']), '| credit', r['credit'][:25], '| title', t.title)
