"""Fan sites with Italian translations (personal use; robots.txt read first; Maggie's Farm and Riflessioni.it are NOT used: their robots.txt forbids
AI crawlers). One adapter per site: a downloader (writes tools/cache/fansites/<name>/…, 2 s a request, resumable, stops at 403/429/challenge) and a reader
that returns items {"artist" (normalized), "title", "original": Song|None, "translation": Song, "credit": str, "essay": str}.
Usage:  fansites.py fetch <name> <catalog.json> [<catalog.json> …]     (only the pages whose artist + title are on a track of a catalog)
        fansites.py count <name> <catalog.json> …                      (what would be fetched)
Sites: neilyoung (blogger feed), idioteque (Radiohead, WordPress pages), testirock (WordPress posts)."""
import html
import json
import re
import sys
import time
import urllib.request
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from docx_read import Song, clean  # noqa: E402
from site_fetch import catalog_keys, n, UA  # noqa: E402

CACHE = Path(__file__).resolve().parent.parent / 'cache'
WP = {  # name -> (base url, REST collection, index cache dir)
    'testirock': ('https://testirock.altervista.org', 'posts'),
    'davidbowieitalia': ('https://www.davidbowieitalia.it', 'posts'),
    'leonardcohen': ('https://www.leonardcohen.it', 'posts'),
    'legendarycover': ('https://legendarycover.it', 'posts'),
    'canzonimetal': ('https://canzonimetal.altervista.org', 'posts'),
    'mbmusic': ('https://www.mbmusic.it', 'posts'),
    'wordsandmusic': ('https://www.wordsandmusic.it', 'posts'),
}


def plain(fragment):
    return clean(html.unescape(re.sub(r'<[^>]+>', '', fragment)))


def song_from_lines(lines, title=''):
    """lines: texts, None = blank (stanza break) -> Song."""
    stanzas, cur = [], []
    for l in lines:
        if l:
            cur.append((l, [], []))
        elif cur:
            stanzas.append(cur)
            cur = []
    if cur:
        stanzas.append(cur)
    return Song(title, stanzas, '')


def lines_of_html(fragment):
    """<br>, <div>, <p> end a line; an empty one is a stanza break -> list of text|None."""
    t = re.sub(r'<br\s*/?>|</div>|</p>', '\n', fragment)
    t = re.sub(r'<[^>]+>', '', t)
    return [clean(html.unescape(x)) or None for x in t.split('\n')]


# ---------------------------------------------------------------- download

def get(url):
    try:
        data = urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=60).read()
    except Exception as e:
        print('error', url, e, flush=True)
        if any(c in str(e) for c in ('403', '429')):
            sys.exit('stopped: the site refuses')
        return None
    if b'cf-challenge' in data[:3000].lower() or b'just a moment' in data[:3000].lower():
        sys.exit('stopped: a challenge')
    time.sleep(2)
    return data


def wp_wanted(name, keys, parse_title):
    index = json.loads((CACHE / name / 'index.json').read_text())
    wanted = {}
    for p in index:
        a_t = parse_title(html.unescape(p['title']))
        if a_t and (n(a_t[0]), n(a_t[1])) in keys:
            wanted[p['id']] = p['title']
    return wanted


def wp_fetch(name, keys, parse_title, dry):
    base, coll = WP[name]
    out = CACHE / 'fansites' / name
    out.mkdir(parents=True, exist_ok=True)
    wanted = wp_wanted(name, keys, parse_title)
    todo = [i for i in wanted if not (out / f'{i}.json').exists()]
    print(f'{name}: {len(wanted)} posts match, {len(todo)} to download', flush=True)
    if dry:
        return
    for i in todo:
        data = get(f'{base}/wp-json/wp/v2/{coll}/{i}?_fields=id,slug,title,content,link')
        if data:
            (out / f'{i}.json').write_bytes(data)
    print(name, 'done', len(list(out.glob('*.json'))), flush=True)


# title parsers: -> (artist, title) or None
def title_testirock(t):
    m = re.match(r'(.+?)\s+[–-]\s+(.+)$', t)
    return (m.group(2), m.group(1)) if m else None


