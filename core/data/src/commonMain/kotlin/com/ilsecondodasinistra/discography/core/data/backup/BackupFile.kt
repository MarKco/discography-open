package com.ilsecondodasinistra.discography.core.data.backup

import com.ilsecondodasinistra.discography.core.catalog.ArtistDto
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.database.ListenEntity
import com.ilsecondodasinistra.discography.core.data.listening.ListenWeight
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Content of a `.discography` file, as JSON: the listening history, the user settings and (from
 * version 2) the releases added from the app, (from version 3) the catalog ones the user removed and (from version 4) the purchases, shops and Discogs price history and (from version 5) the Wish-listening list and (from version 6) the quiz answers and (from version 7) the corrections to "live" and (from version 8) the listening paths. Images are not in the file: they are downloaded again.
 */
@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val version: Int = VERSION,
    /** ISO-8601 instant. */
    val exportedAt: String,
    val settings: BackupSettings? = null,
    val listens: List<BackupListen> = emptyList(),
    val added: List<BackupAdded> = emptyList(),
    val deleted: List<BackupDeleted> = emptyList(),
    /** Version 4: where, when and for how much each copy was bought. */
    val purchases: List<BackupPurchase> = emptyList(),
    /** Version 4: names of the shops (also the ones without purchases). */
    val shops: List<String> = emptyList(),
    /** Version 4: the Discogs price history. */
    val market: List<BackupMarket> = emptyList(),
    /** Version 5: the Wish-listening list. */
    val wishlist: List<BackupWishlist> = emptyList(),
    /** Version 6: the quiz questions answered. */
    val quiz: List<BackupQuizAnswer> = emptyList(),
    /** Version 7: a person's corrections to "live" (None / Partial / Live), by release. */
    val liveOverrides: List<BackupLiveOverride> = emptyList(),
    /** Version 8: the listening paths (the one in progress and the history). */
    val paths: List<BackupPath> = emptyList(),
    /** Version 9: the moods a person set by hand on a release. */
    val moodOverrides: List<BackupMoodOverride> = emptyList(),
) {
    companion object {
        const val FORMAT = "discography-listens"
        const val VERSION = 9
        const val EXTENSION = "discography"
    }
}

@Serializable
data class BackupSettings(
    val viewMode: String? = null,
    val sortField: String? = null,
    val sortAscending: Boolean? = null,
    val listeningNotification: Boolean? = null,
    val notificationCountdown: Boolean? = null,
    val flipReminder: Boolean? = null,
    val spotifyButton: Boolean? = null,
    val spotifyAutoPlay: Boolean? = null,
    val songRecognition: Boolean? = null,
    val lastfmUser: String? = null,
    val lastfmInStats: Boolean? = null,
    val lastfmEnabled: Boolean? = null,
    val statsTab: Boolean? = null,
    val pathsTab: Boolean? = null,
    val spendingTab: Boolean? = null,
    val overviewTab: Boolean? = null,
    val birthYear: Int? = null,
    val groupStats: Boolean? = null,
    /** Comma separated card ids. */
    val collapsedCards: String? = null,
    val radarCards: String? = null,
    /** Comma separated [HomeTab] names. */
    val tabOrder: String? = null,
    val hideRipOffs: Boolean? = null,
    val timingHints: Boolean? = null,
    val crateHaptics: Boolean? = null,
    val nowPlayingLogo: Boolean? = null,
    val liveBadge: Boolean? = null,
    val wishlistEnabled: Boolean? = null,
    /** A [com.ilsecondodasinistra.discography.core.model.WishlistView] name. */
    val wishlistView: String? = null,
    /** Comma separated [com.ilsecondodasinistra.discography.core.model.DetailBlock] names. */
    val detailOrder: String? = null,
    /** Summary tiles of each screen: comma separated names in order, a hidden one prefixed with `-` (see `KpiLayout.encode`). */
    val spendingKpis: String? = null,
    val overviewKpis: String? = null,
    val listeningKpis: String? = null,
    val artistKpis: String? = null,
    /** Comma separated [com.ilsecondodasinistra.discography.core.model.QuizCategory] names. */
    val quizCategories: String? = null,
    /** A [com.ilsecondodasinistra.discography.core.model.QuizLevel] name. */
    val quizDifficulty: String? = null,
    val quizFrequency: String? = null,
    val quizRoundSize: Int? = null,
    /** Reported quiz questions ([com.ilsecondodasinistra.discography.core.model.QuizQuestion.reportKey]). */
    val quizReported: List<String>? = null,
    val lyricsFontStep: Int? = null,
    val lyricsTranslationFontStep: Int? = null,
    /** `releaseId|position=ms;…` ([com.ilsecondodasinistra.discography.core.model.encodeLyricsOffsets]). */
    val lyricsOffsets: String? = null,
)

