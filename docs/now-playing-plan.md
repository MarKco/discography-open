# Piano — "Metti su il disco": diario ascolti, statistiche, widget

## Context
App offline della collezione LP. Si vuole tracciare (senza audio) quali dischi si ascoltano: "Metti su" da dettaglio/lista/Random, disco che gira al posto della copertina per la durata del disco, notifica persistente con "Interrompi ascolto", storico locale (intero ≥ ½ durata, mezzo > 1ª traccia, sotto soglia scartato), statistiche in disco/artista/schermata dedicata, 6 nuovi widget + curiosità, export/import `.discography`, Android Auto Backup. Branch `feature/now-playing` da `main`, commit per step.

## Decisioni prese (Q&A)
- Durate mancanti: stima automatica. Live Update (API 36+) + fallback ongoing, nessun foreground service, nessuna pausa.
- Ascolti **per release** (`releaseId`), copie condividono storico. Sotto soglia scartati. Storico modificabile nel dettaglio (elimina + "Segna come ascoltato…").
- Grafici: Compose Canvas custom. Grafico disco solo con ≥3 ascolti in ≥2 mesi.
- Cambio disco: nuovo "Metti su" chiude il precedente (conteggio per soglie), senza conferma. Fine naturale: conta intero, notifica sparisce.
- Permesso notifiche chiesto al primo "Metti su"; toggle in Impostazioni (on di default).
- Import: dialog riepilogo + Unisci/Sostituisci. Impostazioni da icona ingranaggio nell'header lista.