def title_bowie(t):
    m = re.match(r'(.+?)\s*\|\s*Testo e Traduzione', t, re.I)
    return ('David Bowie', m.group(1).strip()) if m else None


def title_canzonimetal(t):
    m = re.match(r'(.+?)\s+[–-]\s+([^–-]+)$', t)
    return (m.group(2).strip(), m.group(1).strip()) if m else None


def title_mbmusic(t):
    m = re.match(r'(.+?)\s+[–-]\s+(.+?)\s+[–-]\s+Testo e Traduzione\s*$', t, re.I)
    return (m.group(1).strip(), m.group(2).strip()) if m else None


def title_wordsandmusic(t):
    """'Traduzione Money, Pink Floyd' -> ('Pink Floyd', 'Money'); a duet 'A/B' or 'A Feat. B' -> the first artist."""
    m = re.match(r'Traduzione\s+(.+),\s*([^,]+)$', t)
    if not m:
        return None
    artist = re.split(r'\s*/\s*|\s+(?:feat\.?|ft\.?)\s+', m.group(2).strip(), flags=re.I)[0]
    return (artist, m.group(1).strip())


PARSERS = {'wordsandmusic': title_wordsandmusic, 'mbmusic': title_mbmusic, 'canzonimetal': title_canzonimetal, 'testirock': title_testirock, 'davidbowieitalia': title_bowie}


# ---------------------------------------------------------------- readers

def read_testirock(path):
    """Echoes-style posts: <div class="textun"> holds paragraphs: the original stanza, then the same stanza translated in <strong>."""
    post = json.loads(Path(path).read_text())
    c = post['content']['rendered']
    a_t = title_testirock(plain(post['title']['rendered']))
    m = re.search(r'<div class="textun">(.*?)</div>\s*(?=<div id="album-full"|<div|$)', c, re.S)
    if not a_t or not m:
        return None
    orig, trans = [], []
    for p in re.findall(r'<p[^>]*>(.*?)</p>', m.group(1), re.S):
        bold = re.fullmatch(r'\s*<strong>(.*)</strong>\s*', p, re.S)
        target = trans if bold else orig
        target += lines_of_html(bold.group(1) if bold else p) + [None]
    if not any(orig) or not any(trans):
        return None
    credit = re.search(r'traduzione (?:inviata|di)[^<]*', c, re.I)
    return {'artist': n(a_t[0]), 'title': a_t[1], 'original': song_from_lines(orig), 'translation': song_from_lines(trans),
            'credit': (clean(credit.group(0)) + ' (testirock.altervista.org)') if credit else f'testirock.altervista.org (post {post["id"]})', 'essay': ''}


def read_davidbowieitalia(path):
    """Two wp-block-columns (English | Italian) with numbered <sup> marks, then commentary paragraphs and numbered notes ("<sup>1</sup> text"). Marks are put on the
    Italian side (anchor = last 5 words before the mark); the commentary becomes the essay."""
    post = json.loads(Path(path).read_text())
    c = html.unescape(post['content']['rendered'])
    cols = re.findall(r'<div class="wp-block-column[^"]*">(.*?)</div>', c, re.S)
    a_t = title_bowie(plain(post['title']['rendered']))
    if len(cols) < 2 or not a_t:
        return None
    comments = {}
    def side(frag, with_marks):
        lines = []
        for p_ in re.findall(r'<p[^>]*>(.*?)</p>', frag, re.S):
            if re.fullmatch(r'\s*<em>.*?</em>\s*', p_, re.S) and len(plain(p_)) < 60:
                continue                                  # "(David Bowie)" credit line
            for raw in re.split(r'<br\s*/?>', p_):
                ids, anchors, text, pos = [], [], '', 0
                for m in re.finditer(r'<sup[^>]*>(?:<strong>)?(\d+)(?:</strong>)?</sup>', raw):
                    text += plain(raw[pos:m.start()]); pos = m.end()
                    if with_marks:
                        ids.append(f'n{m.group(1)}'); anchors.append(' '.join(text.split()[-5:]))
                text = clean(text + plain(raw[pos:]))
                if text:
                    lines.append((text, ids, anchors))
            lines.append(None)
        return lines
    def song(lines):
        stanzas, cur = [], []
        for l in lines:
            if l:
                cur.append(l)
            elif cur:
                stanzas.append(cur); cur = []
        if cur:
            stanzas.append(cur)
        return Song('', stanzas, '')
    orig, trans = song(side(cols[0], False)), song(side(cols[1], True))
    if len(orig.lines()) < 3 or len(trans.lines()) < 3:
        return None
    rest = c[c.index(cols[1]) + len(cols[1]):]
    essay = []
    for p_ in re.findall(r'<p[^>]*>(.*?)</p>', rest, re.S):
        m = re.match(r'\s*<sup[^>]*>(?:<strong>)?(\d+)(?:</strong>)?</sup>(.*)', p_, re.S)
        if m:
            comments[f'n{m.group(1)}'] = ('', plain(m.group(2)))
        elif plain(p_):
            essay.append(plain(p_))
    return {'artist': 'david bowie', 'title': a_t[1], 'original': orig, 'translation': trans, 'comments': comments,
            'credit': f'Traduzione da davidbowieitalia.it ({post.get("link", "")})', 'essay': '\n\n'.join(essay)}


