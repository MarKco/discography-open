# Discography

An offline app to browse your own vinyl collection, exported from [Discogs](https://www.discogs.com), and to live with it:
what is on the turntable, what you listen to, what you paid, who played on what.
It runs on **Android** and on the **desktop** (JVM; used on macOS, Windows and Linux packages are configured but untested) from the same code.

The collection ships **inside the app**: the catalog (JSON) and the covers (WebP) are built on your computer by an importer
and bundled as assets, so browsing needs no login and no network. The network is used only for what you ask for:
adding a release from a Discogs link, refreshing Discogs prices, background lookups on MusicBrainz, lyrics, Last.fm, song recognition.

**The user interface is in Italian.** Code, comments and this document are in English.

This repository is the public copy of a personal project. It comes with a small **sample catalog** (43 real records,
public Discogs/MusicBrainz data, covers drawn by a script, invented purchases) so that it builds and runs out of the box.
To see your own collection you build your own catalog (see below).

## Screenshots

With the sample catalog (the covers are generated) and demo listens.

Phone (dark theme): the collection, "crate digging", a record, listening statistics, spending.

<p>
<img src="docs/screenshots/phone-list.webp" width="160" alt="Collection grid on a phone">
<img src="docs/screenshots/phone-crate.webp" width="160" alt="Crate digging view">
<img src="docs/screenshots/phone-detail.webp" width="160" alt="Record detail">
<img src="docs/screenshots/phone-stats.webp" width="160" alt="Listening statistics">
<img src="docs/screenshots/phone-spending.webp" width="160" alt="Spending">
</p>

Tablet:

<p>
<img src="docs/screenshots/tablet-list.webp" width="410" alt="Collection grid on a tablet">
<img src="docs/screenshots/tablet-detail.webp" width="410" alt="Record detail on a tablet">
<img src="docs/screenshots/tablet-stats.webp" width="410" alt="Listening statistics on a tablet">
</p>

Desktop:

<p>
<img src="docs/screenshots/desktop-list.webp" width="410" alt="Collection on the desktop">
<img src="docs/screenshots/desktop-detail.webp" width="410" alt="Record detail on the desktop">
<img src="docs/screenshots/desktop-stats.webp" width="410" alt="Listening statistics on the desktop">
</p>

## What it does

- **Collection**: grid, card, compact, cover-flow and "crate digging" views; search over artists, titles, tracks and credits;
  sorts and filters (genre, decade, format, nationality of the artists, live recordings, mood…); record detail with tracklist,
  credits (Discogs, MusicBrainz, other editions), gallery, edition data.
- **Listening log**: mark a record as "on the turntable" (there is no audio): listens, streaks, statistics, charts, history,
  "when you listen", trends over time, an Android notification with a live progress chip and home screen widgets.
  Optionally your **Last.fm** history is merged into the statistics.
- **Song recognition**: listen to the room for a few seconds and find which record of your collection is playing.
- **Money** ("Schei"): purchases per copy (shop, date, price), Discogs market value, bargains and rip-offs.
- **Overview** of the whole collection, **artist pages**, **degrees of separation** between musicians, **listening paths**
  from record to record, a **quiz** built on your collection, a **wish-listening** list.
- **Lyrics** (synchronised when available), song notes and Italian translations, downloaded by the importer.
- **Backup** to a `.discography` file and **sync between devices** through a shared folder (Syncthing, Dropbox, Drive…):
  see [`docs/sync.md`](docs/sync.md).

## Requirements

- JDK 22 (the Gradle toolchain; the desktop packaging needs a JDK with `jmods`, e.g. Corretto 22).
- Android SDK (Android Studio or the command line tools) for the Android app; minSdk 31.
- For the importer: `cwebp` (`brew install webp`), Python 3 for the helper scripts.

## Quick start with the sample catalog

```
./gradlew :app:installDebug          # Android, on a device or emulator
./run-desktop.sh                     # desktop, from Gradle
```

The Android application id of this copy is `com.ilsecondodasinistra.discography.open` (`appApplicationId` in `gradle.properties`).

Desktop packaging:

```
./build-desktop-app.sh               # desktopApp/build/compose/binaries/main/app/Discography.app (macOS)
./gradlew :desktopApp:packageDmg     # or packageMsi / packageDeb on their OS
```

The desktop app reads the catalog from `core/data/src/main/assets/catalog` when run from the repository,
else from `$DISCOGRAPHY_CATALOG` or `~/.discography/catalog`. Its data lives in `~/.discography/<collection>/`.

## Keys and tokens (all optional)

They are read at build time from git-ignored files in `tools/` (first non-blank line) or from environment variables, and
**compiled into the app**. An app built with your tokens is for you: don't share the APK or the desktop package.

| File | Variable | Used for | Without it |
|---|---|---|---|
| `tools/discogs.token` | `DISCOGS_TOKEN` | the importer; in the app: adding a release from a Discogs link, market prices | no import, no adding from the app |
| `tools/genius.token` | `GENIUS_TOKEN` | song notes (Genius API) for the importer and for records added in the app | no notes |
| `tools/lastfm.key` | `LASTFM_KEY` | downloading your Last.fm history | no Last.fm cards |

Discogs: *Settings → Developers → Generate new token*. Genius: create an API client and use its access token.
Last.fm: create an API account and use the API key.

## Building your own catalog

1. Export your collection from Discogs (*Collection → Export*) and put the CSV in the project root
   (or, for a public collection, `importer collection <username>` writes the CSV for you).
2. Put your Discogs token in `tools/discogs.token`.
3. Run the importer:

   ```
   ./gradlew :tools:importer:run --args="all <your file.csv>"
   ```

   `all` = `fetch` (Discogs releases, masters and artists, ~1 request a second), `images` and `build`
   (WebP covers and `catalog.json` in `core/data/src/main/assets/catalog`). Answers and images are cached in
   `tools/cache` (git-ignored), so reruns only download what is new. A collection of ~900 records takes about an hour the first time.
4. Optional steps, each resumable and cached (long ones are best run from `./gradlew :tools:importer:installDist` then
   `tools/importer/build/install/importer/bin/importer <step> <csv>`):
   - MusicBrainz: `countries`, `genders`, `originals` (first release dates), `credits` (per-track credits), `live`;
   - Discogs: `market` (prices), `editions` (credits of other editions);
   - lyrics: `lyrics` (LRCLIB) and further sources, `genius-notes`, translations (`tools/translations/`). See the next section first;
   - then `build` again.
5. Build the app.

Hand corrections go in optional JSON files in `tools/` that the importer reads when present:
`shops.json` (your shops, for the purchase notes parser: `[{"name": "My Store", "patterns": ["\\bmy\\s+store\\b"]}]`),
`purchase-overrides.json`, `artist-countries.json`, `artist-genders.json`, `original-dates.json`, `live-overrides.json`, `sleeve-credits.json`.

Purchase data is read from the Discogs collection notes, written in Italian ("Comprato su Discogs, 12€, marzo 2020"),
by a conservative parser (`PurchaseNoteParser`): what it can't read is left for you to fill in the app.

## About lyrics, notes, translations and song recognition

The code that downloads lyrics, song notes and translations reads public APIs (LRCLIB, Genius, MusicBrainz, Discogs) and,
for what they lack, a number of web sites. It reads each site's `robots.txt` first, goes slowly and stops at any challenge;
some of those sites don't allow reuse of their content. **What you download is for your own personal copy: never put it in
a build or repository you share.** The sample catalog contains no lyrics, notes or translations for this reason.

Song recognition (`:lib:shazam`) is a port of the fingerprinting of [SongRec](https://github.com/marin-m/SongRec) (GPLv3)
and talks to an unofficial Shazam endpoint, which may change or stop working at any time.

## Tests

```
./gradlew :core:model:jvmTest :core:catalog:jvmTest :core:data:jvmTest :tools:importer:test
./gradlew :feature:widget:testDebugUnitTest
./gradlew :core:database:connectedAndroidDeviceTest     # database migrations, needs an emulator
```

## Modules

| Module | Content |
|---|---|
| `:app` | Android only: Application, Activity, splash, intents, share and deep links |
| `:desktopApp` | Desktop window, menu, icon, packaging |
| `:shared:app` | The shell both apps run: tabs, Navigation 3 back stack, every shared screen |
| `:core:model` | Pure domain models and statistics |
| `:core:catalog` | Serializable catalog DTOs, Discogs/MusicBrainz parsing and credit merging (shared with the importer) |
| `:core:database` | Room databases (catalog cache, user data, listening log, Last.fm) |
| `:core:data` | Repositories, catalog seeding, search/sort/filters, backup, folder sync, network clients |
| `:core:designsystem` | Theme, typography (Fraunces), vinyl components |
| `:core:ui` | Shared UI: images, cover palette, record detail, charts |
| `:core:notifications` | Android notifications |
| `:feature:*` | One module per screen; `widget` is Android only |
| `:lib:shazam` | Audio fingerprint and recognition client |
| `:tools:importer` | JVM tool that builds the offline catalog |
| `build-logic` | Convention plugins |

Stack: Kotlin Multiplatform (Android + JVM), Compose Multiplatform + Material 3, Koin, Room (KMP), DataStore, Navigation 3,
Coil 3, kotlinx.serialization; Android: Glance widgets, WorkManager.

## Data and licence

Discogs data is released under CC0; MusicBrainz core data under CC0. The covers of the sample catalog are generated, not the real ones.

The code is released under the **GNU General Public License v3.0** (see [`LICENSE`](LICENSE)), as required by the SongRec port it contains.
The Fraunces font is under the SIL Open Font License.
