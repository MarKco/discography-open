# Istruzioni per chi traduce un blocco di note Genius

Input: `tools/cache/notes-it/chunks/c-<n>.json` = lista di `{"id","text"}`. Non toccare altri file, non eseguire script del progetto.

Procedi a sotto-lotti di ~10.000 caratteri di originale: leggi il file con Read (offset/limit), traduci, e per ogni sotto-lotto scrivi con Write
`tools/cache/notes-it/out/c-<n>-<k>.json` (k = 1,2,3…) con la forma `{"<id>": "<traduzione italiana>", ...}`.
JSON valido: virgolette doppie dentro il testo escape `\"`, a capo come `\n`; per le citazioni preferisci «…» e “…”. Traduci TUTTE le note del blocco.

Regole:
- Italiano naturale e scorrevole, fedele al senso, tono da nota/commento musicale; non riassumere, non aggiungere nulla.
- Lascia in originale: titoli di canzoni e album, nomi di band e persone, versi di testo citati dentro la nota. Traduci i nomi comuni.
- Conserva gli URL esattamente com'erano, i paragrafi (`\n\n`) e gli a capo.
- Nessuna nota resta in inglese. Se è già in italiano, ricopiala invariata.
- «#3» → «3° posto»; date e cifre invariate.

Alla fine verifica che i file siano JSON valido e coprano tutti gli id del blocco. Rispondi con una sola riga: quanti id tradotti su quanti.
