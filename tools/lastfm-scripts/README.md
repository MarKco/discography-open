# Last.fm scripts

`fetch_scrobbles.py` downloads the whole scrobble history of a user to a JSON-lines file (`[uts, artist, album, track, albumMbid]` per line), only for experiments:
the app does the same by itself (`core:data/lastfm`).

    python3 -I tools/lastfm-scripts/fetch_scrobbles.py tools/lastfm.key <user> out.jsonl

`LASTFM_JSONL=out.jsonl ./gradlew :core:data:jvmTest --tests '*LastfmRealDataTest*' -i` measures the matcher on that file (skipped without the variable).
