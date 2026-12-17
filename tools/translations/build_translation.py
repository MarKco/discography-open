"""Lays translations over the lyrics of the catalog and writes `catalog/translations/<releaseId>.json`.

    python3 -I tools/translations/build_translation.py docx <file.docx> <releaseId> --label "Documento" [--write]
    python3 -I tools/translations/build_translation.py blog <posts.json> --label "Blog" [--write]

`docx`: a translation document of ONE album (see docx_read.py), laid over the tracks of that release; the document's own text replaces the catalog's
lyrics of a track when these are someone else's song (LRCLIB has wrong entries).
`blog`: the posts of the author's blog (see blog_read.py), each a song with its translation; every release of the catalog that has the song is looked
at, and the translation goes on those whose lyrics it fits (a live version with other words is left alone; the lyrics are never replaced).
Without --write only the report is printed. The same label again replaces that translator's earlier version, another label adds a second version.

The file, per track position:

    {"original": "…",                      # only when the document's text replaces the lyrics of the catalog
     "versions": [{"label": "Documento", "title": "In alto",
                   "chunks": [{"from": 3, "n": 2, "it": ["riga", "riga"], "notes": [{"on": "parole", "text": "la nota"}]}],
                   "notes": [{"on": "", "text": "nota sul titolo"}]}]}

A chunk says: the lines `from` … `from+n-1` of the lyrics the app shows (the same lines as `parseLrc` / `plainLines` of core:model) are translated by
these Italian lines. Most chunks are one line against one line; where the translator split or joined lines differently, a chunk holds the few lines of
each side that belong together. Lines no chunk covers (a chorus written once, a part left out) just have no translation.
"""
import difflib
import html
import json
import re
import sys
import unicodedata
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import blog_read  # noqa: E402
import docx_read  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
DEFAULT_CATALOG = ROOT / 'core/data/src/main/assets/catalog'


# ---------------------------------------------------------------- the lines the app shows (same as core:model Lyrics.kt)

STAMP = re.compile(r'\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]')
TAG = re.compile(r'^\[[A-Za-z#]+:[^\]]*]\s*$')


def parse_lrc(lrc):
    out = []
    for raw in lrc.splitlines():
        line = raw.strip()
        if not line or TAG.match(line):
            continue
        times, pos = [], 0
        while True:
            m = STAMP.match(line, pos)
            if not m:
                break
            frac = m.group(3) or ''
            times.append(int(m.group(1)) * 60000 + int(m.group(2)) * 1000 + (int((frac + '00')[:3]) if frac else 0))
            pos = m.end()
            while pos < len(line) and line[pos] == ' ':
                pos += 1
        text = line[pos:].strip()
        out += [(t, text) for t in times]
    out.sort(key=lambda x: x[0])   # stable, like sortedBy
    return [t for _, t in out]


def plain_lines(text):
    return [l.rstrip() for l in text.replace('\r\n', '\n').strip().split('\n')]


def app_lines(track_lyrics, original=None):
    """The lines the app builds for a track: the document's own text when the file brings it, else the catalog's; None when there is no text."""
    if original:
        return plain_lines(original)
    if not track_lyrics:
        return None
    if (track_lyrics.get('lrc') or '').strip():
        return parse_lrc(track_lyrics['lrc']) or None
    if (track_lyrics.get('text') or '').strip():
        return plain_lines(track_lyrics['text'])
    return None


# ---------------------------------------------------------------- words

def words(text):
    t = unicodedata.normalize('NFKD', text.lower().replace('’', "'"))
    t = ''.join(c for c in t if not unicodedata.combining(c))
    return re.findall(r'[a-z0-9]+', t)


def norm_title(t):
    return ' '.join(words(t))


# ---------------------------------------------------------------- units: the lines of the document that belong together

def group_stanzas(en, it):
    """Aligns the stanzas of the original with those of the translation (the translator may have split or joined some):
    -> [(en stanzas, it stanzas)] by the least difference in the number of lines, moving 1:1, 1:2, 2:1 or 2:2 stanzas at a time."""
    n, m = len(en), len(it)
    ln = [len(s) for s in en]
    lm = [len(s) for s in it]
    INF = 10 ** 9
    best = [[INF] * (m + 1) for _ in range(n + 1)]
    back = [[None] * (m + 1) for _ in range(n + 1)]
    best[0][0] = 0
    for i in range(n + 1):
        for j in range(m + 1):
            if best[i][j] >= INF:
                continue
            for di, dj in ((1, 1), (1, 2), (2, 1), (2, 2), (1, 0), (0, 1)):
                a, b = i + di, j + dj
                if a > n or b > m:
                    continue
                cost = abs(sum(ln[i:a]) - sum(lm[j:b])) + (0 if (di, dj) == (1, 1) else 1.5)
                if (di, dj) in ((1, 0), (0, 1)):
                    cost += 4
                if best[i][j] + cost < best[a][b]:
                    best[a][b] = best[i][j] + cost
                    back[a][b] = (i, j)
    if best[n][m] >= INF:
        return [(en, it)]
    out, a, b = [], n, m
    while (a, b) != (0, 0):
        i, j = back[a][b]
        out.append((en[i:a], it[j:b]))
        a, b = i, j
    return out[::-1]