def read_canzonimetal(path):
    """Posts "Title – Artist": <div class="texten"> (original) and <div class="textit"> (Italian), an <h3> title in each, paragraphs = stanzas."""
    post = json.loads(Path(path).read_text())
    c = post['content']['rendered']
    a_t = title_canzonimetal(plain(post['title']['rendered']))
    en = re.search(r'<div class="texten"[^>]*>(.*?)</div>', c, re.S)
    it = re.search(r'<div class="textit"[^>]*>(.*?)</div>', c, re.S)
    if not (a_t and en and it):
        return None
    def side(frag):
        frag = re.sub(r'<h3>.*?</h3>', '', frag, flags=re.S)
        return lines_of_html(frag)
    orig, trans = song_from_lines(side(en.group(1))), song_from_lines(side(it.group(1)))
    if len(orig.lines()) < 3 or len(trans.lines()) < 3:
        return None
    return {'artist': n(a_t[0]), 'title': a_t[1], 'original': orig, 'translation': trans,
            'credit': f'Traduzione da canzonimetal.altervista.org ({post.get("link", "")})', 'essay': ''}


PF = 'https://pinkfloyd.lacortedeimiracoli.com/service/api/v1'


def pinkfloyd_fetch(dry):
    """La Corte dei Miracoli (Roger Waters & Pink Floyd): JSON API, album list then traduzioni/<album id> = one row per song (English | Italian html)."""
    out = CACHE / 'fansites' / 'pinkfloyd'
    out.mkdir(parents=True, exist_ok=True)
    if not (out / 'albums.json').exists():
        if dry:
            return
        (out / 'albums.json').write_bytes(get(f'{PF}/album'))
    albums = json.loads((out / 'albums.json').read_text())
    todo = [a for a in albums if a['album_translate'] == '1' and a['album_identify'] and not (out / f'{a["album_ID"]}.json').exists()]
    print(f'pinkfloyd: {len(todo)} albums to download', flush=True)
    if dry:
        return
    for a in todo:
        data = get(f'{PF}/traduzioni/{a["album_ID"]}')
        if data:
            (out / f'{a["album_ID"]}.json').write_bytes(data)


