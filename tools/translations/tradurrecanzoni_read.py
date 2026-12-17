"""Reads a post of tradurrecanzoni.it (WordPress REST JSON, saved in tools/cache/tradurrecanzoni/posts/<id>.json): "a cura di X", then two columns
(original | Italian), each one paragraph with <br> between lines and an empty line between stanzas. Standard library only.
read() -> {"title" (the post's), "credit", "original": Song, "translation": Song} or None."""
import html
import json
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from docx_read import Song, clean  # noqa: E402


def _song(raw):
    stanzas, cur = [], []
    for line in re.split(r'<br\s*/?>', raw):
        text = clean(html.unescape(re.sub(r'<[^>]+>', '', line)))
        if text:
            cur.append((text, [], []))
        elif cur:
            stanzas.append(cur)
            cur = []
    if cur:
        stanzas.append(cur)
    return Song('', stanzas, '')


def read(path):
    post = json.loads(Path(path).read_text())
    content = post['content']['rendered']
    # The first row of columns holds the two headings; the second one the texts (the paragraph's class varies).
    rows = re.split(r'<div class="wp-block-columns[^>]*>', content)
    paragraphs = re.findall(r'<p[^>]*>(.*?)</p>', rows[2], re.S) if len(rows) > 2 else []
    if len(paragraphs) < 2:
        return None
    credit = re.search(r'a cura di\s+([^<]+)', content)
    original, translation = _song(paragraphs[0]), _song(paragraphs[1])
    if not original.lines() or not translation.lines():
        return None
    return {'title': clean(html.unescape(post['title']['rendered'])), 'credit': clean(credit.group(1)) if credit else '',
            'original': original, 'translation': translation, 'link': post.get('link', '')}


if __name__ == '__main__':
    for p in sys.argv[1:]:
        r = read(p)
        print(p.split('/')[-1], r and (r['title'][:50], r['credit'], len(r['original'].lines()), len(r['translation'].lines())))
