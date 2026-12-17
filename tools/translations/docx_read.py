"""Reads a translation document (.docx from Google Docs) into songs: original stanzas, Italian stanzas, and the Word comments
(= the translator's notes) with the words they are attached to. Standard library only; read-only on the files.

Two layouts have been seen:
  * "table": one table per song, one row, two cells (original | translation), every line a paragraph, the first paragraph of each cell is the title;
  * "blocks": the original (title in a bigger font, then the stanzas) followed by its translation, one song after the other.
Stanzas are separated by empty paragraphs. Which side is Italian is decided by the words, never by position.
"""
import re
import zipfile
from collections import Counter
from dataclasses import dataclass, field
from xml.etree import ElementTree as ET

W = '{http://schemas.openxmlformats.org/wordprocessingml/2006/main}'

IT_WORDS = set('il lo la i gli le un una uno di del dello della dei degli delle da dal dalla al allo alla ai agli alle nel nella nei nelle sul sulla '
               'che e è non mi ti si ci vi ma se come per con su tra fra più anche ancora quando dove chi cosa sono sei siamo siete ho hai ha abbiamo '
               'hanno era erano sarà solo tutto tutti niente nessuno questo questa quel quella suo sua miei tuo tua mio mia lui lei noi voi loro '
               'così perché però già ora adesso poi sempre mai nulla'.split())
EN_WORDS = set('the a an of to and in is it you that was for on are with as i his he she her they at be this have from or by one had not but what '
               'all were when we there can an your which their if do will each about how up out them then she many some so these would other into has '
               'more two like him see time could no make than first been its who now people my made over did down only way find use may water long '
               'little very after words called just where most know get through back much before go good new write our me man too any day same right '
               'look think also around another came come work three must because does part even place well such here take why help put different away '
               'again off went old number great tell men say small every found still between name should home big give air line set own under read last '
               'never us left end along while might next sound below saw something thought both few those always looked show large often together asked '
               'house don world going want school important until form food keep children feet land side without boy once animals life enough took '
               'sometimes four head above kind began almost live page got earth need far hand high year mother light country father let night picture '
               'being study second soon story since white ever paper hard near sentence better best across during today however sure knew try told '
               'young sun thing whole hear example heard several change answer room sea against top turned learn point city play toward five using '
               'himself usually'.split())


@dataclass
class Para:
    text: str = ''
    size: int = 0          # half points of the biggest run (0 = style default)
    bold: bool = False
    italic: bool = False
    comments: list = field(default_factory=list)   # [(comment id, anchored text)] of the comments that start in this paragraph


@dataclass
class Song:
    title: str
    stanzas: list          # list of stanzas, each a list of (line text, [comment ids])
    lang: str = ''         # 'en' / 'it' / '?'
    title_comments: list = field(default_factory=list)   # [(comment id, anchored text)] on the title

    def lines(self):
        return [l for s in self.stanzas for l in s]


def clean(text):
    return re.sub(r'\s+', ' ', text.replace(' ', ' ').replace('​', '')).strip()


def language(texts):
    words = re.findall(r"[a-zàèéìòù']+", ' '.join(texts).lower())
    it = sum(w in IT_WORDS for w in words)
    en = sum(w in EN_WORDS for w in words)
    if it == en:
        return '?'
    return 'it' if it > en else 'en'


class Doc:
    def __init__(self, path):
        z = zipfile.ZipFile(path)
        self.root = ET.fromstring(z.read('word/document.xml'))
        self.comments = {}
        if 'word/comments.xml' in z.namelist():
            for c in ET.fromstring(z.read('word/comments.xml')).findall(W + 'comment'):
                text = '\n'.join(clean(''.join(t.text or '' for t in p.iter(W + 't'))) for p in c.findall(W + 'p'))
                self.comments[c.get(W + 'id')] = (c.get(W + 'author') or '', text.strip())
        self._open = {}   # comment id -> anchored text so far
        self._started = {}  # comment id -> the Para it started in

    def para(self, p):
        out = Para()
        sizes = []
        parts = []

        def walk(e):
            for ch in e:
                tag = ch.tag
                if tag == W + 'commentRangeStart':
                    cid = ch.get(W + 'id')
                    self._open[cid] = ''
                    self._started[cid] = out
                elif tag == W + 'commentRangeEnd':
                    cid = ch.get(W + 'id')
                    owner = self._started.pop(cid, None)
                    anchor = self._open.pop(cid, '')
                    if owner is not None:
                        owner.comments.append((cid, clean(anchor)))
                elif tag == W + 't':
                    parts.append(ch.text or '')
                    for k in self._open:
                        self._open[k] += ch.text or ''
                elif tag == W + 'rPr':
                    pass
                else:
                    if tag == W + 'r':
                        rp = ch.find(W + 'rPr')
                        if rp is not None and ''.join(t.text or '' for t in ch.iter(W + 't')).strip():
                            b = rp.find(W + 'b')
                            if b is not None and b.get(W + 'val') not in ('0', 'false'):
                                out.bold = True
                            i = rp.find(W + 'i')
                            if i is not None and i.get(W + 'val') not in ('0', 'false'):
                                out.italic = True
                            sz = rp.find(W + 'sz')
                            if sz is not None:
                                sizes.append(int(sz.get(W + 'val')))
                    walk(ch)

        walk(p)
        out.text = clean(''.join(parts))
        out.size = max(sizes) if sizes else 0
        return out

    def body(self):
        """Top-level items in order: ('p', Para) or ('tbl', [[cell paragraphs]...])."""
        items = []
        for ch in self.root.find(W + 'body'):
            if ch.tag == W + 'p':
                items.append(('p', self.para(ch)))
            elif ch.tag == W + 'tbl':
                rows = []
                for tr in ch.findall(W + 'tr'):
                    rows.append([[self.para(p) for p in tc.findall(W + 'p')] for tc in tr.findall(W + 'tc')])
                items.append(('tbl', rows))
        return items