def read_pinkfloyd():
    out = []
    base = CACHE / 'fansites' / 'pinkfloyd'
    albums = {a['album_ID']: a for a in json.loads((base / 'albums.json').read_text())}
    for f in sorted(base.glob('[0-9]*.json')):
        album = albums.get(f.stem)
        if not album:
            continue
        for row in json.loads(f.read_text()):
            def side(h):
                h = re.sub(r'<h3[^>]*>.*?</h3>', '', h, flags=re.S)
                h = re.sub(r'//.*?//|\[\[.*?\]\]|\*\*.*?\*\*', '', h, flags=re.S)
                return lines_of_html(h)
            title = plain(re.search(r'<h3[^>]*>(.*?)</h3>', row['song_eng'], re.S).group(1)) if re.search(r'<h3', row['song_eng']) else ''
            orig, trans = song_from_lines(side(row['song_eng'])), song_from_lines(side(row['song_ita']))
            if not title or len(orig.lines()) < 3 or len(trans.lines()) < 3:
                continue
            for author in album['album_author'].split(','):
                out.append({'artist': author.strip().lower(), 'title': title, 'original': orig, 'translation': trans,
                            'credit': f'Traduzione da La Corte dei Miracoli (pinkfloyd.lacortedeimiracoli.com, album {album["album_title"].title()})', 'essay': ''})
                break
    return out


U2 = 'https://win.u2place.it/pages'


def u2place_fetch(keys, dry):
    """U2place (win.u2place.it): albuminfo.asp?IDa=N lists the songs, testi.asp?IDc=M&flalbum=1 has two columns (English | Italian)."""
    out = CACHE / 'fansites' / 'u2place'
    out.mkdir(parents=True, exist_ok=True)
    todo = []
    for a in range(1, 40):
        f = out / f'album-{a}.html'
        if not f.exists():
            if dry:
                continue
            data = get(f'{U2}/albuminfo.asp?IDa={a}')
            if not data or b'<ol class="tracklist">' not in data:
                continue
            f.write_bytes(data)
        for cid, title in re.findall(r'testi\.asp\?IDc=(\d+)&amp;flalbum=1">(.*?)</a>', f.read_text(encoding='latin-1')):
            if ('u2', n(html.unescape(title))) in keys and not (out / f'{cid}.html').exists():
                todo.append((cid, a))
    print(f'u2place: {len(todo)} songs to download', flush=True)
    if dry:
        return
    for cid, a in todo:
        data = get(f'{U2}/testi.asp?IDc={cid}&flalbum={a}')
        if data:
            (out / f'{cid}.html').write_bytes(data)


def read_wordsandmusic(path):
    """wordsandmusic.it (Dario Migliorini): the Italian text only, after an <h2> with the Italian title, as stanzas of <br> lines, up to the next <h3>
    ("Ascolta la canzone"). No original text: the app's own lyrics stand in (see _import_one), so it is used only for tracks no other site translated."""
    post = json.loads(Path(path).read_text())
    a_t = title_wordsandmusic(plain(post['title']['rendered']))
    c = post['content']['rendered']
    h2 = re.search(r'<h2[^>]*>(.*?)</h2>', c, re.S)
    if not a_t or not h2:
        return None
    body = c[h2.end():]
    stop = re.search(r'<h[23]', body)
    body = body[:stop.start()] if stop else body
    lines = []
    for p in re.findall(r'<p[^>]*>(.*?)</p>', body, re.S):
        got = lines_of_html(re.sub(r'\s*\n\s*', ' ', p))
        if any(got):
            lines += got + [None]
    song = song_from_lines(lines)
    if len(song.lines()) < 4:
        return None
    return {'artist': a_t[0], 'title': a_t[1], 'original': None, 'translation': song, 'only_if_alone': True,
            'credit': f'Traduzione di Dario Migliorini (wordsandmusic.it, {plain(post["title"]["rendered"])})', 'essay': ''}


def read_u2place():
    out = []
    for f in sorted((CACHE / 'fansites' / 'u2place').glob('[0-9]*.html')):
        s = f.read_text(encoding='latin-1')
        cols = re.findall(r'<div class="lyr-col">(.*?)</div>', s, re.S)
        t = re.search(r'<h1>(.*?)</h1>', s, re.S)
        if len(cols) < 2 or not t:
            continue
        sides = [lines_of_html(re.sub(r'<h2>.*?</h2>', '', c, flags=re.S)) for c in cols[:2]]
        orig, trans = song_from_lines(sides[0]), song_from_lines(sides[1])
        if len(orig.lines()) < 3 or len(trans.lines()) < 3:
            continue
        out.append({'artist': 'u2', 'title': plain(t.group(1)), 'original': orig, 'translation': trans,
                    'credit': f'Traduzione da U2place (win.u2place.it, canzone {f.stem})', 'essay': ''})
    return out


