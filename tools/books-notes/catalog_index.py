"""Shared by the book parsers: the records of a catalog folder indexed for matching a book's album / song to a track.
  idx = CatalogIndex(catalog_dir)            # default: core/data/src/main/assets/catalog
  idx.find(album, artist_re, title)          # [(record, track)] on the records whose title is that ALBUM (editions of it included) and whose artist matches
  idx.find_song(artist_re, title)            # [(record, track)] on any record of those artists (used when the book does not say the album)
  idx.first_track(album, artist_re)          # [(record, track)] first track of each such record (album-level commentary)
Normalisation = lower case, accents and punctuation out, text in () out, so "Freak Out!" = "FREAK OUT!" and "Animals (2018 Remix)" = "Animals". Standard library only."""
import json, re, unicodedata
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DEFAULT = ROOT / 'core/data/src/main/assets/catalog'


def norm(x):
    x = unicodedata.normalize('NFKD', (x or '').lower()).encode('ascii', 'ignore').decode()
    x = re.sub(r'\(.*?\)|\[.*?\]', ' ', x.replace("'", '').replace('’', ''))
    x = re.sub(r'[^a-z0-9 ]', ' ', x)
    return ' '.join(x.split())


def same_album(a, b):
    """Same album: equal, or one is the other plus more words ("Joe's Garage" / "Joe's Garage Acts II & III")."""
    return a == b or a.startswith(b + ' ') or b.startswith(a + ' ')


def artist_of(r):
    return r.get('artist') or ', '.join(a.get('name', '') for a in r.get('artists', []))


class CatalogIndex:
    def __init__(self, catalog_dir=DEFAULT):
        cat = json.load(open(Path(catalog_dir) / 'catalog.json', encoding='utf-8'))
        self.records = cat.get('records', cat)

    def _records(self, artist_re, album=None):
        a = re.compile(artist_re, re.I)
        n = norm(album) if album else None
        for r in self.records:
            if not a.search(artist_of(r)):
                continue
            if n is not None and not same_album(norm(r['title']), n):
                continue
            yield r

    def album_exists(self, album, artist_re='.'):
        return any(True for _ in self._records(artist_re, album))

    def find(self, album, artist_re, title):
        t = norm(re.split(r'\s+including\s+', title, flags=re.I)[0])
        return [(r, tr) for r in self._records(artist_re, album) for tr in r.get('tracklist', []) if norm(tr['title']) == t]

    def find_song(self, artist_re, title):
        t = norm(re.split(r'\s+including\s+', title, flags=re.I)[0])
        return [(r, tr) for r in self._records(artist_re) for tr in r.get('tracklist', []) if norm(tr['title']) == t]

    def first_track(self, album, artist_re):
        return [(r, r['tracklist'][0]) for r in self._records(artist_re, album) if r.get('tracklist')]


def row(record, track, source, text, kind='song'):
    return {'releaseId': record['releaseId'], 'position': track['position'], 'source': source, 'text': text, 'kind': kind}
