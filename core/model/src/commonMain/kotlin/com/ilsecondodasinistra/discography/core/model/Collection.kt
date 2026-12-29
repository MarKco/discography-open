package com.ilsecondodasinistra.discography.core.model

enum class FormatCategory {
    SingleLp, DoubleLp, MultiLp, BoxSet, TenInch, SevenInch, Other;

    companion object {
        /** Derives the category from the Discogs CSV format string, e.g. "2xLP, Album, Gat". */
        fun fromFormat(format: String, discCount: Int): FormatCategory {
            val parts = format.split(",").map { it.trim() }
            val first = parts.firstOrNull().orEmpty()
            return when {
                parts.any { it == "Box" } || first.contains("Box") -> BoxSet
                first.endsWith("7\"") -> SevenInch
                first.endsWith("10\"") -> TenInch
                discCount >= 3 -> MultiLp
                discCount == 2 -> DoubleLp
                first.contains("LP") || first.contains("12\"") -> SingleLp
                else -> Other
            }
        }
    }
}

enum class SortField { Artist, Title, Year, DateAdded, Rating, Label, Folder, Price, PurchaseDate, MarketValue, Saving, Color, Random }

data class SortOrder(val field: SortField = SortField.Artist, val ascending: Boolean = true)

enum class ViewMode { Grid, Card, Compact, CoverFlow, Crate }

/** How the Wish-listening screen shows its records. */
enum class WishlistView { List, Crate }

/** A release the user wants to listen to; [addedAt] is epoch millis. */
data class WishlistEntry(val releaseId: Long, val addedAt: Long)

data class CollectionFilter(
    val query: String = "",
    val folders: Set<String> = emptySet(),
    val genres: Set<String> = emptySet(),
    val decades: Set<Int> = emptySet(),
    val formats: Set<FormatCategory> = emptySet(),
    /** Shop ids ([NO_SHOP] = copies without a shop). */
    val shops: Set<Long> = emptySet(),
    val purchaseKinds: Set<PurchaseKind> = emptySet(),
    /** Only copies whose purchase still has something to review. */
    val toReview: Boolean = false,
    /** Only purchased copies without a price. */
    val withoutPrice: Boolean = false,
    /** Italian / foreign / mixed / undecidable records, by the majority of the main artists' countries ([recordNationality]). */
    val nationalities: Set<Nationality> = emptySet(),
    /** ISO codes of the artists' countries: records with a main artist from any of them. */
    val artistCountries: Set<String> = emptySet(),
    /** Live / partly live / not live records (what a person decided counts, see [RecordSummary.live]). */
    val live: Set<LiveState> = emptySet(),
    /** Only releases that have lyrics / an Italian translation. */
    val withLyrics: Boolean = false,
    val withTranslations: Boolean = false,
    /** Records with any of these moods ([Mood], from the genres and the MusicBrainz tags). */
    val moods: Set<Mood> = emptySet(),
) {
    val activeCount: Int
        get() = folders.size + genres.size + decades.size + formats.size + shops.size + purchaseKinds.size +
            nationalities.size + artistCountries.size + live.size + (if (toReview) 1 else 0) + (if (withoutPrice) 1 else 0) +
            (if (withLyrics) 1 else 0) + (if (withTranslations) 1 else 0) + moods.size

    companion object {
        const val NO_SHOP = 0L
    }
}