def read_mbmusic(path):
    """Posts "Artist – Title – Testo e Traduzione": paragraphs of lines "<strong>English</strong> – Italiano" (one line each)."""
    post = json.loads(Path(path).read_text())
    a_t = title_mbmusic(plain(post['title']['rendered']))
    if not a_t:
        return None
    c = html.unescape(re.sub(r'<nav>.*?</nav>', '', post['content']['rendered'], flags=re.S))
    orig, trans = [], []
    for p_ in re.findall(r'<p[^>]*>(.*?)</p>', c, re.S):
        got = 0
        for raw in re.split(r'<br\s*/?>', p_):
            m = re.match(r'\s*<strong>(.*?)</strong>\s*(?:&nbsp;|\s)*[–-]\s*(.+)$', raw, re.S)
            if m and plain(m.group(1)) and plain(m.group(2)):
                orig.append(plain(m.group(1))); trans.append(plain(m.group(2))); got += 1
        if got:
            orig.append(None); trans.append(None)
    if sum(1 for x in orig if x) < 4:
        return None
    return {'artist': n(a_t[0]), 'title': a_t[1], 'original': song_from_lines(orig), 'translation': song_from_lines(trans),
            'credit': f'Traduzione da mbmusic.it ({post.get("link", "")})', 'essay': ''}


def read_neilyoung(path=CACHE / 'neilyoung' / 'posts.json'):
    """Blogger posts "English / Italian" title; the original, then "* * * *", then the Italian in italics; later blocks (after "-----") are variants: ignored."""
    out = []
    for post in json.loads(Path(path).read_text()):
        c = post['content']
        if '* * * *' not in c:
            continue
        first = re.split(r'-{10,}|<hr', c)[0]
        head, _, tail = first.partition('* * * *')
        title = post['title'].split(' / ')[0].strip()
        orig, trans = lines_of_html(head), lines_of_html(tail)
        strip = lambda ls: [None if x is None else x for x in ls]
        def trim(ls):
            while ls and ls[0] is None:
                ls = ls[1:]
            return ls
        orig, trans = trim(strip(orig)), trim(strip(trans))
        if sum(1 for x in orig if x) < 3 or sum(1 for x in trans if x) < 3:
            continue
        out.append({'artist': 'neil young', 'title': title, 'original': song_from_lines(orig), 'translation': song_from_lines(trans),
                    'credit': f'Traduzione da neilyoungtradotto.com ({post["link"]})', 'essay': ''})
    return out


def idioteque_fetch(dry):
    out = CACHE / 'fansites' / 'idioteque.json'
    if out.exists() or dry:
        return
    pages = []
    for page in range(1, 6):
        data = get(f'https://www.idioteque.it/wp-json/wp/v2/pages?parent=62&per_page=100&page={page}&_fields=id,title,content,link')
        if not data:
            break
        batch = json.loads(data)
        pages += batch
        if len(batch) < 100:
            break
    out.write_text(json.dumps(pages))
    print('idioteque pages', len(pages))


def read_idioteque(path=CACHE / 'fansites' / 'idioteque.json'):
    """WPBakery pages: [vc_column_text] original [/vc_column_text] [vc_column_text] Italian [/vc_column_text]; the first line of each is the title in bold."""
    out = []
    for page in json.loads(Path(path).read_text()):
        c = html.unescape(page['content']['rendered'])
        blocks = re.findall(r'\[vc_column_text\](.*?)\[/vc_column_text\]', c, re.S)
        if len(blocks) < 2:
            continue
        sides = []
        for b in blocks[:2]:
            ls = lines_of_html(b)
            while ls and ls[0] is None:
                ls = ls[1:]
            sides.append(ls)
        orig, trans = sides
        if len([x for x in orig if x]) < 3 or len([x for x in trans if x]) < 3:
            continue
        title = plain(page['title']['rendered'])
        out.append({'artist': 'radiohead', 'title': title, 'original': song_from_lines(orig[1:] if orig[0] and orig[0].lower() == title.lower() else orig),
                    'translation': song_from_lines(trans[1:]), 'credit': f'Traduzione da idioteque.it ({page.get("link", "")})', 'essay': ''})
    return out


