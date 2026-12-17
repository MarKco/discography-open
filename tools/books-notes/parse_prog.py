"""Donato Zoppo, Prog. Una suite lunga mezzo secolo (Arcana 2012): a history of progressive by periods, NOT one section per song.
So the parser looks for paragraphs that name a song of an OWNED record (title in italics / quotes / capitalised) while the
same paragraph or one of the 3 before names the artist, and keeps the sentences around the title as the note of that track.
Albums in this book are written in CAPITALS (a match made only of capitals is an album, not a song); songs are sometimes italic.
Writes out/prog.json."""
import html, json, re, sys, unicodedata
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent))
from catalog_index import CatalogIndex, row, norm

SOURCE = 'Commento di Donato Zoppo, Prog. Una suite lunga mezzo secolo'
HTML = Path(__file__).resolve().parents[1] / 'cache/books/prog/h/index.html'
MAXLEN = 1500
STRONG = re.compile(r'\b(brano|canzone|pezzo|suite|singolo|hit|ballata|title.?track|traccia|capolavoro)\b', re.I)
BIBLIO = re.compile(r',\s+(Roma|Milano|Viterbo|Torino|Firenze|Bologna|Londra|London|New York|Padova|Genova)\b[^.]{0,60},\s+(19|20)\d\d')
CONTEXT = 3                     # paragraphs before that may name the artist
PANORAMA = 4                    # more distinct songs of one record than this = an album overview
SONGWORDS = re.compile(r'\b(brano|canzone|pezzo|traccia|suite|title track|singolo|ballata|composizione|lato)\b', re.I)
ALIAS_STOP = {'orchestra', 'project', 'family', 'brothers', 'quartet', 'machine', 'whitest', 'fellowship', 'music', 'world',
              'sound', 'system', 'collective', 'band', 'group', 'trio', 'black', 'house', 'girl', 'council', 'style', 'earth',
              'shadow', 'puppets', 'wailers', 'crazy', 'horse', 'giant', 'workshop', 'friends', 'attractions', 'confederates',
              'costello', 'various', 'orchestral', 'manoeuvres', 'dance', 'electric', 'light', 'summer', 'weather', 'station',
              'freiberg', 'creach', 'convenience', 'kings', 'hearts', 'sunshine', 'revolution', 'blockheads', 'giles'}
MANUAL = {'emerson lake palmer': ['ELP', 'Emerson'], 'premiata forneria marconi': ['PFM'],
          'van der graaf generator': ['Van Der Graaf', 'VdGG', 'Hammill'], 'king crimson': ['Crimson', 'Fripp'],
          'banco del mutuo soccorso': ['Banco'], 'electric light orchestra': ['ELO'], 'jethro tull': ['Tull', 'Anderson'],
          'pink floyd': ['Floyd'], 'anderson bruford wakeman howe': ['ABWH']}


def tok(w):
    w = unicodedata.normalize('NFKD', w.lower()).encode('ascii', 'ignore').decode()
    return re.sub(r'[^a-z0-9]', '', w)


WORD = re.compile(r"[^\W_]+(?:['’][^\W_]+)*", re.U)


def tokens(text):
    """[(norm, original, marked)] ; marked = inside italics (..) or quotes «» “”."""
    out, mark, q = [], 0, 0
    pos = 0
    for m in re.finditer(r"[«»“”]|[^\W_]+(?:['’][^\W_]+)*", text):
        s = m.group(0)
        if s == '': mark += 1
        elif s == '': mark = max(0, mark - 1)
        elif s in '«“': q += 1
        elif s in '»”': q = max(0, q - 1)
        else:
            n = tok(s)
            if n:
                out.append((n, s, mark > 0 or q > 0))
    return out


def find_seq(toks, seq):
    n = len(seq)
    for i in range(len(toks) - n + 1):
        if all(toks[i + k][0] == seq[k] for k in range(n)):
            yield i


