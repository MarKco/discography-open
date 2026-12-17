# Lyrics scripts

Python helpers used while building the lyrics. **None of them changes the catalog**: they read the bundled
lyrics and the importer's caches (`tools/cache/`, git-ignored) and write reports to `tools/cache/lyrics/`. Run from anywhere with
`python3 tools/lyrics-scripts/<name>.py` (Python 3, standard library only). The ones that ask a site use one request a second and share the
importer's caches, so a repeated run is free.

| Script | What it does |
|---|---|
| `stats.py` | Match rate of the cached LRCLIB answers with the strict rule (found / synced / plain / instrumental / dubious / none). A Python twin of `LyricsMatch`: keep them in step. Also the library the next two use. |
| `report.py` | Same, with the distribution of the length differences of the dubious ones, releases with at least one text, a sample of what was not found. Writes `report-dubious.txt` and `report-none.txt`. |
| `report2.py` | `report-dubious.txt` for people: for each dubious track the LRCLIB text that would be used (id, album, length), the difference in seconds and %, whether the album agrees, where the synced text ends, and a verdict (PLAUSIBILE / DA VALUTARE / PROBABILE ALTRA VERSIONE). Used to choose the 12 s tolerance. |
| `toptesti_coverage.py` | How many of the tracks still without text toptesti.it could give (artists found, titles matching exactly or after cleaning). Measures before building a step; the Kotlin step is `lyrics-toptesti`. |
| `crosscheck.py` | Compares the bundled texts with toptesti.it and rockit.it where they have the same song: every text flagged "another version" and a random sample of 150 strict LRCLIB texts (error-rate estimate). Similarity = shared words; ≥ 0.5 the same text, < 0.3 a different one (a lower bar than 0.75 because two transcriptions of one song differ in spelling). Writes `crosscheck-report.txt` (disagreements side by side) and `crosscheck-rows.json`. Never edits anything: the person decides. |
| `suspects.py` | Texts that look wrong without any network (empty, a title instead of words, a list of musicians, a script the title doesn't have). Its output is what went into `tools/lyrics-overrides.json`. |