# ---------------------------------------------------------------- Pearl Jam Online (pearljamonline.it)
PJ = 'https://www.pearljamonline.it'


def pearljam_fetch(dry):
    """pearljamonline.it: the index page lists one page per album (…-testi-traduzioni/); each page has, per song, an <h5> title and two columns
    (English | Italian). robots.txt allows everything (read 2026-12-03). Pages are small in number: all of them are downloaded."""
    out = CACHE / 'fansites' / 'pearljam'
    out.mkdir(parents=True, exist_ok=True)
    index = out / 'index.html'
    if not index.exists():
        if dry:
            return
        data = get(f'{PJ}/testi-traduzioni-pearl-jam-eddie-vedder/')
        if not data:
            return
        index.write_bytes(data)
    pages = sorted({m for m in re.findall(r'href="https://www\.pearljamonline\.it/(?:pj-wp/)?([a-z0-9-]*(?:testi|traduzioni)[a-z0-9-]*)/"', index.read_text(encoding='utf-8'))
                    if not m.startswith(('en/', 'testi-traduzioni-pearl-jam'))})
    print(f'pearljam: {len(pages)} pages', flush=True)
    for slug in pages:
        f = out / f'{slug}.html'
        if f.exists() or dry:
            continue
        data = get(f'{PJ}/{slug}/')
        if data:
            f.write_bytes(data)


def read_pearljam():
    out = []
    cell = re.compile(r'<div class="siteorigin-widget-tinymce textwidget">(.*?)</div>', re.S)
    for f in sorted(p for p in (CACHE / 'fansites' / 'pearljam').glob('*.html') if p.stem != 'index'):
        s = f.read_text(encoding='utf-8')
        parts = re.split(r'<h5>', s)[1:]
        for part in parts:
            title = plain(re.sub(r'<span[^>]*></span>', '', part.split('</h5>')[0]))
            cells = cell.findall(part.split('<h5>')[0])
            cells = [c for c in cells if '<h5' not in c]
            if len(cells) < 2 or not title:
                continue
            orig, trans = song_from_lines(lines_of_html(cells[0])), song_from_lines(lines_of_html(cells[1]))
            if len(orig.lines()) < 3 or len(trans.lines()) < 3:
                continue
            out.append({'artist': 'eddie vedder' if f.stem.startswith('eddie-vedder') else 'pearl jam', 'title': title.title() if title.isupper() else title, 'original': orig, 'translation': trans,
                        'credit': f'Traduzione da Pearl Jam Online (pearljamonline.it, {f.stem})', 'essay': ''})
    return out


# ---------------------------------------------------------------- Musica & Memoria (musicaememoria.com)
MM = 'https://www.musicaememoria.com'
MM_INDEXES = ('Lista-traduzioni.htm', 'Singoli.htm', 'Inglese-testi.htm', 'traduzio1.htm', 'testi_elenco.htm')
MM_NAV = {'index.html', 'novita.htm', 'Mappa.htm', 'formgb.htm', 'la_posta_di_musica_e_memoria.htm', 'Note-sito.htm', 'real_stereo.htm', 'traduzio1.htm', 'inglese.htm',
          'Singoli.htm', 'Elencoperautori.htm', 'testi_elenco.htm', 'Inglese-testi.htm', 'Lista-traduzioni.htm', 'Info-Varie1.htm', 'discografie1.htm', 'Musicaecinema.htm',
          'menu_covers.htm', 'DISCLAIMER.htm', 'mem_espanol.htm', 'portuguese.htm', 'this_site_in_english.htm', 'menu_musica_brasiliana.htm', 'Portoghese1.htm',
          'top_5.htm', 'playlist_musica_e_memoria.htm', 'musica_classica_menu.htm', 'complessi_beat.htm'}