def paragraphs():
    s = HTML.read_text(encoding='utf-8')
    out = []
    for m in re.finditer(r'<p( class="([^"]*)")?[^>]*>(.*?)</p>', s, re.S):
        cls, body = m.group(2) or '', m.group(3)
        if cls == 'image' or 'img' in body[:10]:
            continue
        body = re.sub(r'<i [^>]*>', '', body).replace('</i>', '')
        txt = html.unescape(re.sub(r'<[^>]+>', '', body)).replace('\xa0', ' ')
        txt = ' '.join(txt.split())
        out.append((cls, txt))
    return out


def sentences(text):
    parts = re.split(r'(?<=[.!?…»”])\s+(?=[A-ZÈÀÉÌÒÙ«“"‘])', text)
    return [p for p in parts if p]


def aliases_of(names):
    al = set()
    for name in names:
        n = norm(name)
        if not n or n.startswith('various'):
            continue
        al.add(tuple(n.split()))
        if n.startswith('the '):
            al.add(tuple(n.split()[1:]))
        for k, v in MANUAL.items():
            if k == ' '.join(re.sub(r'[^a-z ]', ' ', n).split()):
                for a in v:
                    al.add(tuple(norm(a).split()))
        for w in n.split():
            if len(w) >= 5 and w not in ALIAS_STOP and w not in ('the', 'and'):
                al.add((w,))
        if n in ('yes', 'u2', 'tool', 'queen', 'cream', 'camel', 'kansas', 'traffic'):
            al.add((n,))
    return {a for a in al if a and (len(' '.join(a)) >= 5 or ' '.join(a) in ('yes', 'u2', 'elo', 'elp', 'pfm', 'tull'))}


def has_alias(toks, aliases, caps=True):
    for a in aliases:
        for i in find_seq(toks, list(a)):
            if not caps or toks[i][1][:1].isupper():
                return True
    return False


class Song:
    __slots__ = ('rec', 'trk', 'title', 'seq', 'album', 'aliases', 'live')


def build_songs(idx):
    songs = {}
    for r in idx.records:
        names = [a.get('name', '') for a in r.get('artists', [])] or [r.get('artist', '')]
        al = aliases_of(names)
        if not al:
            continue
        alb = norm(r['title'])
        live = bool(re.search(r'\blive\b|greatest|best of|collection|anthology|compilation', r['title'], re.I))
        for t in r.get('tracklist', []):
            tn = norm(t['title'])
            seq = tuple(tn.split())
            if not seq or len(tn.replace(' ', '')) < 4 or not t.get('position'):
                continue
            s = Song(); s.rec, s.trk, s.title, s.seq, s.album, s.aliases, s.live = r, t, tn, seq, alb, al, live
            songs.setdefault(seq, []).append(s)
    return songs


def caps_albums(toks):
    """Runs of >=1 all-capital words (the book's album titles), as normalised strings."""
    runs, cur = [], []
    for n, o, _ in toks:
        if len(o) >= 2 and o.upper() == o and not o.isdigit():
            cur.append(n)
        else:
            if cur: runs.append(' '.join(cur))
            cur = []
    if cur: runs.append(' '.join(cur))
    return runs