data class UserPreferences(
    val viewMode: ViewMode = ViewMode.Grid,
    val sortOrder: SortOrder = SortOrder(),
    /** Persistent "now playing" notification while a record is on. */
    val listeningNotification: Boolean = true,
    /** The status bar chip of that notification (Android 16+) counts down like a CD player (1:14:16) instead of showing the minutes left (−75'). */
    val notificationCountdown: Boolean = false,
    /** Notification "Gira il disco" when a side ends and the app is not on screen. */
    val flipReminder: Boolean = true,
    /** "Apri su Spotify" button in the record detail. */
    val spotifyButton: Boolean = false,
    /** Opening a record on Spotify also puts it on the turntable. */
    val spotifyAutoPlay: Boolean = true,
    /** The "Riconosci" button (microphone → Shazam → the record on the turntable) in the list, the detail and Random. */
    val songRecognition: Boolean = true,
    /** The Last.fm user whose listening history is read (public profile); blank = no Last.fm. The same for every device of the collection. */
    val lastfmUser: String = "",
    /** The Last.fm plays (streaming) are added to the statistics of "Ascolti" and to its timeline. This device only. */
    val lastfmInStats: Boolean = false,
    /** Master switch of everything Last.fm (settings rows, the Ascolti switch, the background downloads). Off by default: the Last.fm API now needs a Pro account. This device only. */
    val lastfmEnabled: Boolean = false,
    /** An "Ascolti" (listening statistics) tab in the home. */
    val statsTab: Boolean = true,
    /** "Percorsi" (listening paths), the second page of the "Ascolti" tab. */
    val pathsTab: Boolean = true,
    /** A "Schei" (spending statistics) tab in the home. */
    val spendingTab: Boolean = true,
    /** A "Collezione" (statistics on the whole collection) tab in the home. */
    val overviewTab: Boolean = true,
    /** One "Statistiche" tab (Schei and Collezione as its two tabs) instead of a tab each. */
    val groupStats: Boolean = false,
    /** Ids of the cards (of Collezione, Schei and Ascolti) the user folded away. */
    val collapsedCards: Set<String> = emptySet(),
    /** Ids of the Collezione charts shown as radar instead of bars. */
    val radarCards: Set<String> = emptySet(),
    /** Year you were born: the "Collezione" tab counts records by your age at their release. */
    val birthYear: Int = OverviewStats.DEFAULT_BIRTH_YEAR,
    /** Order of the home tabs, hidden ones included. */
    val tabOrder: List<HomeTab> = HomeTab.entries,
    /** Don't show what was paid above the Discogs value (the "Fregature" in Schei, the detail card, the list's Risparmio). */
    val hideRipOffs: Boolean = false,
    /** The one-line curiosity ("Lo ascolti soprattutto la domenica di sera") on top of the "when do you listen" charts. */
    val timingHints: Boolean = true,
    /** A light tick each time the "Scatola" view flips a record. */
    val crateHaptics: Boolean = true,
    /** The home logo turns and lets notes float while a record is on the turntable, and opens it on tap (also the subtitle and the shortcut icon of the other tabs). */
    val nowPlayingLogo: Boolean = true,
    /** The small "LIVE" label on the covers of live records in the home list (the filter, the detail chip and the cards stay). */
    val liveBadge: Boolean = true,
    /** The Wish-listening list: its buttons in the home, the record detail and the long press menu. Entries are kept while it is off. */
    val wishlistEnabled: Boolean = true,
    /** List or crate in the Wish-listening screen. */
    val wishlistView: WishlistView = WishlistView.List,
    /** Order of the blocks of a record's detail page. */
    val detailOrder: List<DetailBlock> = DetailBlock.entries,
    /** Which summary tiles Schei, Collezione, Ascolti and the artist page show, and in what order. */
    val spendingKpis: KpiLayout<SpendingKpi> = KpiLayout.default(SpendingKpi.entries),
    val overviewKpis: KpiLayout<OverviewKpi> = KpiLayout.default(OverviewKpi.entries),
    val listeningKpis: KpiLayout<ListeningKpi> = KpiLayout.default(ListeningKpi.entries),
    val artistKpis: KpiLayout<ArtistKpi> = KpiLayout.default(ArtistKpi.entries),
    /** The categories of question the quiz asks. */
    val quizCategories: Set<QuizCategory> = QuizCategory.entries.toSet(),
    /** Which artists the lyric questions of the quiz are about (none = no lyric questions; [QuizCategory.Lyrics] is in [quizCategories] exactly when this isn't empty). */
    val quizLyricsOrigins: Set<LyricsOrigin> = LyricsOrigin.entries.toSet(),
    /** Mixed, or only easy, medium or hard quiz questions. */
    val quizDifficulty: QuizLevel = QuizLevel.Mixed,
    /** Questions in a round ([QUIZ_ROUND_SIZES]). */
    val quizRoundSize: Int = QUIZ_DEFAULT_ROUND,
    /** How often each type of quiz question comes up (only the types set away from 0; see [QUIZ_NEVER]). */
    val quizFrequency: Map<QuizType, Int> = emptyMap(),
    /** [QuizQuestion.reportKey]s of the questions reported as wrong: never asked again. */
    val quizReported: Set<String> = emptySet(),
    /** Size of the lyrics' font, a step of [LYRICS_FONT_SIZES]. */
    val lyricsFontStep: Int = LYRICS_FONT_DEFAULT_STEP,
    /** Size of the translation's font next to the lyrics, a step of [LYRICS_FONT_SIZES]. */
    val lyricsTranslationFontStep: Int = LYRICS_FONT_DEFAULT_STEP,
    /** Hand-made shifts of the synced lyrics in milliseconds per track ([lyricsOffsetKey]; only the ones ≠ 0). */
    val lyricsOffsets: Map<String, Int> = emptyMap(),
)

/** Why a record matched a free text search, when it's not obvious from artist and title. */
sealed interface SearchHint {
    data class Shop(val name: String) : SearchHint
    data class Track(val title: String) : SearchHint
    data class Credit(val name: String) : SearchHint
}

/** Last.fm is on for this device and a user is set: the only case in which anything of it is shown or downloaded. */
val UserPreferences.lastfmActive: Boolean get() = lastfmEnabled && lastfmUser.isNotBlank()