class Unit:
    def __init__(self, en, it, notes):
        self.en = en            # original lines (text)
        self.it = it            # Italian lines (text)
        self.notes = notes      # [{"on", "text", "id"}]
        self.lines = []         # lines of the app's lyrics it matched


def make_units(comments, original, translation):
    """The song's units, in order: a pair of stanzas becomes one unit per pair of lines when both have as many, else one unit for the stanza."""
    def note_list(entries):
        out = []
        for text, ids, anchors in entries:
            for cid, anchor in zip(ids, anchors):
                found = comments.get(cid)
                if found and found[1]:
                    out.append({'on': anchor, 'text': found[1], 'id': cid})
        return out

    units = []
    for en_group, it_group in group_stanzas(original.stanzas, translation.stanzas):
        en_lines = [l for s in en_group for l in s]
        it_lines = [l for s in it_group for l in s]
        if len(en_group) == len(it_group) and all(len(a) == len(b) for a, b in zip(en_group, it_group)):
            for a, b in zip(en_group, it_group):
                for x, y in zip(a, b):
                    units.append(Unit([x[0]], [y[0]], note_list([x, y])))
        elif len(en_lines) == len(it_lines):
            for x, y in zip(en_lines, it_lines):
                units.append(Unit([x[0]], [y[0]], note_list([x, y])))
        elif en_lines and it_lines:
            units.append(Unit([l[0] for l in en_lines], [l[0] for l in it_lines], note_list(en_lines + it_lines)))
    return units


# ---------------------------------------------------------------- laying units over the app's lines

def match_units(units, lines):
    """Fills unit.lines with the indexes of the app's lines that contain the unit's words (global word alignment, so repeated lines stay in order)."""
    a, owner = [], []
    for ui, u in enumerate(units):
        for line in u.en:
            for w in words(line):
                a.append(w)
                owner.append(ui)
    b, line_of = [], []
    for li, line in enumerate(lines):
        for w in words(line):
            b.append(w)
            line_of.append(li)
    sm = difflib.SequenceMatcher(None, a, b, autojunk=False)
    hits = [set() for _ in units]
    count = [0] * len(units)
    for blk in sm.get_matching_blocks():
        for k in range(blk.size):
            # A lone short word is too weak to place a line.
            if blk.size == 1 and len(a[blk.a]) < 4:
                continue
            hits[owner[blk.a + k]].add(line_of[blk.b + k])
            count[owner[blk.a + k]] += 1
    for ui, u in enumerate(units):
        total = sum(len(words(l)) for l in u.en)
        u.lines = sorted(hits[ui]) if total and count[ui] / total >= 0.4 else []


def lay_out(units, lines):
    """-> (chunks, unplaced units). Units that share lines are joined; units that match nothing take the lines left between their neighbours."""
    chunks, chunk_of = [], {}
    for ui, u in enumerate(units):
        if not u.lines:
            continue
        lo, hi = u.lines[0], u.lines[-1]
        if chunks and lo <= chunks[-1]['hi']:
            c = chunks[-1]
            c['hi'] = max(c['hi'], hi)
            c['it'] += u.it
            c['notes'] += u.notes
        else:
            chunks.append({'lo': lo, 'hi': hi, 'it': list(u.it), 'notes': list(u.notes)})
        chunk_of[ui] = len(chunks) - 1
    # Runs of units with no match go to the free lines between the chunks around them, if there are any.
    unplaced, extra = [], []
    run, prev = [], -1
    for ui, u in enumerate(units):
        if ui in chunk_of:
            if run:
                extra += _fill_gap(run, prev, chunk_of[ui], chunks, lines, unplaced)
                run = []
            prev = chunk_of[ui]
        else:
            run.append(u)
    if run:
        extra += _fill_gap(run, prev, len(chunks), chunks, lines, unplaced)
    return sorted(chunks + extra, key=lambda c: c['lo']), unplaced


