package com.ilsecondodasinistra.discography.core.data.songtexts

import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.catalog.SourceSong
import com.ilsecondodasinistra.discography.core.catalog.TrackTranslationDto
import com.ilsecondodasinistra.discography.core.catalog.TranslationPlacer
import com.ilsecondodasinistra.discography.core.catalog.TranslationVersionDto
import com.ilsecondodasinistra.discography.core.data.BookTranslations
import com.ilsecondodasinistra.discography.core.model.SongLyrics

/** A translation of a song found by a source: [label] names it in the selector; [partial] = it quotes only some verses (books); [onlyIfAlone] = used only when nothing else translates the track. */
internal class FoundTranslation(val label: String, val song: SourceSong, val partial: Boolean = false, val onlyIfAlone: Boolean = false)

/** Where translations come from: the bundled books (offline) and, as they are ported, the translation sites. null = the source could not answer now (ask again later). */
internal interface TranslationSource {
    /** True = only asked for a track nothing else translated (it has no original text of its own). */
    val onlyWhenAlone: Boolean get() = false
    suspend fun find(track: AskedTrack, artists: List<String>): List<FoundTranslation>?
}

internal class BooksSource(private val books: BookTranslations) : TranslationSource {
    override suspend fun find(track: AskedTrack, artists: List<String>): List<FoundTranslation>? =
        artists.distinct().flatMap { books.find(it, track.title) }.distinctBy { it.label }.map { FoundTranslation(it.label, it.song, partial = true) }
}

/**
 * Finds the Italian translations of the tracks of a record added from the app and lays them over the lyrics the app shows (the same placement and gate the
 * importer uses for the catalog, see [TranslationPlacer]). The result is a `translations/<releaseId>.json` content: position → translation.
 */
internal class TranslationFinder(books: BookTranslations, private val http: SongTextsHttp = SongTextsHttp(), private val log: TranslationLog? = null) {
    private val sources: List<Pair<String, TranslationSource>> = listOf(
        "Libri" to BooksSource(books),
        "Infinititesti" to InfinititestiSource(http),
        "Tradurrecanzoni" to WpSearchSource(http, "Tradurrecanzoni", "https://www.tradurrecanzoni.it", titleOf = tradurreTitle, read = ::readTradurreCanzoni),
        "Testi Rock" to WpSearchSource(http, "Testi Rock", "https://testirock.altervista.org", titleOf = testRockTitle, read = ::readTestiRock),
        "Canzoni Metal" to WpSearchSource(http, "Canzoni Metal", "https://canzonimetal.altervista.org", titleOf = canzoniMetalTitle, read = ::readCanzoniMetal),
        "MBMusic" to WpSearchSource(http, "MBMusic", "https://www.mbmusic.it", titleOf = mbMusicTitle, read = ::readMbMusic),
        "Idioteque" to IdiotequeSource(http),
        "Neil Young Tradotto" to NeilYoungSource(http),
        "La Corte dei Miracoli" to PinkFloydSource(http),
        "U2place" to U2PlaceSource(http),
        "Pearl Jam Online" to PearlJamOnlineSource(http),
        "Antiwarsongs" to AntiwarsongsSource(http),
        "Testimania" to TestimaniaSource(http),
        "David Bowie Italia" to WpSearchSource(http, "David Bowie Italia", "https://www.davidbowieitalia.it", onlyArtist = "David Bowie", titleOf = bowieTitle, read = ::readBowie),
    )

    /** null = a source could not answer (try again later); an empty map = nothing found. Every outcome goes to the [log]. */
    suspend fun find(record: RecordDto, lyrics: Map<String, SongLyrics>): Map<String, TrackTranslationDto>? {
        val artists = record.artists.map { it.name }
        val what = "${record.title} – ${artists.joinToString(", ")}"
        val entries = ArrayList<TranslationLogEntry>()
        fun note(kind: TranslationLogKind, track: String = "", source: String = "", detail: String = "") {
            entries += TranslationLogEntry(System.currentTimeMillis(), kind, what, track, source, detail)
        }
        val out = LinkedHashMap<String, TrackTranslationDto>()
        var complete = true
        run {
            for (track in askedTracks(record)) {
                val shown = "${track.position} ${track.title}"
                val lines = lyrics[track.position]?.takeUnless { it.instrumental }?.lines?.map { it.text }
                val versions = ArrayList<TranslationVersionDto>()
                var original: String? = null
                for ((name, source) in sources) {
                    if (source.onlyWhenAlone && versions.isNotEmpty()) continue
                    http.lastProblem = ""
                    val found = source.find(track, (artists + track.artist).distinct())
                    if (found == null) {
                        note(TranslationLogKind.Failed, shown, name, http.lastProblem.ifBlank { "nessuna risposta" })
                        complete = false
                        return@run
                    }
                    for (f in found) {
                        if (versions.any { it.label == f.label }) continue
                        val placement = TranslationPlacer.place(f.song, lines, allowReplace = false, label = f.label)
                        if (placement == null) {
                            note(TranslationLogKind.Rejected, shown, name, "${f.label}: non si lega al testo")
                            continue
                        }
                        val tier = TranslationPlacer.tier(placement, f.partial)
                        if (tier == null) {
                            note(TranslationLogKind.Rejected, shown, name, "${f.label}: righe scoperte ${placement.uncovered}, non collocate ${placement.unplaced}")
                            continue
                        }
                        versions += placement.version.copy(approximate = tier == TranslationPlacer.Tier.Approximate)
                        if (placement.original != null) original = placement.original
                        note(TranslationLogKind.Placed, shown, name, if (tier == TranslationPlacer.Tier.Approximate) "${f.label} (approssimativa)" else f.label)
                    }
                }
                if (versions.isNotEmpty()) out[track.position] = TrackTranslationDto(original, versions)
            }
        }
        note(TranslationLogKind.Summary, detail = if (complete) "${out.size} brani tradotti" else "interrotto: riproverà al prossimo avvio (${out.size} brani finora)")
        log?.add(entries)
        return if (complete) out else null
    }
}