/** A release added from the app: the record as stored, and the artists it needs. */
@Serializable
data class BackupAdded(
    val record: RecordDto,
    val artists: List<ArtistDto> = emptyList(),
    /** Epoch millis. */
    val addedAt: Long,
)

/** A record of the bundled catalog the user removed. */
@Serializable
data class BackupDeleted(
    val key: String,
    val releaseId: Long,
    val dateAdded: String,
    /** Epoch millis. */
    val deletedAt: Long,
    val title: String = "",
    val artist: String = "",
    val coverThumbPath: String? = null,
)

/** The purchase of a copy; [shop] is the name of the shop, [kind] a `PurchaseKind` name, [updatedAt] epoch millis (0 = catalog suggestion). */
@Serializable
data class BackupPurchase(
    val key: String,
    val releaseId: Long,
    val dateAdded: String,
    val kind: String,
    val shop: String? = null,
    val date: String? = null,
    val priceCents: Int? = null,
    val review: List<String> = emptyList(),
    val updatedAt: Long = 0,
)

/** What Discogs said a release was worth on [date]: suggested prices in euro cents by condition code, and the lowest price for sale. */
@Serializable
data class BackupMarket(
    val releaseId: Long,
    val date: String,
    val prices: Map<String, Int> = emptyMap(),
    val lowestCents: Int? = null,
    val forSale: Int? = null,
)

/** A release on the Wish-listening list; [addedAt] is epoch millis. */
@Serializable
data class BackupWishlist(val releaseId: Long, val addedAt: Long)

/** The moods set by hand on a release: [moods] = `Mood` names joined by commas (empty = none on purpose), [updatedAt] epoch millis. */
@Serializable
data class BackupMoodOverride(val releaseId: Long, val moods: String, val updatedAt: Long)

/** A correction to "live" of a release: [state] is a `LiveState` name, [updatedAt] epoch millis. */
@Serializable
data class BackupLiveOverride(val releaseId: Long, val state: String, val updatedAt: Long)

/** A listening path: [filter] is its rules as JSON, [releaseIds] the stops, [playedUpTo] the last one put on (-1 = none). */
@Serializable
data class BackupPath(
    val createdAt: Long,
    val updatedAt: Long,
    val filter: String,
    val releaseIds: List<Long>,
    val playedUpTo: Int = -1,
    val active: Boolean = false,
)

/** One listen. Times are epoch millis; artist and title only make the file readable. */
@Serializable
data class BackupListen(
    val releaseId: Long,
    val instanceKey: String,
    val artist: String? = null,
    val title: String? = null,
    val startedAt: Long,
    val endedAt: Long,
    val listenedMs: Long,
    val durationMs: Long,
    val weight: Float,
    val source: String = ListenEntity.SOURCE_NOW_PLAYING,
)

class InvalidBackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

object BackupCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(file: BackupFile): String = json.encodeToString(file)

    /** Parses and validates a `.discography` file. */
    fun decode(text: String): BackupFile {
        val file = runCatching { json.decodeFromString<BackupFile>(text) }
            .getOrElse { throw InvalidBackupException("Not a Discography file", it) }
        if (file.format != BackupFile.FORMAT) throw InvalidBackupException("Unknown format ${file.format}")
        if (file.version > BackupFile.VERSION) throw InvalidBackupException("Unsupported version ${file.version}")
        val invalid = file.listens.firstOrNull { it.weight !in setOf(ListenWeight.FULL, ListenWeight.HALF) || it.durationMs < 0 }
        if (invalid != null) throw InvalidBackupException("Invalid listen at ${invalid.startedAt}")
        // A price with an impossible day is left out: stored, it would make every screen with the prices fail.
        return file.copy(market = file.market.filter { isDay(it.date) })
    }

    private fun isDay(text: String) = runCatching { LocalDate.parse(text) }.isSuccess
}
