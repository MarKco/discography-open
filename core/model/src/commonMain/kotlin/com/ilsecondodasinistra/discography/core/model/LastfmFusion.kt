package com.ilsecondodasinistra.discography.core.model

/**
 * The streaming history in the shape the listening statistics take: [listens] (owned records and albums only streamed), [streamOnly] = a summary for each album not in the
 * collection (a key starting with [LastfmFusion.KEY_PREFIX], a negative release id, the Last.fm picture as its cover) and the [mainArtists] they add.
 */
class StreamFusion(
    val listens: List<Listen>,
    val streamOnly: List<RecordSummary>,
    val mainArtists: Map<String, List<ArtistRef>>,
) {
    companion object {
        val Empty = StreamFusion(emptyList(), emptyList(), emptyMap())
    }
}

/** Puts the streaming listens next to those of the turntable. Pure. */
object LastfmFusion {
    /** The key of an album only streamed: it opens no record of the collection. */
    const val KEY_PREFIX = "lastfm:"

    fun isStreamKey(key: String): Boolean = key.startsWith(KEY_PREFIX)

    /** A release id that can't be a Discogs one (they are positive) and is the same every time for the same album. */
    fun streamReleaseId(albumKey: String): Long {
        var hash = -0x340d631b7bdddcdbL // FNV-1a offset basis
        for (c in albumKey) hash = (hash xor c.code.toLong()) * 0x100000001b3L
        return -((hash ushr 24) + 1)
    }

    /**
     * Only sessions that count as an album listened to (weight above zero) become listens: a song heard on its own is listening time ([LastfmData]) but no record was put on.
     * [mainArtists] (record key → artists of the collection) lets an artist streamed and owned be one person in the rankings.
     */
    fun build(data: LastfmData, collection: List<RecordSummary>, mainArtists: Map<String, List<ArtistRef>>): StreamFusion {
        val keyOf = HashMap<Long, String>()
        for (r in collection) keyOf.putIfAbsent(r.releaseId, r.key)
        val artistByName = HashMap<String, ArtistRef>()
        for ((_, artists) in mainArtists) for (a in artists) if (a.id != 0L) artistByName.putIfAbsent(LastfmNames.artistKey(a.name), a)
        val summaries = LinkedHashMap<Long, RecordSummary>()
        val artists = HashMap<String, List<ArtistRef>>()
        val listens = ArrayList<Listen>()
        for (s in data.listens) {
            if (!s.hasAlbum || s.weight <= 0f) continue
            val releaseId: Long
            val instanceKey: String
            if (s.releaseId != null) {
                releaseId = s.releaseId
                instanceKey = keyOf[releaseId] ?: continue
            } else {
                releaseId = streamReleaseId(s.albumKey)
                instanceKey = KEY_PREFIX + s.albumKey
                summaries.getOrPut(releaseId) {
                    artistByName[LastfmNames.artistKey(s.artist)]?.let { artists[instanceKey] = listOf(it) }
                    summary(instanceKey, releaseId, s)
                }
            }
            val started = s.startedAt * 1000
            val length = s.seconds * 1000
            listens += Listen(
                id = -(listens.size + 1L), releaseId = releaseId, instanceKey = instanceKey, startedAt = started, endedAt = started + length,
                listenedMs = length, durationMs = length, weight = s.weight, manual = false, streamed = true,
            )
        }
        return StreamFusion(listens, summaries.values.toList(), artists)
    }

    private fun summary(key: String, releaseId: Long, s: StreamListen) = RecordSummary(
        key = key, releaseId = releaseId, title = s.album, artist = s.artist, year = null, originalYear = null, label = "", catalogNumber = "",
        formatDisplay = "", formatCategory = FormatCategory.SingleLp, discCount = 1, rating = null, folder = "", genres = emptyList(), styles = emptyList(),
        dateAdded = "", cover = s.cover?.let { RecordImage(path = it, thumbPath = it, width = 174, height = 174) }, searchText = "",
    )
}
