"""Reads a cached song page of testimania.com (`songs/<id>.html`, saved by site_fetch.py): only the Italian text (`#lyrics`, `<br>` between lines, an empty
line between stanzas) and the three data lines (artist, original title, translated title). The page has NO original text: the importer lays the lines
over the app's own lyrics. Standard library only.
read() -> {"artist", "title" (original), "translated_title", "song": Song} or None."""
import html
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from docx_read import Song, clean  # noqa: E402


def _plain(fragment):
    return clean(html.unescape(re.sub(r'<[^>]+>', '', fragment)))


def read(path):
    s = Path(path).read_text(encoding='utf-8', errors='replace')
    s = re.sub(r'<script.*?</script>', '', s, flags=re.S)
    s = re.sub(r'<div id="mobile-banner">.*?</div>', '', s, flags=re.S)
    m = re.search(r'<div id="lyrics">(.*?)</div>', s, re.S)
    if not m:
        return None
    info = {k: _plain(v) for k, v in re.findall(r'<li>(Artista|Titolo Originale|Titolo Tradotto):\s*<b>(.*?)</b></li>', s, re.S)}
    stanzas, cur = [], []
    for raw in re.split(r'<br\s*/?>', m.group(1)):
        text = clean(html.unescape(re.sub(r'<[^>]+>', '', raw)))
        text = re.sub(r'\*+$', '', text).strip()      # an asterisk is the translator's mark of a note that the page does not have
        if text:
            cur.append((text, [], []))
        elif cur:
            stanzas.append(cur)
            cur = []
    if cur:
        stanzas.append(cur)
    if not stanzas:
        return None
    return {'artist': info.get('Artista', ''), 'title': info.get('Titolo Originale', ''), 'translated_title': info.get('Titolo Tradotto', ''),
            'song': Song(info.get('Titolo Tradotto', ''), stanzas, 'it')}


if __name__ == '__main__':
    for p in sys.argv[1:]:
        r = read(p)
        print(p.split('/')[-1], r and (r['artist'], r['title'], r['translated_title'], len(r['song'].stanzas), len(r['song'].lines())))