## Architettura
### Dati — `:core:database` + `:core:data`
- Nuovo `ListeningDatabase` (`listening.db`, v1, `exportSchema`, **senza** fallback distruttivo, journal TRUNCATE per backup consistente) separato da `discography.db` (resta cache distruttiva). DAO `ListenDao`.
- `ListenEntity(id, releaseId, instanceKey /*copia messa su, informativo*/, startedAt, endedAt, listenedMs, durationMs, weight: Float /*1 o 0.5*/, source: NowPlaying|Manual)`; indice unico `(releaseId, startedAt)` per dedup import. Nessuna FK (catalogo reseedabile).
- `RecordDuration` (core:data, testato): parse `m:ss`/`h:mm:ss`; solo `TrackType.Track` (no doppio conteggio Index/sub_tracks); tracce mancanti = media note; nessuna nota = default per formato (LP×qty 40', 10" 25', 12" singolo 15', 7" 8'); 1ª traccia ignota = totale/numero tracce. `ListenWeight.of(listened, duration, firstTrack)`.
- `ListeningRepository`: observe per release/artista/globale, add manual, delete, aggregazioni (per periodo, decade, etichetta, genere, formato, artista, cartella; top; serie; heatmap) calcolate in memoria join con `observeSummaries` (come `RecordQuery`).
- `NowPlayingController` (@Singleton): stato `(releaseId, instanceKey, startedAt, durationMs, firstTrackMs)` in DataStore dedicato `now_playing`; `play(record)` chiude eventuale corrente, `stop()`, `finishIfElapsed()` (anche all'avvio app/widget). Notifica cambi a `Set<NowPlayingListener>` (Hilt multibinding) → niente dipendenze core→feature.
- Preferenza `listening_notification_enabled` in `UserPreferencesRepository`.
- `ListeningBackup` (kotlinx.serialization): `{format:"discography-listens", version:1, exportedAt, listens:[{releaseId, instanceKey, artist, title, startedAt, endedAt, listenedMs, durationMs, weight, source}]}`; parse con validazione + riepilogo; merge (dedup) / replace in transazione.

### Notifiche — nuovo `:core:notifications`
- Canale "In ascolto". API 36+: `Notification.ProgressStyle` + `setRequestPromotedOngoing(true)` (permesso `POST_PROMOTED_NOTIFICATIONS`), copertina come large icon (bitmap da assets), countdown `setUsesChronometer`+`setChronometerCountDown`. <36: ongoing con progress + countdown. Azione "Interrompi ascolto", tap → `discography://record/<key>`.
- Fine: `AlarmManager.setAndAllowWhileIdle` → `NowPlayingReceiver` (ACTION_FINISH/ACTION_STOP) → controller via EntryPoint. Implementa `NowPlayingListener`.

### UI condivisa — `:core:ui` / `:core:designsystem`
- `VinylDisc`: rotazione guidata da `Animatable` (avvio/arresto morbidi, 33⅓ giri = 1.8 s).
- `PlayingCover(record, nowPlaying, ...)`: disco che esce dalla busta, copertina sfuma, disco con copertina in etichetta gira, anello avanzamento (accento `rememberCoverColors`); mantiene `sharedCover(key)`. Anello in griglia/card/cover flow e dettaglio; compatto solo disco 52dp.
- `LocalNowPlaying` (stato + azioni `play/stop/addManual`) fornito da `DiscographyApp` tramite un VM app-level → liste/dettaglio/Random senza toccare ogni VM per lo stato.
- Grafici `core/ui/charts`: `ColumnChart` (tempo), `HorizontalBars`, `CalendarHeatmap`, `Sparkline`; stile Fraunces/M3, tap su barra.
- `RecordDetailContent`: nuovo slot `listening: LazyListScope.() -> Unit` dopo "copy"; `CoverWithVinyl` usa `PlayingCover`.
- `ListeningCard` (core:ui): "12 ascolti · ultimo 12 set" sotto titolo; grafico mensile se soglia; elenco ascolti con elimina; "Segna come ascoltato…" (DatePicker + intero/mezzo).

### Feature
- Detail (`feature/detail/DetailScreen.kt`): ExtendedFAB BottomEnd stile Random: "Metti su" / "Interrompi · −23:10". `DetailViewModel` + `ListeningRepository` per la card.
- Collection (`RecordsView.kt`): `combinedClickable` su tutte le viste (Card: da `Surface(onClick)` a `Surface`+`combinedClickable`), haptic, `DropdownMenu` (Metti su/Interrompi, Segna come ascoltato…); `PlayingCover` nelle 4 viste. Icona ingranaggio in `CollectionScreen` header → `SettingsKey`.
- Random (`RandomScreen.kt`): FAB secondario "Metti su" sopra "Un altro"; disco gira nel contenuto.
- Artist (`ArtistScreen.kt`): dopo conteggio dischi riga KPI (ascolti · ore · ultimo), grafico mensile se dati, top 3 dischi (artista principale; crediti come numero a parte).
- Nuovo `:feature:settings` (`SettingsKey`): toggle notifica (stato permesso, link a impostazioni sistema), "Statistiche di ascolto", Esporta (`CreateDocument`, `ascolti-AAAA-MM-GG.discography`), Importa (`OpenDocument */*` → dialog riepilogo Unisci/Sostituisci), nota backup.
- Nuovo `:feature:listeningstats` (`ListeningStatsKey`): KPI (ascolti, ore, dischi diversi, serie), grafico configurabile con chip Misura (ascolti/ore) × Raggruppa (sett/mese/anno, decade, etichetta, genere, formato, artista, cartella) × Periodo (30gg, anno, sempre); top dischi/artisti; heatmap; tap barra → elenco dischi → DetailKey.
- Navigazione: nuove entry in `app/navigation/DiscographyApp.kt`.

### Widget — `:feature:widget` (Glance, Box-chart come `StatsWidget`)
- Nuovi: `mostplayed` (più ascoltati), `trend` (andamento, colonne per mese/settimana), `nowplaying` (disco/copertina, tempo rimanente, stop; a riposo "Metti su" ultimo/a caso — ActionCallback no-arg), `forgotten` (mai/da più tempo non ascoltati), `heatmap` (settimane × 7, Row ≤10 figli, + serie), `year` (Il tuo anno in vinile). Receiver + `res/xml/widget_*_info.xml` + preview screenshot reali.
- `WidgetEntryPoint` + `listeningRepository()`; `WidgetNowPlayingListener` (IntoSet) aggiorna nowplaying e widget ascolti a ogni cambio.
- `StatsData.curiosities`: + disco più ascoltato, ore totali, artista più ascoltato, decade più ascoltata, serie più lunga, % collezione ascoltata, disco mai ascoltato da più tempo in collezione (solo se dati).
- `Anniversaries`: nuovi tipi `Listened` ("Un anno fa oggi mettevi su X") e `FirstListen`, mischiati a uscite/arrivi.

### Backup Android
- `backup_rules.xml` + `data_extraction_rules.xml` (cloud + device-transfer): include `database/listening.db`, DataStore impostazioni; **escludi** `discography.db*`, `datastore/discography.preferences_pb` (contiene `seeded_catalog`: se ripristinato senza DB il catalogo non verrebbe reseedato) → sposto le prefs utente (vista, ordine, notifica) in un DataStore `settings` incluso; escludi `now_playing` e SharedPreferences widget griglia (id widget diversi sul nuovo telefono).
- Nota: il ripristino richiede stessa firma (debug key della stessa macchina).

## Fasi
Ogni fase è usabile da sola. Si lavora su `feature/now-playing`; a fine fase, verificata (debug + release R8),
merge su `main`. Una fase per sessione, commit per step.

### Fase 1 — Fondamenta + "Metti su" ✅ (su `main`)
1. `ListeningDatabase` + entity/DAO; `RecordDuration` + `ListenWeight` + test.
2. `ListeningRepository`, `NowPlayingController`, DataStore `settings`, regole backup.
3. `:core:notifications` (Live Update, receiver, allarmi, permesso).
4. VinylDisc animato, `LocalNowPlaying`, copertina→disco nel dettaglio, FAB Detail/Random.

Verificato in Fase 2: fine naturale in background (allarme), scrittura ascolti, build release.

### Fase 2 — Uso quotidiano ✅ (su `main`)
5. Lista: long-press menu (Metti su/Interrompi, Segna come ascoltato…) + disco che gira nelle 4 viste.
6. Grafici Canvas base (`core/ui/charts`) + `ListeningCard` nel dettaglio: contatore, grafico mensile
   (≥3 ascolti in ≥2 mesi), elenco con elimina, aggiunta manuale.
- Fatto anche: disco che gira centrato orizzontalmente nel dettaglio (verticale).
- Scelte: "Segna come ascoltato" = un tap, intero, adesso (correggibile dallo storico); storico ultimi 5 +
  "Mostra tutti", elimina con undo, tap riga → sheet data/ora/intero-mezzo; grafico scrollabile dal primo
  ascolto, aperto sul mese corrente; contatore sotto anno/etichetta (tap → sezione Ascolti).
- Storico per release esposto app-wide da `LocalNowPlaying.actions` (`listens/update/delete/restore`).

### Fase 3 — Dati al sicuro ✅ (su `main`)
7. `:feature:settings` (ingranaggio nell'header lista): toggle notifica + stato permesso.
8. Export/import `.discography` (dialog riepilogo, Unisci/Sostituisci) + test roundtrip/dedup.
- Fatto: `:feature:settings` (sezioni Ascolto, I tuoi dati, Informazioni; stile come le altre pagine);
  Esporta su file (SAF) + Condividi (FileProvider `${applicationId}.exports`); Importa dal selettore o
  aprendo un file da fuori (intent filter VIEW octet-stream/json/`*.discography` → `SettingsKey(importUri)`).
  File = ascolti + impostazioni; Unisci = solo ascolti senza duplicati; Sostituisci = storico + impostazioni.
  Ascolti di dischi non in collezione importati comunque.
- Verificato: export → `pm clear` → import (unisci, dedup, sostituisci), apertura da app File, backup
  `bmgr backupnow` con LocalTransport (~36 KB, catalogo escluso) → `pm clear` → `bmgr restore 1 <pkg>` →
  catalogo reseedato + ascolti presenti; release (impostazioni, condividi, import).

### Fase 4 — Statistiche ✅ (su `main`)
9. Artista: riga KPI, grafico mensile, top 3 dischi.
10. `:feature:listeningstats`: KPI, grafico configurabile (misura × raggruppa × periodo), top, heatmap,
    tap barra → elenco dischi. Voce "Statistiche di ascolto" nelle impostazioni.
- Scelte: tempo = colonne scrollabili, categorie = barre (prime 10 + "Mostra tutte"); multi-genere/artista
  conta in ciascuno; periodi 30 giorni / 12 mesi / sempre; ore = tempo ascoltato (manuali = durata stimata);
  tap colonna/barra/giorno → bottom sheet dischi (solo ascolti di quel gruppo) → dettaglio; heatmap 53
  settimane indipendente dal periodo; KPI: ascolti, ore, dischi diversi (% collezione), serie (attuale · record).
- Calcolo: `ListeningStats` (core:model, puro, testato). Accesso: Impostazioni → "Statistiche di ascolto".
- Verificato: debug + release (artista, statistiche, sheet, raggruppamento genere).

### Fase 5 — Widget ✅ (su `main`)
11. `nowplaying`, `mostplayed`, `trend`, `forgotten`, `heatmap`, `year` (uno per commit, preview reali).
12. Curiosità ascolti nel widget Statistiche; anniversari `Listened`/`FirstListen` in Accadde oggi.
13. Aggiornamento della documentazione (architettura ascolti, widget nuovi).
- Scelte: In ascolto ora a riposo = disco da riscoprire (Metti su / Un altro); I più ascoltati = copertine,
  tap sul titolo cambia periodo; Dimenticati = mai ascoltati poi da più tempo, cambia ogni giorno + "Altri";
  Andamento = 12 mesi; Anno = anno solare (anno precedente se < 5 ascolti); tap copertine → disco, resto →
  Statistiche (`discography://stats`). Anteprime = screenshot con dati demo (solo debug).
- Verificato: debug + release (azioni Metti su / Un altro / Interrompi, stati vuoti), test anniversari.

## Verifica
- `./gradlew :core:data:testDebugUnitTest` (durata/soglie, aggregazioni, roundtrip export/import, dedup) + `:feature:widget` test anniversari.
- `./gradlew :app:installDebug` su emulator-5554 (API 37): Metti su da dettaglio/lista/Random, animazione, cambio disco, Interrompi da notifica (Live Update chip), fine naturale (durata breve via debug), storico/aggiunta manuale, artista, statistiche, export→`pm clear`→import (unisci/sostituisci).
- Backup: `adb shell bmgr backupnow <pkg>`, `pm clear`/reinstall, `bmgr restore` → ascolti presenti, catalogo reseedato.
- Widget dal picker del launcher; release build (`:app:assembleRelease`) per receiver, ActionCallback, NavKey nuovi.