def musicaememoria_fetch(keys, dry):
    """musicaememoria.com: translated albums (one table row per verse: English | Italian) and singles (one row per stanza). The index pages are read; every
    album page is downloaded, a single only when its link text names an artist of a catalog (robots.txt has no rules, read 2026-12-03; non-commercial site,
    'Riproduzione per usi commerciali non consentita': personal use)."""
    out = CACHE / 'fansites' / 'musicaememoria'
    out.mkdir(parents=True, exist_ok=True)
    artists = {a for a, _ in keys if len(a) > 2}
    names = []
    for idx in MM_INDEXES:
        f = out / ('_index_' + idx)
        if not f.exists():
            if dry:
                continue
            data = get(f'{MM}/{idx}')
            if not data:
                continue
            f.write_bytes(data)
        albums = idx in ('Lista-traduzioni.htm', 'Inglese-testi.htm', 'traduzio1.htm')
        for h, t in re.findall(r'<a [^>]*href="([A-Za-z0-9_\-]+\.htm)"[^>]*>(.*?)</a>', f.read_text(encoding='latin-1'), re.S):
            if h in MM_NAV or h in names:
                continue
            text = n(html.unescape(re.sub(r'<[^>]+>', ' ', t)) + ' ' + h.replace('_', ' ').replace('-', ' '))
            if albums or any(a in text for a in artists):
                names.append(h)
    todo = [h for h in names if not (out / h).exists()]
    print(f'musicaememoria: {len(names)} pages, {len(todo)} to download', flush=True)
    if dry:
        return
    for h in todo:
        data = get(f'{MM}/{h}')
        if data:
            (out / h).write_bytes(data)


def read_musicaememoria():
    """-> items {"artist", "title", "original", "translation", "credit", "essay"} from the pages in cache/fansites/musicaememoria.
    Two layouts: an album page has one table row per verse (English | Italian) and a green header row `<a name="Song">Song</a> | Italian title` per song;
    a single page has one row per stanza (lines split by <br>) and the song is the page's title. The numbered notes ("(1)") are dropped: they are in a
    separate section where the numbering restarts for every song, not safe to attach."""
    out = []
    row = re.compile(r'<tr[^>]*>(.*?)</tr>', re.S)
    cell = re.compile(r'<td[^>]*>(.*?)(?=</td>|<td|$)', re.S)
    marker = re.compile(r'\s*\(\d{1,2}\)')
    for f in sorted((CACHE / 'fansites' / 'musicaememoria').glob('*.htm')):
        if f.name.startswith('_index_'):
            continue
        s = f.read_text(encoding='latin-1', errors='replace')
        m = re.search(r'<title>Musica (?:&amp;|&) Memoria / (.*?)</title>', s, re.S)
        if not m or ' - ' not in html.unescape(m.group(1)):
            continue
        artist, album = [x.strip() for x in html.unescape(m.group(1)).split(' - ', 1)]
        songs, cur = [], None
        body = s[s.find('<body'):]
        body = body.split('name="Note:"')[0]
        for r in row.findall(body):
            cells = [c for c in cell.findall(r) if re.search(r'width="?(?:50)%?', r)] if False else cell.findall(r)
            if len(cells) != 2:
                continue
            a, b = cells
            if re.search(r'<a name="[^"]+">', a) and 'bgcolor' in r.lower():
                name = plain(re.search(r'<a name="([^"]+)">', a).group(1))
                if name.lower() in ('top', 'note:'):
                    continue
                cur = {'title': name, 'o': [], 't': []}
                songs.append(cur)
                continue
            if cur is None:
                if not songs and ('<br' in a.lower() or plain(a)):
                    cur = {'title': album, 'o': [], 't': []}
                    songs.append(cur)
                else:
                    continue
            la, lb = lines_of_html(re.sub(r'\s+', ' ', a)), lines_of_html(re.sub(r'\s+', ' ', b))
            cur['o'] += la + ([None] if '<br' in a.lower() else [])
            cur['t'] += [marker.sub('', x) if x else x for x in lb] + ([None] if '<br' in b.lower() else [])
        for sg in songs:
            orig, trans = song_from_lines(sg['o']), song_from_lines(sg['t'])
            if len(orig.lines()) < 3 or len(trans.lines()) < 3:
                continue
            out.append({'artist': artist, 'title': sg['title'], 'original': orig, 'translation': trans,
                        'credit': f'Traduzione da Musica & Memoria (musicaememoria.com, {f.stem})', 'essay': ''})
    return out


