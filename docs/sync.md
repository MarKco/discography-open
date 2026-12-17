# Sincronizzazione con una cartella (Syncthing o simili)

Stesso metodo di Scodella/ProPortion: una cartella condivisa (SAF `OpenDocumentTree`, permesso persistente), ogni dispositivo scrive
**solo i propri file** e legge quelli degli altri, quindi nessun file ha due scrittori e Syncthing, di norma, non crea `.sync-conflict`
(può succedere comunque, per esempio con lo stesso `deviceId` su due dispositivi dopo un restore o un clone: vedi "Conflitti").
Solo dispositivi dello stesso utente con la **stessa collezione** (stesso catalogo): le identità dipendono da questo.

## Impostazioni → Sincronizzazione (tutto locale al dispositivo, non sincronizzato né nel `.discography`)
Interruttore (chiede nome del dispositivo, poi la cartella), cartella, nome del dispositivo (finisce nei file e nelle notifiche degli altri),
**Sincronizza all'apertura** + tempo minimo tra due aperture (Sempre / 1 / 5 / 15 min / 1 / 6 h, default 1 min), **Sincronizza dopo ogni modifica**
(5 s dopo, default acceso), **In background** (15 min, 1, 2, 4, 12, 24 h, 2, 5, 10 giorni, default 12 h), "Sincronizza ora" con l'esito dell'ultimo giro,
e le notifiche (quattro interruttori, **tutti spenti di default**). Dati in `SyncSettingsRepository` (DataStore `sync`, non nei backup Android).

## File
- `discography-<deviceId>.json` (records aggiunti/eliminati, acquisti, prezzi, impostazioni) e `discography-<deviceId>.activity.json`
  (ascolti, Wish-listening, quiz): ciò che cambia spesso sta nel file piccolo, un ascolto non riscrive né fa rileggere quello grosso.
- Contenuto: lo stato **completo** del dispositivo (anche ciò che ha ricevuto): `SyncFile{format:"discography-sync", version:1, deviceId, deviceName, entries[]}`,
  `SyncEntry{kind, id, updatedAt, deleted, payload}` (payload = JSON dello stesso tipo del `.discography`: `BackupListen`, `BackupAdded`…).
  Ordinato per kind/id: stato invariato = testo identico = nessuna scrittura. File illeggibili, di altro formato o versione più nuova → saltati e riletti dopo.
- Identità: ascolto `release:start`, Wish-listening `release`, copia (acquisto, disco aggiunto/eliminato) `release|dateAdded` (mai la chiave `<id>-N`, che può slittare),
  quiz `askedAt`, prezzo `release|giorno`, impostazione = nome del campo di `BackupSettings`.
- Le impostazioni sono entità solo se **diverse dal default** (rimetterne una al default = cancellazione = resetta anche gli altri). Restano locali: cartella, nome,
  intervalli, interruttori di sync/notifiche (non sono in `BackupSettings`). Gli acquisti non modificati (`updatedAt` = 0, suggerimenti del catalogo) non viaggiano.
- Immagini dei dischi aggiunti: non viaggiano, il record arriva `imagesPending` e `AddedImagesWork` le riscarica.