def main(catalog_dir=None):
    idx = CatalogIndex(catalog_dir) if catalog_dir else CatalogIndex()
    songs = build_songs(idx)
    maxn = max(len(k) for k in songs)
    paras = [(c, t) for c, t in paragraphs() if t]
    ptoks = [tokens(t) for c, t in paras]
    heading = [c.startswith('h') for c, t in paras]
    looses = {}
    hits = {}      # (releaseId, position) -> [(paragraph index, text)]
    meta = {}
    for pi, (cls, text) in enumerate(paras):
        if heading[pi] or len(text) < 80:
            continue
        # context = this paragraph + CONTEXT previous body paragraphs (stop at a heading)
        ctx = list(ptoks[pi]); j, got = pi - 1, 0
        while j >= 0 and got < CONTEXT and not heading[j]:
            ctx += ptoks[j]; j -= 1; got += 1
        ctx_albums = set(caps_albums(ctx))
        sents = sentences(text)
        found = []   # (song, sentence index)
        loose = {}
        for si, s in enumerate(sents):
            tk = tokens(s); ls = set()
            for i in range(len(tk)):
                for n in range(1, maxn + 1):
                    if i + n > len(tk): break
                    seq = tuple(x[0] for x in tk[i:i + n])
                    for sg in songs.get(seq, ()):
                        if len(''.join(seq)) >= 4 and has_alias(ctx, sg.aliases) and not set(seq) <= {w for a in sg.aliases for w in a}:
                            ls.add(sg.title)
            loose[si] = ls
        looses[pi] = loose
        for si, s in enumerate(sents):
            tk = tokens(s)
            for i in range(len(tk)):
                for n in range(1, maxn + 1):
                    if i + n > len(tk):
                        break
                    seq = tuple(x[0] for x in tk[i:i + n])
                    if seq not in songs:
                        continue
                    span = tk[i:i + n]
                    words = len(seq); chars = len(''.join(seq))
                    if all(o.upper() == o and len(o) > 1 for _, o, _ in span):
                        continue                                  # all capitals = an album title
                    marked = all(m for _, _, m in span)
                    cap = span[0][1][:1].isupper() and sum(1 for _, o, _ in span if o[:1].isupper()) * 2 >= words
                    if not (marked or cap):
                        continue
                    short = words <= 2 and chars < 14 or words == 1
                    if short and not marked:
                        continue
                    pos = [(m.start(), m.end()) for m in re.finditer(r"[^\W_]+(?:['’][^\W_]+)*", s) if tok(m.group(0))]
                    st, en = pos[i][0], pos[i + n - 1][1]
                    enum = bool(re.match(r'[\ue001»”]?\s*(,|e|ed|o|/|&)\s*[\ue000«“]?[A-Z]', s[en:en + 8])) or \
                        bool(re.search(r'[A-Z][^\s,]*\s*[\ue001»”]?\s*(,|e|ed|/|&)\s*[\ue000«“]?$', s[max(0, st - 14):st]))
                    for sg in songs[seq]:
                        if not has_alias(ctx, sg.aliases):
                            continue
                        if set(seq) <= {w for a in sg.aliases for w in a}:
                            continue                              # the title is the artist's name
                        if enum:
                            continue
                        if short and not (has_alias(tk, sg.aliases) or
                                          (sg.album in ctx_albums and sg.album != sg.title)):
                            continue
                        if sg.album == sg.title and not (SONGWORDS.search(s) and marked):
                            continue                              # song named like the album: only when clearly the track
                        found.append((sg, si))
        if not found:
            continue
        by_rec = {}
        for sg, si in found:
            by_rec.setdefault(sg.rec['releaseId'], set()).add(sg.title)
        # panorama check: too many different songs of one record in this paragraph
        over = {rid for rid, ts in by_rec.items() if len(ts) > PANORAMA}
        titles = {sg.title for sg, _ in found}
        per_sent = {si: loose[si] | {sg.title for sg, i2 in found if i2 == si} for si in loose}
        # two songs in one sentence = an enumeration ("A e B", "A / B"): not about one song, drop that sentence's hits
        found = [(sg, si) for sg, si in found if len(per_sent[si]) == 1]
        if not found:
            continue
        if BIBLIO.search(text):
            continue
        for sg, si in found:
            hits.setdefault(sg.title + '|' + ('%s' % id(sg.aliases)), [])
            key = (sg.rec['releaseId'], sg.trk['position'])
            meta[key] = (sg.rec, sg.trk)
            hits.setdefault(key, []).append((pi, si, sg, ctx_albums))
    # choose records: when a song is on several owned records pick the ones whose album the context names
    chosen = {}
    group = {}
    for key, lst in hits.items():
        if not isinstance(key, tuple):
            continue
        for pi, si, sg, ca in lst:
            group.setdefault((pi, si, sg.title, tuple(sorted(sg.aliases))[:1]), []).append((key, sg, ca))
    final = {}
    for g, items in group.items():
        recs = {}
        for key, sg, ca in items:
            recs.setdefault(key, (sg, ca))
        named = [(k, sg) for k, (sg, ca) in recs.items() if sg.album in ca or any(len(a.split()) >= 2 and (a.startswith(sg.album + ' ') or sg.album.startswith(a + ' ')) and min(len(a), len(sg.album)) >= 0.6 * max(len(a), len(sg.album)) for a in ca)]
        if named:
            pick = named
        else:
            sure = [(k, sg) for k, (sg, ca) in recs.items() if not sg.live]
            # an unnamed album: accept only when exactly one owned record (not live/compilation) has the song and no other album is named
            if len(recs) == 1 and len(sure) == 1 and not any(ca for _, ca in recs.values()):
                pick = sure
            elif len(recs) == 1 and len(sure) == 1:
                pick = []        # the paragraph names other albums: the song may be from one we do not own
            else:
                pick = []
        if any(not sg.live for k, sg in pick):
            pick = [(k, sg) for k, sg in pick if not sg.live]          # the note is about the song, not its live version
        for k, sg in pick:
            final.setdefault(k, set()).add((g[0], g[1], sg.title))
    rows = []
    for key, occ in sorted(final.items(), key=lambda kv: kv[0]):
        rec, trk = meta[key]
        texts, seen = [], set()
        for pi, si, title in sorted(occ):
            if any(a <= si <= b for a, b in seen):
                continue
            sents = sentences(paras[pi][1])
            lo = hi = si
            title_seq = tuple(title.split())
            def other_subject(k):
                tk = tokens(sents[k])
                if looses[pi].get(k, set()) - {title}:
                    return True
                if caps_albums(tk) and not any(True for _ in find_seq(tk, list(title_seq))):
                    return True
                return False
            # the sentences that name the piece (first to last), then one more when it goes on about it
            same_ks = [k for k in range(len(sents)) if title in looses[pi].get(k, set()) or
                       any(True for _ in find_seq(tokens(sents[k]), list(title_seq)))]
            lo, hi = si, si
            for k in same_ks:
                if k < si:
                    ok = all(not other_subject(m) for m in range(k, si + 1)) and not caps_albums(tokens(sents[k]))
                    if ok and k < lo: lo = k
                elif k > si and all(not other_subject(m) for m in range(si + 1, k + 1)):
                    hi = max(hi, k)
            lo = max([lo] + [b + 1 for a, b in seen if b < si])
            while len(' '.join(sents[lo:hi + 1])) > MAXLEN and hi > si:
                hi -= 1
            seen.add((lo, hi))
            about = same_ks and len(same_ks) >= 2 or STRONG.search(sents[si]) or \
                sents[si].lstrip('\ue000«“ ')[:len(title)].lower() == title[:len(title)] and False
            piece = ' '.join(sents[lo:hi + 1]).replace('', '').replace('', '')
            # following paragraph that goes on about the same song
            if hi == len(sents) - 1 and pi + 1 < len(paras) and not heading[pi + 1]:
                nxt = paras[pi + 1][1].replace('', '').replace('', '')
                nt = tokens(paras[pi + 1][1])
                same = any(True for _ in find_seq(nt, list(title_seq)))
                other = bool(caps_albums(nt))
                if (same and not other or SONGWORDS.search(nt and nxt) and not other and same) and len(piece) + len(nxt) + 2 <= MAXLEN:
                    piece += '\n\n' + nxt
            if len(piece) >= 200 and about and sum(map(len, texts)) < MAXLEN:
                texts.append(piece[:MAXLEN])
        if texts:
            text = '\n\n'.join(dict.fromkeys(texts))
            if len(text) > MAXLEN + 200:
                cut = max(text.rfind('. ', 0, MAXLEN + 200), text.rfind('\n\n', 0, MAXLEN + 200))
                text = text[:cut + 1].strip() if cut > 600 else text[:MAXLEN]
            rows.append(row(rec, trk, SOURCE, text))
    out = Path(__file__).resolve().parent / 'out' / 'prog.json'
    json.dump(rows, open(out, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    print(f'{len(rows)} notes on {len({r["releaseId"] for r in rows})} records -> {out}')
    return rows


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else None)