# ---------------------------------------------------------------- U2 Anche Tu! (digilander.libero.it/u2anchetu, gone: read from the Wayback Machine)
U2AT = ('ab', 'atyclb', 'best8090', 'best8090b', 'best9000', 'best9000b', 'boy', 'htdaab', 'jt', 'mdh', 'nloth', 'oct', 'ost', 'pop', 'rnh', 'uabrs', 'uf', 'v1', 'v2', 'v3', 'war', 'wide', 'zoo')


def u2anchetu_fetch(dry):
    """The translations of Abbi's "U2/Anche Tu!" (the site U2place points to for translations; Digilander answers 410 since it closed): one frame page
    t_<album>_t.html per album, a table with one row per song (English | Italian). Downloaded from web.archive.org, 2 s apart."""
    out = CACHE / 'fansites' / 'u2anchetu'
    out.mkdir(parents=True, exist_ok=True)
    for c in U2AT:
        f = out / f't_{c}_t.html'
        if f.exists() or dry:
            continue
        data = get(f'https://web.archive.org/web/2025id_/http://digilander.libero.it/u2anchetu/t_{c}_t.html')
        if data:
            f.write_bytes(data)


def read_u2anchetu():
    """Two layouts: a row per song with the bold title at the top of each cell, or a title-only row followed by a row with just the two texts."""
    bold = re.compile(r'<(strong|b)>(.*?)</\1>', re.S | re.I)

    def split(cell):
        cell = re.sub(r'\s*\n\s*', ' ', cell)
        m = bold.search(cell)
        title = ''
        if m and m.start() < 400:
            title = plain(re.sub(r'<br\s*/?>', ' ', m.group(2)))
            cell = cell[:m.start()] + cell[m.end():]
        lines = lines_of_html(cell)
        return title, song_from_lines(lines)

    out = []
    for f in sorted((CACHE / 'fansites' / 'u2anchetu').glob('t_*_t.html')):
        s = f.read_text(encoding='latin-1')
        pending = ''
        for row in re.findall(r'<tr>(.*?)</tr>', s, re.S):
            cells = re.findall(r'<td[^>]*>(.*?)</td>', row, re.S)
            if len(cells) < 2:
                continue
            (t0, orig), (_, trans) = split(cells[0]), split(cells[1])
            if len(orig.lines()) < 3 or len(trans.lines()) < 3:
                if t0:
                    pending = t0
                continue
            title = t0 or pending
            pending = ''
            if not title:
                continue
            out.append({'artist': 'u2', 'title': title.title() if title.isupper() else title, 'original': orig, 'translation': trans,
                        'credit': f'Traduzione da U2/Anche Tu! di Abbi (digilander.libero.it/u2anchetu, archiviato su web.archive.org, {f.stem[2:-2]})', 'essay': ''})
    return out


if __name__ == '__main__':
    cmd, name = sys.argv[1], sys.argv[2]
    keys = catalog_keys(sys.argv[3:])
    dry = cmd == 'count'
    if name in WP:
        wp_fetch(name, keys, PARSERS[name], dry)
    elif name == 'idioteque':
        idioteque_fetch(dry)
    elif name == 'u2place':
        u2place_fetch(keys, dry)
    elif name == 'pearljam':
        pearljam_fetch(dry)
    elif name == 'u2anchetu':
        u2anchetu_fetch(dry)
    elif name == 'musicaememoria':
        musicaememoria_fetch(keys, dry)
    elif name == 'pinkfloyd':
        pinkfloyd_fetch(dry)
    else:
        sys.exit('unknown site')