def stanzas_of(paras):
    """Paragraphs -> stanzas of (text, comment ids); empty paragraphs separate stanzas."""
    out, cur = [], []
    for p in paras:
        if not p.text:
            if cur:
                out.append(cur)
                cur = []
            continue
        cur.append((p.text, [c[0] for c in p.comments], [c[1] for c in p.comments]))
    if cur:
        out.append(cur)
    return out


def from_tables(items):
    songs = []
    for kind, v in items:
        if kind != 'tbl':
            continue
        # One row per song, two cells. A second row (a few lines) continues the song.
        cols = [[], []]
        for row in v:
            if len(row) != 2:
                continue
            for k in (0, 1):
                if cols[k] and row[k]:
                    cols[k].append(Para())   # row boundary = stanza break
                cols[k] += row[k]
        if not cols[0] and not cols[1]:
            continue
        pair = []
        for c in cols:
            paras = [p for p in c]
            while paras and not paras[0].text:
                paras.pop(0)
            title = paras[0].text if paras else ''
            pair.append(Song(title, stanzas_of(paras[1:]), language([p.text for p in paras[1:]]), title_comments=list(paras[0].comments) if paras else []))
        songs += pair
    return songs


def from_blocks(items):
    paras = [v for k, v in items if k == 'p']
    sizes = Counter(p.size for p in paras if p.text)
    body = sizes.most_common(1)[0][0] if sizes else 0
    songs, cur_title, cur, cur_comments = [], None, [], []

    def flush():
        if cur_title is not None:
            songs.append(Song(cur_title, stanzas_of(cur), language([p.text for p in cur]), title_comments=cur_comments))

    for p in paras:
        if p.text and p.size > body and len(p.text) < 90:
            flush()
            cur_title, cur, cur_comments = p.text, [], list(p.comments)
        elif cur_title is not None:
            cur.append(p)
    flush()
    return songs


def read(path):
    """-> (layout, [(original Song, translation Song)], doc). Pairs the n-th original with the n-th translation."""
    doc = Doc(path)
    items = doc.body()
    tables = [i for i in items if i[0] == 'tbl' and any(len(r) == 2 for r in i[1])]
    songs = from_tables(items) if len(tables) >= 3 else from_blocks(items)
    layout = 'table' if len(tables) >= 3 else 'blocks'
    originals = [s for s in songs if s.lang == 'en']
    italians = [s for s in songs if s.lang == 'it']
    unknown = [s for s in songs if s.lang == '?']
    if layout == 'table':
        # A table gives both sides at once (original first, then translation, whichever language each is).
        pairs = []
        for i in range(0, len(songs) - 1, 2):
            a, b = songs[i], songs[i + 1]
            if a.lang == 'it' and b.lang != 'it':
                a, b = b, a
            pairs.append((a, b))
        return layout, pairs, doc, unknown
    pairs = list(zip(originals, italians))
    return layout, pairs, doc, unknown + originals[len(italians):] + italians[len(originals):]


if __name__ == '__main__':
    import sys
    for path in sys.argv[1:]:
        layout, pairs, doc, loose = read(path)
        print(f'== {path.split("/")[-1]}  layout={layout} songs={len(pairs)} loose={len(loose)} comments={len(doc.comments)}')
        for a, b in pairs:
            na, nb = [len(s.stanzas) for s in (a, b)]
            la, lb = [len(s.lines()) for s in (a, b)]
            flag = '' if (na, la) == (nb, lb) else '  <-- stanzas %d/%d lines %d/%d' % (na, nb, la, lb)
            print(f'   {a.title[:34]:34} | {b.title[:34]:34} stanzas {na}/{nb} lines {la}/{lb}{flag}')
        for s in loose:
            print(f'   LOOSE {s.lang} {s.title[:60]!r} lines {len(s.lines())}')