## Motore (`core:data/sync`, `SyncEngine`, pure + testato con cartella/store/fonti finti)
Un giro: **leggi e unisci, poi scrivi**. Per ogni entità si confronta l'hash di ora con quello salvato dal giro prima (`sync_state` in `added.db` v10, cache: hash,
`updatedAt`, `deleted`): hash diverso = modifica fatta qui, entità sparita = lapide (mai un vero delete). Unione per (kind,id): vince l'`updatedAt` più recente,
a parità resta il locale. Lapidi più vecchie di un anno eliminate. Primo giro (o cartella cambiata): importa lo storico **in silenzio** e non data nulla (0), così lo
storico non batte mai una cancellazione fatta dopo altrove; un'entità che il motore non tiene (storico quiz tagliato a 100) conta come cancellata qui.
Una `SyncSource` può rimandare un'entità (`apply` restituisce gli id non applicabili: un acquisto di una copia che qui non c'è): resta come mai arrivata, non diventa cancellazione.
Ordine di applicazione: dischi aggiunti, eliminati, acquisti, ascolti, wishlist, quiz, prezzi, impostazioni.
Una modifica è datata con `dirtySince` (quando è avvenuta la prima modifica dopo l'ultimo giro) e non con l'ora del giro periodico.

## Conflitti (`.sync-conflict-`): uniti da soli (2026-11-18)
Non dovrebbero nascere (un solo scrittore per file), ma possono: due dispositivi con lo stesso `deviceId` (cartella dati copiata), un file toccato da Syncthing in un momento sbagliato.
Una copia `discography-<deviceId>[.gruppo].sync-conflict-DATA-ORA-ID.json` è comunque uno **stato completo** nello stesso formato, quindi non serve nessun cambio di formato:
- **Unione**: ogni giro legge (una sola volta) le copie nuove e le offre al motore come un file in più; si unisce per entità come sempre (vince l'`updatedAt` più recente, anche per le lapidi).
  Quello che arriva da una copia non genera notifiche di "modifiche da altri dispositivi". Dopo aver scritto i propri file il dispositivo **archivia** la copia: la rinomina in
  `discography-<id>[.gruppo].resolved-<aaaammgg>-<resto del nome>.json` (resta `.json` perché alcuni provider SAF aggiungono l'estensione a un rinomina che non ce l'ha; non ha più il marchio di
  conflitto, quindi nessuno la legge né la conta; un'app vecchia la ignora). **Chiunque la veda può unirla e archiviarla**: l'unione è idempotente, due dispositivi che lo fanno insieme danno lo stesso risultato.
  Se un elenco non si è potuto aggiornare (`failedKinds`) la copia resta e viene unita di nuovo al giro dopo.
- **Pulizia**: le copie archiviate si cancellano dopo 30 giorni (`SyncFile.RESOLVED_KEEP_DAYS`, dalla data nel nome, senza leggerle). Mai si cancella o si rinomina altro.
- **Non unibili** (illeggibili, di una versione più nuova): restano dove sono, si contano e si segnalano come prima (notifica degli errori, riga di "Sincronizza ora"); la copia si legge una volta
  e poi non più finché non cambia (firma in `SyncMeta.files`), così un giro tranquillo resta tranquillo. Un giro in cui compare una copia nuova non è "NoChange".
- **Id duplicato**: una copia del **proprio** file scritta con un nome di dispositivo che questo non ha mai avuto (`SyncSettingsRepository.knownNames`: nome dato + modello + nomi passati,
  si aggiornano in `setDeviceName`) significa che un altro dispositivo usa lo stesso id: il motore lo segnala (`SyncOutcome.Synced.deviceIdClash`, i dati sono comunque uniti) e `SyncManager` assegna un
  **nuovo `deviceId`** (`regenerateDeviceId`, riscrive i file con il nuovo id; lo stato è completo, non si perde nulla).
- Riga "Sincronizza ora": "N file in conflitto uniti automaticamente" (`SyncLastResult.resolved`) e, se ne restano, "N file in conflitto (Dispositivo: …)". Nessuna notifica per quelli risolti.
- `SyncFolder` ha ora `rename` e `delete` (SAF: `renameDocument`/`deleteDocument` sugli id dell'ultimo `list()`; cartella normale: `File`). Test: `SyncEngineTest` (copia unita e archiviata, vince il più recente,
  lapide in una copia, versione più nuova lasciata e non riletta, elenco non aggiornato = copia tenuta, pulizia dopo 30 giorni, id duplicato) e `DesktopDataTest` su cartella vera. **Non provato su un dispositivo**: rename/delete del SAF.

## Una collezione per cartella (2026-11-18)
- Ogni file porta `collection` = `CollectionId.of(catalogo)` (core:catalog: hash di 8 cifre del disco aggiunto per primo, release + data; stesso valore su Android e desktop per lo stesso catalogo; Android lo memorizza in `state` `collection_id` quando semina o al primo avvio dopo l'aggiornamento).
- Un file di un altro dispositivo con `collection` diverso dalla propria **non viene mai unito** (anche le copie di conflitto restano come sono). Si vede in Impostazioni ("N file di un'altra collezione ignorati: la cartella è quella giusta?"); il nome dei file ignorati resta nell'ultimo risultato finché sono nella cartella.
- Compatibilità: `collection` è opzionale (assente = scritto da una versione che non lo sapeva, **accettato**; formato e `VERSION` invariati, le versioni vecchie ignorano il campo). Alla prima sincronizzazione dopo l'aggiornamento i file propri vengono riscritti una volta con la collezione (`@collection` negli `exportHashes`), poi tutto come prima. Se la collezione non è nota (catalogo non ancora letto) non si rifiuta nulla.
- Limite: se il disco più vecchio del catalogo viene tolto (`remove-releases`) l'id cambia; i dispositivi non ancora aggiornati sono ignorati finché riscrivono i loro file con la versione nuova. Un dispositivo con versione vecchia scrive senza id e resta accettato.

## Impostazioni per dispositivo e "questo dispositivo è uno di quelli?" (2026-11-18)
- **Per dispositivo** (`DeviceSettings.PER_DEVICE`, campi di `BackupSettings`): vista/ordinamento della Lista e vista di Wish-listening, ordine delle schede Home e dei blocchi della scheda disco, schede visibili (Ascolti/Schei/Collezione, raggruppate), riquadri KPI, schede aperte/chiuse, viste e filtri dei grafici (`radarCards`), vibrazione della Scatola, notifica "Metti su" e conto alla rovescia, icona che gira, badge Live, Spotify. In più le scelte di sync del dispositivo (apri/dopo ogni modifica/intervalli/notifiche: chiavi `sync.*`; **non** l'indirizzo della cartella). Restano **condivise**: anno di nascita, nascondi fregature, curiosità sugli orari, Wish-listening attiva, impostazioni del quiz. Un'impostazione nuova è condivisa finché non la si aggiunge a `PER_DEVICE`. Il `.discography` le contiene tutte, come prima.
- **Dove stanno:** nel file piccolo `discography-<id>.device.json` (`SyncFile.settings`, solo i valori diversi dal predefinito; scritto dal motore quando il testo cambia, anche in un giro "quieto", hash `@device` negli `exportHashes`). Nessuno lo unisce né lo legge come dati: serve a chi prende il posto di quel dispositivo o ne copia il layout. Le versioni vecchie lo leggono come file di un altro dispositivo senza voci (innocuo).
- **Voci vecchie:** `SettingsSyncSource` non scrive più queste chiavi e ignora quelle (e le cancellazioni) che mandano versioni vecchie. `SyncSource.retired(id)`: il motore le dimentica **senza tombstone** (al prossimo scrittura escono dai file), così un dispositivo non ancora aggiornato non perde il suo layout.
- **Primo collegamento a una cartella con altri dispositivi** (`SyncPairingDialog`, `SyncManager.otherDevices/adopt/startNew`, solo se questa installazione non ha mai sincronizzato: `SyncSettingsRepository.isPaired`, chi sincronizzava già è "paired"): lista dei dispositivi della stessa collezione (nome, ultima attività) e tre scelte. *"È questo"* (con conferma): prende id e nome, applica il suo `.device.json` (sostituisce le impostazioni per dispositivo, sync incluse) e al primo giro **legge anche i suoi file** (`readOwnFiles`: con un solo dispositivo nella cartella sono l'unica copia di ciò che aveva; ascolti, wishlist, quiz, acquisti, dischi aggiunti tornano). *"Nuovo, da zero"*. *"Nuovo, copia il layout di X"* (le sue impostazioni per dispositivo, non nome/sync/identità). Se due dispositivi finiscono con lo stesso id vale il rilevamento di `docs/sync.md` "Conflitti" (nuovo id a uno dei due).
- Nota Android: `SafSyncFolder.read` elenca la cartella se non ha mai visto quel nome (una istanza nuova non conosce i file: era il bug che faceva ignorare l'associazione).
- Verificato 2026-11-18 sull'emulatore (picker di sistema, cartella con i file del telefono): lista, conferma, id e nome del telefono, ascolti tornati dopo `pm clear`.

## Leggerezza (batteria, velocità)
- `SyncController` **osserva** i database (`UserDataChanges` = tabelle scritte, `InvalidationTracker`; DataStore `settings`) senza leggerli, e segna le liste sporche
  (`SyncSettingsRepository.markDirty`). Il giro legge i dati locali **solo delle liste sporche** (le altre vengono dalla cache); tutto 1 volta al giorno e su "Sincronizza ora".
- Con niente di sporco e nessun file altrui cambiato (nome/dimensione/data) il giro finisce dopo aver **elencato la cartella**: niente DB, merge, scritture, notifiche.
- Un file proprio si riscrive solo se il testo cambia (hash per gruppo); le liste del gruppo non lette si leggono solo se il gruppo va riscritto. Le righe della cache si salvano incrementali.
- Dopo aver applicato roba altrui le tabelle risultano scritte: parte un giro in più (5 s dopo) che non trova nulla e non scrive.
- Quando: apertura app (`MainActivity.onStart`, dopo 1,5 s), 5 s dopo una modifica (debounce), a mano, WorkManager periodico `folder-sync` (`SyncWorker`, senza rete, riallineato a ogni cambio d'impostazione).
  Un giro alla volta (mutex). Il giro a mano gira nello scope dell'app: uscire dalle impostazioni non lo interrompe.

## Notifiche locali (`UpdateNotifier`, un canale e un interruttore per evento, tutte spente di default; il permesso si chiede quando se ne accende una)
1. **Modifiche da altri dispositivi**: una per dispositivo (`Tablet: 5 modifiche`, una riga per tipo) più riepilogo di gruppo. Il primo giro non notifica.
2. **Novità sui dischi** (MusicBrainz/Discogs): a fine di `ArtistOriginWorker` (artisti, date di prima uscita, credits MB, credits "OR") e `AddedImagesWorker` (immagini);
   i `lookUp…` contano solo le **novità vere** (non i "nessun risultato"). Nessun job periodico nuovo: partono come prima (avvio app, dopo un add o un import, a mano).
3. **Prezzi Discogs**: a fine dell'aggiornamento (a mano: foreground service) → dischi cambiati di valore e variazione della collezione (valore di ogni copia al suo grado, prima/dopo).
4. **Errori**: permesso/cartella non più accessibili subito, altri errori dopo 3 giri di fila, una sola notifica per problema (si azzera al primo giro riuscito). Con lo stesso interruttore: **file in conflitto** nella cartella (vedi "Conflitti").

## Test e verifiche
`SyncEngineTest` (22: propagazione, primo giro silenzioso, nessun lavoro se nulla è cambiato, cancellazioni, vince il più recente, datazione, file estranei, apply fallito o rimandato,
cosa la fonte non tiene, lapidi vecchie, file mancante/rinominato, solo la lista sporca, file `activity` separato, copie in conflitto trovate/nominate/non toccate), `SettingsSyncSourceTest`. Migrazione `added.db` v1…v10 su emulatore
(`UserCatalogMigrationTest`). Provato a mano su emulatore: attivazione, scelta cartella, file scritti, giro con il file di un secondo dispositivo finto (ascolto + wishlist arrivati).
Non coperto da test automatici: `SafSyncFolder`, `SyncManager`/`SyncController`, `UpdateNotifier`, UI. Release (R8) controllata sul `mapping.txt`: `SyncWorker` e il suo costruttore restano.