def _fill_gap(group, before, after, chunks, lines, unplaced):
    lo = chunks[before]['hi'] + 1 if before >= 0 else 0
    hi = chunks[after]['lo'] - 1 if after < len(chunks) else len(lines) - 1
    free = [i for i in range(lo, hi + 1) if lines[i].strip()]
    if not free:
        unplaced += group
        return []
    # Shared among the units that have no place, in order, in equal parts.
    per = max(1, len(free) // len(group))
    out, pos = [], 0
    for gi, u in enumerate(group):
        part = free[pos:pos + per] if gi < len(group) - 1 else free[pos:]
        pos += per
        if part:
            out.append({'lo': part[0], 'hi': part[-1], 'it': list(u.it), 'notes': list(u.notes), 'guess': True})
        else:
            unplaced.append(u)
    return out


def fill_repeats(chunks, lines):
    """A chorus the document writes once but the lyrics sing again: the same lines get the same translation."""
    covered = set()
    for c in chunks:
        covered.update(range(c['lo'], c['hi'] + 1))
    norm = [' '.join(words(l)) for l in lines]
    added = []
    i = 0
    while i < len(lines):
        if i in covered or not lines[i].strip():
            i += 1
            continue
        j = i
        while j < len(lines) and j not in covered:
            j += 1
        run = norm[i:j]
        # Chunks that, laid one after the other, say the same as the run.
        for k in range(len(chunks)):
            acc, seq = 0, []
            for c in chunks[k:]:
                seq.append(c)
                acc += c['hi'] - c['lo'] + 1
                if acc >= len(run):
                    break
            if acc != len(run):
                continue
            if [norm[x] for c in seq for x in range(c['lo'], c['hi'] + 1)] == run and any(run):
                off = i
                for c in seq:
                    n = c['hi'] - c['lo'] + 1
                    added.append({'lo': off, 'hi': off + n - 1, 'it': list(c['it']), 'notes': [], 'repeat': True})
                    off += n
                break
        i = j
    return sorted(chunks + added, key=lambda c: c['lo'])


# ---------------------------------------------------------------- one song over one track

class Placement:
    def __init__(self, entry, original, report):
        self.entry, self.original, self.report = entry, original, report


def place(label, comments, song_en, song_it, lines_of_track, allow_replace, tag):
    """Lays one translated song over a track. [lines_of_track] = the lines the app shows for it (None = no text).
    -> (Placement, ids of the notes placed), or None when the lyrics do not fit and may not be replaced."""
    units = make_units(comments, song_en, song_it)
    if not units:
        return None
    original_text = None
    lines = lines_of_track
    if lines is None:
        if not allow_replace:
            return None
        original_text = '\n\n'.join('\n'.join(l[0] for l in s) for s in song_en.stanzas)
        lines = plain_lines(original_text)
    match_units(units, lines)
    found = sum(1 for u in units if u.lines)
    # A text that is one long line (some sites give the whole song like that) can't be laid over: the document's text replaces it.
    broken = original_text is None and len([l for l in lines if l.strip()]) <= 3 and len(units) > 6
    if original_text is None and (found < 0.6 * len(units) or broken):
        if not allow_replace and not broken:
            return None
        # The catalog's text is another song's (it happens: LRCLIB has wrong entries): the document's text is used instead.
        original_text = '\n\n'.join('\n'.join(l[0] for l in s) for s in song_en.stanzas)
        lines = plain_lines(original_text)
        match_units(units, lines)
    chunks, unplaced = lay_out(units, lines)
    chunks = fill_repeats(chunks, lines)
    nonblank = [i for i, l in enumerate(lines) if l.strip()]
    covered = {i for c in chunks for i in range(c['lo'], c['hi'] + 1)}
    missing = [i for i in nonblank if i not in covered]
    placed_ids = {n['id'] for c in chunks for n in c['notes']}
    general = []
    for s in (song_en, song_it):
        for cid, anchor in s.title_comments:
            if comments.get(cid, ('', ''))[1]:
                general.append({'on': '', 'text': comments[cid][1], 'id': cid})
    placed_ids |= {g['id'] for g in general}
    notes_total = {n['id'] for u in units for n in u.notes} | {g['id'] for g in general}
    report = [f'  {tag} | {len(lines)} lines, {len(chunks)} passages, uncovered {len(missing)}, guessed {sum(1 for c in chunks if c.get("guess"))}, '
              f'repeated {sum(1 for c in chunks if c.get("repeat"))}, unplaced {len(unplaced)}, notes {len(placed_ids)}/{len(notes_total)}'
              + (' [document text]' if original_text else '')]
    for i in missing[:5]:
        report.append(f'        no translation for line {i}: {lines[i][:70]!r}')
    for u in unplaced[:5]:
        report.append(f'        unplaced: {u.en[0][:50]!r} -> {u.it[0][:50]!r}')
    entry = {
        'label': label,
        'title': song_it.title,
        'chunks': [{'from': c['lo'], 'n': c['hi'] - c['lo'] + 1, 'it': c['it'],
                    **({'notes': [{'on': n['on'], 'text': n['text']} for n in c['notes']]} if c['notes'] else {})} for c in chunks],
    }
    if general:
        entry['notes'] = [{'on': g['on'], 'text': g['text']} for g in general]
    return Placement(entry, original_text, report), placed_ids


# ---------------------------------------------------------------- the files

def read_file(catalog_dir, release_id):
    path = catalog_dir / 'translations' / f'{release_id}.json'
    return json.loads(path.read_text()) if path.exists() else {}


def merge_into(existing, position, placement, label):
    track = existing.setdefault(position, {'versions': []})
    if placement.original:
        track['original'] = placement.original
    old = [v.get('label') for v in track.get('versions', [])]
    versions = [v for v in track.get('versions', []) if v.get('label') != label]
    versions.append(placement.entry)
    # The order in which the translators first came: a version that was already there keeps its place.
    versions.sort(key=lambda v: old.index(v['label']) if v['label'] in old else len(old))
    track['versions'] = versions


def write_file(catalog_dir, release_id, data):
    out = catalog_dir / 'translations'
    out.mkdir(exist_ok=True)
    (out / f'{release_id}.json').write_text(json.dumps(data, ensure_ascii=False, indent=1) + '\n')


def load_catalog(catalog_dir):
    return json.loads((catalog_dir / 'catalog.json').read_text())


def lyrics_of(catalog_dir, release_id):
    f = catalog_dir / 'lyrics' / f'{release_id}.json'
    return json.loads(f.read_text()) if f.exists() else {}


def cmd_docx(docx_path, release_id, label, catalog_dir, write):
    layout, pairs, doc, loose = docx_read.read(docx_path)
    record = next(r for r in load_catalog(catalog_dir)['records'] if r['releaseId'] == release_id)
    lyrics = lyrics_of(catalog_dir, release_id)
    existing = read_file(catalog_dir, release_id)
    tracks = [t for t in record['tracklist'] if t.get('type') in (None, 'Track', 'track')]
    print(f'{record["title"]} ({release_id}): {len(tracks)} tracks, document has {len(pairs)} songs ({layout}), label {label!r}')
    taken, placed_all = set(), set()
    for tr in tracks:
        want = norm_title(tr['title'])
        scored = [(difflib.SequenceMatcher(None, want, norm_title(o.title)).ratio(), pi) for pi, (o, t) in enumerate(pairs) if pi not in taken]
        score, pi = max(scored) if scored else (0, -1)
        if score < 0.8:
            print(f'  {tr["position"]:3} {tr["title"][:40]:40} -- no song of the document')
            continue
        taken.add(pi)
        o, t = pairs[pi]
        lines = app_lines(lyrics.get(tr['position']), existing.get(tr['position'], {}).get('original'))
        result = place(label, doc.comments, o, t, lines, True, f'{tr["position"]:3} {tr["title"][:28]:28} <- {o.title[:24]:24}')
        if result is None:
            print(f'  {tr["position"]:3} {tr["title"]}: nothing to place')
            continue
        placement, ids = result
        placed_all |= ids
        print('\n'.join(placement.report))
        merge_into(existing, tr['position'], placement, label)
    for pi, (o, t) in enumerate(pairs):
        if pi not in taken:
            print(f'  document song without a track: {o.title!r} / {t.title!r}')
    print(f'  notes in the document {len(doc.comments)}, placed {len(placed_all)}')
    for cid, (a, text) in doc.comments.items():
        if cid not in placed_all:
            print(f'    NOT PLACED: {text[:90]!r}')
    if write:
        write_file(catalog_dir, release_id, existing)
        print('written', release_id)


def cmd_blog(posts_json, label, catalog_dir, write):
    songs = blog_read.read(posts_json)
    catalog = load_catalog(catalog_dir)
    by_title = {}
    for r in catalog['records']:
        for t in r['tracklist']:
            by_title.setdefault(norm_title(t['title']), []).append((r, t))
    files = {}
    touched = set()
    for song in songs:
        key = norm_title(song['title'])
        print(f'== {song["title"]} / {song["it"].title} ({song["slug"]}): {len(song["en"].stanzas)} stanzas, {len(song["it"].stanzas)} translated')
        candidates = by_title.get(key, [])
        if not candidates:
            print('   no track of that name in the collection')
        for record, track in candidates:
            rid = record['releaseId']
            if rid not in files:
                files[rid] = read_file(catalog_dir, rid)
            lines = app_lines(lyrics_of(catalog_dir, rid).get(track['position']), files[rid].get(track['position'], {}).get('original'))
            result = place(label, song['comments'], song['en'], song['it'], lines, False, f'{record["title"][:30]} ({rid}) {track["position"]}')
            if result is None:
                print(f'  {record["title"][:30]} ({rid}) {track["position"]}: the lyrics there do not fit (or there are none): left alone')
                continue
            placement, ids = result
            print('\n'.join(placement.report))
            merge_into(files[rid], track['position'], placement, label)
            touched.add(rid)
    if write:
        for rid in sorted(touched):
            write_file(catalog_dir, rid, files[rid])
            print('written', rid)


AWS_CACHE = Path(__file__).resolve().parent.parent / 'cache' / 'antiwarsongs'
APPROX_UNCOVERED = 0.5   # a looser placement is kept (with a warning) when at least half of the lines are covered
AWS_SKIP = re.compile(r'cantat|adattament|adattat|interpret|registrat', re.I)   # a singable adaptation or a recording, not a literal translation


def _aws_key(title):
    return ' '.join(words(re.sub(r'\(.*?\)|\[.*?\]', '', title)))


def cmd_aws(catalog_dir, write):
    """antiwarsongs.org: the Italian translations of songs by artists of the collection (pages cached by antiwarsongs_fetch.py).
    A song is the same only if the artist page lists its title AND the collection's track of that artist has that title."""
    import antiwarsongs_read
    matched = json.loads((AWS_CACHE / 'aw_matched.json').read_text())
    catalog = load_catalog(catalog_dir)
    songs_of = {}          # collection artist id -> {title key: aws song id}
    for aid, (name, authors) in matched.items():
        titles = songs_of.setdefault(int(aid), {})
        for awid, _ in authors:
            f = AWS_CACHE / 'artists' / f'{awid}.html'
            if f.exists():
                for sid, t in re.findall(r'<a href="canzone\.php\?id=(\d+)&amp;lang=it" class="link">([^<]+)</a>', f.read_text(encoding='utf-8', errors='replace')):
                    titles[_aws_key(html.unescape(t))] = sid
    jobs = {}              # aws song id -> [(record, track)]
    for r in catalog['records']:
        for a in r.get('artists', []):
            titles = songs_of.get(a['artistId'], {})
            for t in r['tracklist']:
                sid = titles.get(_aws_key(t['title']))
                if sid and (r, t) not in jobs.setdefault(sid, []):
                    jobs[sid].append((r, t))
    files, touched, placed, skipped = {}, set(), 0, 0
    for sid in sorted(jobs, key=int):
        page = AWS_CACHE / 'songs' / f'{sid}.html'
        if not page.exists():
            continue
        data = antiwarsongs_read.read(page)
        original = data['original']
        if original is None or original.lang == 'it':
            continue
        versions = [v for v in data['versions'] if v['language'] == 'Italiano' and not AWS_SKIP.search(v['credit']) and v['song'].lines()]
        for n, v in enumerate(versions, 1):
            label = 'Antiwarsongs' if n == 1 else f'Antiwarsongs {n}'
            credit = v['credit'] or 'Traduzione italiana'
            for record, track in jobs[sid]:
                rid = record['releaseId']
                if rid not in files:
                    files[rid] = read_file(catalog_dir, rid)
                lines = app_lines(lyrics_of(catalog_dir, rid).get(track['position']), files[rid].get(track['position'], {}).get('original'))
                result = place(label, {}, original, v['song'], lines, False, f'{record["title"][:30]} ({rid}) {track["position"]} <- aws {sid}')
                if result is None:
                    skipped += 1
                    print(f'  {track["title"][:30]} ({rid}) {track["position"]} <- aws {sid} {label}: the lyrics there do not fit: left alone')
                    continue
                placement, _ = result
                # A site's text is often shorter than the recording's (live versions repeat, choruses are written once): only a placement that
                # covers (nearly) every line, with nothing left over, goes in. The rest would be a translation laid over the wrong lines.
                n_lines, n_pass, n_unc, n_unp = map(int, re.search(r'(\d+) lines, (\d+) passages, uncovered (\d+), .*unplaced (\d+)', placement.report[0]).groups())
                strict = n_unc <= max(2, 0.05 * n_lines) and not n_unp and not (n_pass < 2 and n_lines > 8)
                if not strict and n_unc > APPROX_UNCOVERED * n_lines:
                    skipped += 1
                    print(f'  {track["title"][:30]} ({rid}) {track["position"]} <- aws {sid} {label}: covers {n_lines - n_unc} of {n_lines} lines: left alone')
                    continue
                if not strict:
                    placement.entry['approximate'] = True      # the app puts a warning above it
                placement.entry.setdefault('notes', []).append({'on': '', 'text': f'{credit} (antiwarsongs.org, canzone {sid})'})
                print('\n'.join(placement.report))
                merge_into(files[rid], track['position'], placement, label)
                touched.add(rid)
                placed += 1
    print(f'placed {placed}, left alone {skipped}, releases {len(touched)}')
    if write:
        for rid in sorted(touched):
            write_file(catalog_dir, rid, files[rid])
            print('written', rid)


SITE_CACHE = Path(__file__).resolve().parent.parent / 'cache'


def _site_key(text):
    return ' '.join(words(re.sub(r'\(.*?\)|\[.*?\]', '', html.unescape(text))))


def _tracks_by_key(catalog):
    """(artist key, title key) -> [(record, track)] over the main artists of every record."""
    out = {}
    for r in catalog['records']:
        for a in r.get('artists', []):
            for t in r['tracklist']:
                found = out.setdefault((_site_key(a['name']), _site_key(t['title'])), [])
                if (r, t) not in found:
                    found.append((r, t))
    return out


def _gate(placement, partial=False):
    """'strict' (a clean placement), 'approximate' (at least half of the lines covered: a warning goes above it) or None (left alone)."""
    n_lines, n_pass, n_unc, n_unp = map(int, re.search(r'(\d+) lines, (\d+) passages, uncovered (\d+), .*unplaced (\d+)', placement.report[0]).groups())
    if n_unc <= max(2, 0.05 * n_lines) and not n_unp and not (n_pass < 2 and n_lines > 8):
        return 'strict'
    if partial and n_lines - n_unc >= 3 and not n_unp:      # a book quotes only some verses: what it translates is kept, the rest stays in the original
        return 'approximate'
    return 'approximate' if n_unc <= APPROX_UNCOVERED * n_lines else None


def _import_one(files, touched, catalog_dir, record, track, label, comments, original, song, credit, tag, only_if_alone=False, essay='', partial=False):
    """Lays one translation over one track of the collection. -> True when it went in."""
    rid = record['releaseId']
    if rid not in files:
        files[rid] = read_file(catalog_dir, rid)
    existing = files[rid].get(track['position'], {})
    if only_if_alone and any(v.get('label') != label for v in existing.get('versions', [])):
        return False
    lines = app_lines(lyrics_of(catalog_dir, rid).get(track['position']), existing.get('original'))
    synthetic = original is None
    if original is None:                # the site has no original text: the app's own lyrics stand in for it
        if lines is None:
            return False
        stanzas, cur = [], []
        for l in lines:
            if l.strip():
                cur.append((l, [], []))
            elif cur:
                stanzas.append(cur)
                cur = []
        if cur:
            stanzas.append(cur)
        original = docx_read.Song(song.title, stanzas, 'en')
        if not 0.6 <= len(song.lines()) / max(1, len(original.lines())) <= 1.6:
            print(f'  {tag}: {len(song.lines())} lines against {len(original.lines())} of the app: left alone')
            return False
    result = place(label, comments, original, song, lines, False, tag)
    if result is None:
        print(f'  {tag}: the lyrics there do not fit: left alone')
        return False
    placement, _ = result
    tier = _gate(placement, partial)
    if tier is not None and synthetic:
        # Without the site's own original nothing tells the lines apart: a translation that stayed one big block (the counts of lines differ) is of no use.
        n_pass = int(re.search(r'(\d+) passages', placement.report[0]).group(1))
        if n_pass < max(3, 0.3 * len(song.lines())):
            tier = None
    if tier is None:
        print(f'  {tag}: too few lines covered: left alone')
        return False
    if tier == 'approximate':
        placement.entry['approximate'] = True
    if essay:
        placement.entry.setdefault('notes', []).append({'on': '', 'text': essay})
    placement.entry.setdefault('notes', []).append({'on': '', 'text': credit})
    print('\n'.join(placement.report))
    merge_into(files[rid], track['position'], placement, label)
    touched.add(rid)
    return True


BOOKS = {
    'zoppo': ('Zoppo', '../islands', 'extract', 'king crimson', 'Traduzione di Donato Zoppo, King Crimson. Islands. Testi commentati (Arcana, 2013)'),
    'u2book': ('Morandi', 'u2', 'extract', 'u2', 'Traduzione di Andrea Morandi, U2. The name of love. Testi commentati (Arcana, 2012)'),
    'genesisbook': ('De Liso', 'genesis', 'blocks', 'genesis', 'Traduzione di Giovanni De Liso, Genesis. Once upon a time. Testi commentati (1969-1974)'),
}
FANSITES = {'neilyoung': ('Neil Young Tradotto', None), 'idioteque': ('Idioteque', None), 'testirock': ('Testi Rock', None), 'davidbowieitalia': ('David Bowie Italia', None), 'canzonimetal': ('Canzoni Metal', None), 'pinkfloyd': ('La Corte dei Miracoli', None), 'u2place': ('U2place', None), 'u2anchetu': ('U2 Anche Tu', None), 'pearljam': ('Pearl Jam Online', None), 'musicaememoria': ('Musica & Memoria', None), 'wordsandmusic': ('Words and Music', None), 'mbmusic': ('MBMusic', None)}


def cmd_site(site, catalog_dir, write):
    """infinititesti.com (original + Italian + numbered notes) and testimania.com (Italian only, laid over the app's lyrics, only for tracks that have
    no other translation). Pages come from site_fetch.py."""
    import infinititesti_read
    import testimania_read
    catalog = load_catalog(catalog_dir)
    by_key = _tracks_by_key(catalog)
    files, touched, placed, skipped = {}, set(), 0, 0
    if site == 'infinititesti':
        label = 'Infinititesti'
        for page in sorted((SITE_CACHE / 'infinititesti' / 'posts').glob('*.json'), key=lambda p: int(p.stem)):
            data = infinititesti_read.read(page)
            m = re.match(r'(.+?)\s+[–-]\s+(.+?)\s*(?:\(testo|:\s*testo)', data['title']) if data else None
            if not m:
                continue
            for record, track in by_key.get((_site_key(m.group(1)), _site_key(m.group(2))), []):
                who = data['credit'] or 'infinititesti.com'
                credit = f'Traduzione di {who} (infinititesti.com, post {page.stem})' if data['credit'] else f'Traduzione da infinititesti.com (post {page.stem})'
                tag = f'{record["title"][:30]} ({record["releaseId"]}) {track["position"]} <- infinititesti {page.stem}'
                if _import_one(files, touched, catalog_dir, record, track, label, data['comments'], data['original'], data['translation'], credit, tag,
                                essay=f'Commento di infinititesti.com\n\n{data["commentary"]}' if data['commentary'] else ''):
                    placed += 1
                else:
                    skipped += 1
    elif site in BOOKS:
        import book_read
        label, folder, style, artist, credit = BOOKS[site]
        def lyric_words(title):
            out = set()
            for record, track in by_key.get((artist, _site_key(re.split(r'\s+including\s+', title, flags=re.I)[0])), []):
                t = lyrics_of(catalog_dir, record['releaseId']).get(track['position']) or {}
                out |= set(re.findall(r"[a-z']+", ((t.get('lrc') or '') + ' ' + (t.get('text') or '')).lower()))
            return out
        for song in book_read.read(SITE_CACHE / 'books' / folder / 'h' / 'index.html', style, lyric_words):
            title = re.split(r'\s+including\s+', song['title'], flags=re.I)[0]
            for record, track in by_key.get((artist, _site_key(title)), []):
                tag = f'{record["title"][:30]} ({record["releaseId"]}) {track["position"]} <- {site} {title[:25]}'
                if _import_one(files, touched, catalog_dir, record, track, label, {}, song['original'], song['translation'], credit, tag,
                               essay=f'Commento di {credit.split(",")[0].replace("Traduzione di ", "")}\n\n{song["commentary"]}' if song['commentary'] else '', partial=True):
                    placed += 1
                else:
                    skipped += 1
    elif site == 'zappabook':
        import book_read
        from docx_read import Song
        label, credit = 'Pizzi', 'Traduzione da Michele Pizzi, Frank Zappa For President! Testi e storie 1964-1993'
        def norm_line(x):
            return ' '.join(words(x))
        cands = {}                      # title key -> (title, [(record, track)], set of normalized lyric lines)
        for (ak, tk), found in by_key.items():
            if ak != 'frank zappa':
                continue
            lines = set()
            for record, track in found:
                for l in app_lines(lyrics_of(catalog_dir, record['releaseId']).get(track['position'])) or []:
                    lines.add(norm_line(l['text'] if isinstance(l, dict) else getattr(l, 'text', str(l))))
            cands[tk] = (found[0][1]['title'], found, lines)
        per = {}
        for pair in book_read.read_pairs(SITE_CACHE / 'books' / 'zappa' / 'h' / 'index.html'):
            en = [norm_line(x) for x in pair['en']]
            best = max(cands.items(), key=lambda kv: sum(1 for x in en if x in kv[1][2]), default=None)
            if not best or sum(1 for x in en if x in best[1][2]) < max(3, 0.6 * len(en)):
                continue
            entry = per.setdefault(best[0], {'en': [], 'it': [], 'essay': []})
            entry['en'] += [(k == 0, x) for k, x in enumerate(pair['en'])]
            entry['it'] += [(k == 0, x) for k, x in enumerate(pair['it'])]
            entry['essay'] += pair['after']
        from book_read import _stanzas
        for tk, entry in per.items():
            title, found, _ = cands[tk]
            for record, track in found:
                tag = f'{record["title"][:30]} ({record["releaseId"]}) {track["position"]} <- zappabook {title[:25]}'
                essay = 'Commento di Michele Pizzi\n\n' + '\n\n'.join(entry['essay']) if entry['essay'] else ''
                if _import_one(files, touched, catalog_dir, record, track, label, {}, Song('', _stanzas(entry['en']), 'en'), Song('', _stanzas(entry['it']), 'it'), credit, tag, essay=essay, partial=True):
                    placed += 1
                else:
                    skipped += 1
    elif site in FANSITES:
        import fansites
        label, items = FANSITES[site]
        if site in ('testirock', 'davidbowieitalia', 'canzonimetal', 'mbmusic', 'wordsandmusic'):
            reader = getattr(fansites, f'read_{site}')
            items = [x for x in (reader(f) for f in sorted((SITE_CACHE / 'fansites' / site).glob('*.json'))) if x]
        else:
            items = getattr(fansites, f'read_{site}')()
        for it in items:
            keys = [_site_key(it['artist'])]
            if site == 'neilyoung':
                keys += ['crosby stills nash young', 'neil young and crazy horse', 'neil young crazy horse', 'crosby stills nash and young', 'buffalo springfield']
            for ak in keys:
                for record, track in by_key.get((ak, _site_key(it['title'])), []):
                    tag = f'{record["title"][:30]} ({record["releaseId"]}) {track["position"]} <- {site} {it["title"][:25]}'
                    if _import_one(files, touched, catalog_dir, record, track, label, it.get('comments', {}), it['original'], it['translation'], it['credit'], tag, only_if_alone=it.get('only_if_alone', False),
                                   essay=(f'Commento di {label}\n\n' + it['essay']) if it.get('essay') else ''):
                        placed += 1
                    else:
                        skipped += 1
    elif site == 'tradurrecanzoni':
        import tradurrecanzoni_read
        label = 'Tradurrecanzoni'
        for page in sorted((SITE_CACHE / 'tradurrecanzoni' / 'posts').glob('*.json'), key=lambda p: int(p.stem)):
            data = tradurrecanzoni_read.read(page)
            m = re.match(r'(.+?)\s+[–-]\s+(.+?):\s*testo', data['title']) if data else None
            if not m:
                continue
            for record, track in by_key.get((_site_key(m.group(2)), _site_key(m.group(1))), []):
                who = f'Traduzione di {data["credit"]}' if data['credit'] else 'Traduzione'
                tag = f'{record["title"][:30]} ({record["releaseId"]}) {track["position"]} <- tradurrecanzoni {page.stem}'
                if _import_one(files, touched, catalog_dir, record, track, label, {}, data['original'], data['translation'],
                               f'{who} (tradurrecanzoni.it, post {page.stem})', tag):
                    placed += 1
                else:
                    skipped += 1
    else:
        label = 'Testimania'
        for page in sorted((SITE_CACHE / 'testimania' / 'songs').glob('*.html'), key=lambda p: int(p.stem)):
            data = testimania_read.read(page)
            if not data:
                continue
            for record, track in by_key.get((_site_key(data['artist']), _site_key(data['title'])), []):
                tag = f'{record["title"][:30]} ({record["releaseId"]}) {track["position"]} <- testimania {page.stem}'
                if _import_one(files, touched, catalog_dir, record, track, label, {}, None, data['song'],
                               f'Traduzione di un utente (testimania.com, canzone {page.stem})', tag, only_if_alone=True):
                    placed += 1
                else:
                    skipped += 1
    print(f'placed {placed}, left alone {skipped}, releases {len(touched)}')
    if write:
        for rid in sorted(touched):
            write_file(catalog_dir, rid, files[rid])
            print('written', rid)


def main(argv):
    write = '--write' in argv
    argv = [a for a in argv if a != '--write']
    label = None
    catalog = DEFAULT_CATALOG
    for opt in ('--label', '--catalog'):
        if opt in argv:
            i = argv.index(opt)
            value = argv[i + 1]
            del argv[i:i + 2]
            if opt == '--label':
                label = value
            else:
                catalog = Path(value)
    if argv[0] == 'docx':
        cmd_docx(argv[1], int(argv[2]), label or 'Documento', catalog, write)
    elif argv[0] == 'blog':
        cmd_blog(argv[1], label or 'Blog', catalog, write)
    elif argv[0] == 'aws':
        cmd_aws(catalog, write)
    elif argv[0] in ('infinititesti', 'testimania', 'tradurrecanzoni', 'zoppo', 'neilyoung', 'idioteque', 'testirock', 'davidbowieitalia', 'canzonimetal', 'pinkfloyd', 'u2place', 'u2anchetu', 'pearljam', 'musicaememoria', 'wordsandmusic', 'mbmusic', 'u2book', 'genesisbook', 'zappabook'):
        cmd_site(argv[0], catalog, write)
    else:
        sys.exit(__doc__)


if __name__ == '__main__':
    main(sys.argv[1:])
