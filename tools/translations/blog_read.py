"""Reads the posts of a WordPress blog (the JSON of `wp-json/wp/v2/posts?_fields=slug,title,content`) in which a song is shown in two columns:
the original on the left, the Italian translation on the right, with the translator's footnotes (the plugin Easy Footnotes keeps the text of a note in
the `title` of its link). Standard library only; read-only on the file.

The column's first paragraph is the title when it is a single short line; otherwise the post's own title is the song's title (and the first paragraph
is already a stanza). Paragraphs are stanzas, `<br>` separates lines. A footnote has no range of words: the words it comments on are taken to be the
last few before the mark, in the same line.
"""
import html
import json
import re
from pathlib import Path

import sys

sys.path.insert(0, str(Path(__file__).resolve().parent))
from docx_read import Song, clean  # noqa: E402

COLUMN = re.compile(r"<div class='content-column[^']*'>(.*?)</div>", re.S)
FOOTNOTE = re.compile(r"<span id='easy-footnote-\d+-\d+' class='easy-footnote-margin-adjust'></span><span class='easy-footnote'><a [^>]*?title='(.*?)'><sup>\d+</sup></a></span>", re.S)
ANCHOR_WORDS = 5


def _text(fragment):
    return clean(html.unescape(re.sub(r'<[^>]+>', '', fragment)))


def column_song(slug, inner, comments, post_title):
    # A column often starts with bare text (no <p>) and ends before the </p> that closes it.
    inner = inner.strip()
    if not inner.startswith('<p>'):
        inner = '<p>' + inner
    if not inner.endswith('</p>'):
        inner += '</p>'
    paragraphs = re.findall(r'<p>(.*?)</p>', inner, re.S)
    title, stanzas = post_title, []
    for k, p in enumerate(paragraphs):
        lines_html = re.split(r'<br\s*/?>', p)
        if k == 0 and len(lines_html) == 1 and len(_text(p)) <= 60 and not FOOTNOTE.search(p):
            title = _text(p)
            continue
        stanza = []
        for raw in lines_html:
            ids, anchors = [], []
            text = ''
            pos = 0
            for m in FOOTNOTE.finditer(raw):
                text += _text(raw[pos:m.start()])
                pos = m.end()
                note = html.unescape(html.unescape(m.group(1)))   # the attribute holds an escaped entity (&amp;#8220;)
                cid = f'{slug}#{len(comments)}'
                comments[cid] = ('', clean(note))
                ids.append(cid)
                anchors.append(' '.join(text.split()[-ANCHOR_WORDS:]))
            text += _text(raw[pos:])
            text = clean(text)
            if text:
                stanza.append((text, ids, anchors))
        if stanza:
            stanzas.append(stanza)
    return Song(title, stanzas, '')


def read(path):
    """-> [{"slug", "title" (the original's), "en": Song, "it": Song, "comments": {id: ('', text)}}] for every post with two columns."""
    songs = []
    for post in json.loads(Path(path).read_text()):
        columns = COLUMN.findall(post['content']['rendered'])
        if len(columns) != 2:
            continue
        slug = post['slug']
        title = _text(post['title']['rendered'])
        comments = {}
        en = column_song(slug, columns[0], comments, title)
        it = column_song(slug, columns[1], comments, title)
        songs.append({'slug': slug, 'title': en.title, 'en': en, 'it': it, 'comments': comments})
    return songs


if __name__ == '__main__':
    for s in read(sys.argv[1]):
        print(s['slug'], '|', s['en'].title, '/', s['it'].title, '| stanzas', len(s['en'].stanzas), len(s['it'].stanzas),
              '| lines', len(s['en'].lines()), len(s['it'].lines()), '| notes', len(s['comments']))
