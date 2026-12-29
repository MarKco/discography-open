package com.ilsecondodasinistra.discography.core.data

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ilsecondodasinistra.discography.core.model.OverviewStats
import com.ilsecondodasinistra.discography.core.model.StreamingCards
import com.ilsecondodasinistra.discography.core.model.DetailBlock
import com.ilsecondodasinistra.discography.core.model.KpiLayout
import com.ilsecondodasinistra.discography.core.model.QUIZ_DEFAULT_ROUND
import com.ilsecondodasinistra.discography.core.model.QUIZ_ROUND_SIZES
import com.ilsecondodasinistra.discography.core.model.QuizCategory
import com.ilsecondodasinistra.discography.core.model.QuizLevel
import com.ilsecondodasinistra.discography.core.model.KpiScreen
import com.ilsecondodasinistra.discography.core.model.HomeTab
import com.ilsecondodasinistra.discography.core.model.SortField
import com.ilsecondodasinistra.discography.core.model.SortOrder
import com.ilsecondodasinistra.discography.core.model.UserPreferences
import com.ilsecondodasinistra.discography.core.model.ViewMode
import com.ilsecondodasinistra.discography.core.model.WishlistView
import com.ilsecondodasinistra.discography.core.model.decodeArtistKpis
import com.ilsecondodasinistra.discography.core.model.decodeDetailOrder
import com.ilsecondodasinistra.discography.core.model.decodeListeningKpis
import com.ilsecondodasinistra.discography.core.model.decodeOverviewKpis
import com.ilsecondodasinistra.discography.core.model.QuizType
import com.ilsecondodasinistra.discography.core.model.clampQuizFrequency
import com.ilsecondodasinistra.discography.core.model.LyricsOrigin
import com.ilsecondodasinistra.discography.core.model.decodeQuizCategories
import com.ilsecondodasinistra.discography.core.model.decodeQuizLyricsOrigins
import com.ilsecondodasinistra.discography.core.model.LYRICS_FONT_DEFAULT_STEP
import com.ilsecondodasinistra.discography.core.model.clampLyricsFontStep
import com.ilsecondodasinistra.discography.core.model.decodeLyricsOffsets
import com.ilsecondodasinistra.discography.core.model.decodeQuizFrequency
import com.ilsecondodasinistra.discography.core.model.encodeLyricsOffsets
import com.ilsecondodasinistra.discography.core.model.encodeQuizFrequency
import com.ilsecondodasinistra.discography.core.model.decodeSpendingKpis
import com.ilsecondodasinistra.discography.core.model.decodeTabOrder
import com.ilsecondodasinistra.discography.core.model.encodeDetailOrder
import com.ilsecondodasinistra.discography.core.model.encodeQuizCategories
import com.ilsecondodasinistra.discography.core.model.encodeTabOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface UserPreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setViewMode(mode: ViewMode)
    suspend fun setSortOrder(order: SortOrder)
    suspend fun setListeningNotification(enabled: Boolean)
    suspend fun setNotificationCountdown(enabled: Boolean)
    suspend fun setFlipReminder(enabled: Boolean)
    suspend fun setSpotifyButton(enabled: Boolean)
    suspend fun setSpotifyAutoPlay(enabled: Boolean)
    suspend fun setSongRecognition(enabled: Boolean)
    suspend fun setLastfmUser(user: String)
    suspend fun setLastfmInStats(enabled: Boolean)

    suspend fun setLastfmEnabled(enabled: Boolean)
    suspend fun setStatsTab(enabled: Boolean)
    suspend fun setPathsTab(enabled: Boolean)
    suspend fun setSpendingTab(enabled: Boolean)
    suspend fun setOverviewTab(enabled: Boolean)
    suspend fun setGroupStats(enabled: Boolean)
    suspend fun setCardCollapsed(id: String, collapsed: Boolean)
    suspend fun setCardRadar(id: String, radar: Boolean)

    /** Clears the choices of single cards of Ascolti about Last.fm (see [StreamingCards]): the switch of the page decides for all of them again. */
    suspend fun clearStreamingCards()
    suspend fun setBirthYear(year: Int)
    suspend fun setTabOrder(order: List<HomeTab>)
    suspend fun setHideRipOffs(enabled: Boolean)
    suspend fun setTimingHints(enabled: Boolean)
    suspend fun setCrateHaptics(enabled: Boolean)
    suspend fun setNowPlayingLogo(enabled: Boolean)
    suspend fun setLiveBadge(enabled: Boolean)
    suspend fun setDetailOrder(order: List<DetailBlock>)
    suspend fun setWishlistEnabled(enabled: Boolean)
    suspend fun setWishlistView(view: WishlistView)
    suspend fun setQuizCategories(categories: Set<QuizCategory>)

    /** The origins of the lyric questions; none also takes [QuizCategory.Lyrics] out of the categories, any puts it back. */
    suspend fun setQuizLyricsOrigins(origins: Set<LyricsOrigin>)
    suspend fun setQuizDifficulty(level: QuizLevel)
    suspend fun setQuizRoundSize(size: Int)
    /** How often a type of question comes up ([QUIZ_NEVER]…[QUIZ_FREQUENCY_MAX]; 0 = as usual). */
    suspend fun setQuizFrequency(type: QuizType, level: Int)
    /** Every type as usual again. */
    suspend fun resetQuizFrequency()
    suspend fun setLyricsFontStep(step: Int)
    suspend fun setLyricsTranslationFontStep(step: Int)
    /** The shift of a track's synced lyrics (0 forgets it). */
    suspend fun setLyricsOffset(key: String, offsetMs: Int)
    /** The question is reported as wrong: its subject is never asked again. */
    suspend fun reportQuizQuestion(reportKey: String)
    /** Reported questions may be asked again. */
    suspend fun clearQuizReports()
    /** Saves the tiles of one screen, as [KpiLayout.encode] writes them. */
    suspend fun setKpiLayout(screen: KpiScreen, encoded: String)
    /** Applies all settings at once (import of a `.discography` file). */
    suspend fun restore(preferences: UserPreferences)
}

internal class DataStoreUserPreferencesRepository constructor(
    stores: AppDataStores,
) : UserPreferencesRepository {
    private val store = stores.settings


    override val preferences: Flow<UserPreferences> = store.data.map { prefs ->
        UserPreferences(
            viewMode = prefs[VIEW_MODE].toEnum(ViewMode.Grid),
            sortOrder = SortOrder(
                field = prefs[SORT_FIELD].toEnum(SortField.Artist),
                ascending = prefs[SORT_ASCENDING] ?: true,
            ),
            listeningNotification = prefs[LISTENING_NOTIFICATION] ?: true,
            notificationCountdown = prefs[NOTIFICATION_COUNTDOWN] ?: false,
            flipReminder = prefs[FLIP_REMINDER] ?: true,
            spotifyButton = prefs[SPOTIFY_BUTTON] ?: false,
            spotifyAutoPlay = prefs[SPOTIFY_AUTO_PLAY] ?: true,
            songRecognition = prefs[SONG_RECOGNITION] ?: true,
            lastfmUser = prefs[LASTFM_USER].orEmpty(),
            lastfmInStats = prefs[LASTFM_IN_STATS] ?: false,
            lastfmEnabled = prefs[LASTFM_ENABLED] ?: false,
            statsTab = prefs[STATS_TAB] ?: true,
            pathsTab = prefs[PATHS_TAB] ?: true,
            spendingTab = prefs[SPENDING_TAB] ?: true,
            overviewTab = prefs[OVERVIEW_TAB] ?: true,
            groupStats = prefs[GROUP_STATS] ?: false,
            collapsedCards = prefs[COLLAPSED_CARDS].toIdSet(),
            radarCards = prefs[RADAR_CARDS].toIdSet(),
            birthYear = prefs[BIRTH_YEAR] ?: OverviewStats.DEFAULT_BIRTH_YEAR,
            tabOrder = decodeTabOrder(prefs[TAB_ORDER]),
            hideRipOffs = prefs[HIDE_RIP_OFFS] ?: false,
            timingHints = prefs[TIMING_HINTS] ?: true,
            crateHaptics = prefs[CRATE_HAPTICS] ?: true,
            nowPlayingLogo = prefs[NOW_PLAYING_LOGO] ?: true,
            liveBadge = prefs[LIVE_BADGE] ?: true,
            wishlistEnabled = prefs[WISHLIST_ENABLED] ?: true,
            wishlistView = prefs[WISHLIST_VIEW].toEnum(WishlistView.List),
            detailOrder = decodeDetailOrder(prefs[DETAIL_ORDER]),
            spendingKpis = decodeSpendingKpis(prefs[KPI_SPENDING]),
            overviewKpis = decodeOverviewKpis(prefs[KPI_OVERVIEW]),
            listeningKpis = decodeListeningKpis(prefs[KPI_LISTENING]),
            artistKpis = decodeArtistKpis(prefs[KPI_ARTIST]),
            quizCategories = decodeQuizCategories(prefs[QUIZ_CATEGORIES]),
            quizLyricsOrigins = decodeQuizLyricsOrigins(prefs[QUIZ_CATEGORIES]),
            quizDifficulty = prefs[QUIZ_DIFFICULTY].toEnum(QuizLevel.Mixed),
            quizRoundSize = prefs[QUIZ_ROUND_SIZE]?.takeIf { it in QUIZ_ROUND_SIZES } ?: QUIZ_DEFAULT_ROUND,
            quizFrequency = decodeQuizFrequency(prefs[QUIZ_FREQUENCY]),
            lyricsFontStep = clampLyricsFontStep(prefs[LYRICS_FONT_STEP] ?: LYRICS_FONT_DEFAULT_STEP),
            lyricsTranslationFontStep = clampLyricsFontStep(prefs[LYRICS_TRANSLATION_FONT_STEP] ?: LYRICS_FONT_DEFAULT_STEP),
            lyricsOffsets = decodeLyricsOffsets(prefs[LYRICS_OFFSETS]),
            quizReported = prefs[QUIZ_REPORTED].orEmpty().split(REPORT_SEPARATOR).filter { it.isNotEmpty() }.toSet(),
        )
    }

    override suspend fun setViewMode(mode: ViewMode) {
        store.edit { it[VIEW_MODE] = mode.name }
    }

    override suspend fun setSortOrder(order: SortOrder) {
        store.edit {
            it[SORT_FIELD] = order.field.name
            it[SORT_ASCENDING] = order.ascending
        }
    }

    override suspend fun setListeningNotification(enabled: Boolean) {
        store.edit { it[LISTENING_NOTIFICATION] = enabled }
    }

    override suspend fun setFlipReminder(enabled: Boolean) {
        store.edit { it[FLIP_REMINDER] = enabled }
    }

    override suspend fun setNotificationCountdown(enabled: Boolean) {
        store.edit { it[NOTIFICATION_COUNTDOWN] = enabled }
    }

    override suspend fun setSongRecognition(enabled: Boolean) {
        store.edit { it[SONG_RECOGNITION] = enabled }
    }

    override suspend fun setLastfmUser(user: String) {
        store.edit { if (user.isBlank()) it.remove(LASTFM_USER) else it[LASTFM_USER] = user.trim() }
    }

    override suspend fun setLastfmEnabled(enabled: Boolean) {
        store.edit { it[LASTFM_ENABLED] = enabled }
    }

    override suspend fun setLastfmInStats(enabled: Boolean) {
        store.edit { it[LASTFM_IN_STATS] = enabled }
    }

    override suspend fun setSpotifyButton(enabled: Boolean) {
        store.edit { it[SPOTIFY_BUTTON] = enabled }
    }

    override suspend fun setSpotifyAutoPlay(enabled: Boolean) {
        store.edit { it[SPOTIFY_AUTO_PLAY] = enabled }
    }

    override suspend fun setStatsTab(enabled: Boolean) {
        store.edit { it[STATS_TAB] = enabled }
    }

    override suspend fun setPathsTab(enabled: Boolean) {
        store.edit { it[PATHS_TAB] = enabled }
    }

    override suspend fun setSpendingTab(enabled: Boolean) {
        store.edit { it[SPENDING_TAB] = enabled }
    }

    override suspend fun setOverviewTab(enabled: Boolean) {
        store.edit { it[OVERVIEW_TAB] = enabled }
    }

    override suspend fun setGroupStats(enabled: Boolean) {
        store.edit { it[GROUP_STATS] = enabled }
    }

    override suspend fun setCardCollapsed(id: String, collapsed: Boolean) {
        store.edit { it[COLLAPSED_CARDS] = (it[COLLAPSED_CARDS].toIdSet().let { ids -> if (collapsed) ids + id else ids - id }).encodeIds() }
    }

    override suspend fun setCardRadar(id: String, radar: Boolean) {
        store.edit { it[RADAR_CARDS] = (it[RADAR_CARDS].toIdSet().let { ids -> if (radar) ids + id else ids - id }).encodeIds() }
    }

    override suspend fun clearStreamingCards() {
        store.edit {
            val ids = it[RADAR_CARDS].toIdSet()
            it[RADAR_CARDS] = (ids - StreamingCards.ids(ids)).encodeIds()
        }
    }

    override suspend fun setBirthYear(year: Int) {
        store.edit { it[BIRTH_YEAR] = year }
    }

    override suspend fun setTabOrder(order: List<HomeTab>) {
        store.edit { it[TAB_ORDER] = order.encodeTabOrder() }
    }

    override suspend fun setHideRipOffs(enabled: Boolean) {
        store.edit { it[HIDE_RIP_OFFS] = enabled }
    }

    override suspend fun setTimingHints(enabled: Boolean) {
        store.edit { it[TIMING_HINTS] = enabled }
    }

    override suspend fun setCrateHaptics(enabled: Boolean) {
        store.edit { it[CRATE_HAPTICS] = enabled }
    }

    override suspend fun setNowPlayingLogo(enabled: Boolean) {
        store.edit { it[NOW_PLAYING_LOGO] = enabled }
    }

    override suspend fun setLiveBadge(enabled: Boolean) {
        store.edit { it[LIVE_BADGE] = enabled }
    }

    override suspend fun setWishlistEnabled(enabled: Boolean) {
        store.edit { it[WISHLIST_ENABLED] = enabled }
    }

    override suspend fun setWishlistView(view: WishlistView) {
        store.edit { it[WISHLIST_VIEW] = view.name }
    }

    override suspend fun setQuizCategories(categories: Set<QuizCategory>) {
        store.edit { it[QUIZ_CATEGORIES] = categories.encodeQuizCategories(decodeQuizLyricsOrigins(it[QUIZ_CATEGORIES])) }
    }

    override suspend fun setQuizLyricsOrigins(origins: Set<LyricsOrigin>) {
        store.edit {
            val categories = decodeQuizCategories(it[QUIZ_CATEGORIES])
            it[QUIZ_CATEGORIES] = (if (origins.isEmpty()) categories - QuizCategory.Lyrics else categories + QuizCategory.Lyrics).encodeQuizCategories(origins)
        }
    }

    override suspend fun setQuizDifficulty(level: QuizLevel) {
        store.edit { it[QUIZ_DIFFICULTY] = level.name }
    }

    override suspend fun setQuizRoundSize(size: Int) {
        store.edit { it[QUIZ_ROUND_SIZE] = size.takeIf { s -> s in QUIZ_ROUND_SIZES } ?: QUIZ_DEFAULT_ROUND }
    }

    override suspend fun setQuizFrequency(type: QuizType, level: Int) {
        store.edit {
            val current = decodeQuizFrequency(it[QUIZ_FREQUENCY]) + (type to clampQuizFrequency(level))
            it[QUIZ_FREQUENCY] = current.encodeQuizFrequency()
        }
    }

    override suspend fun resetQuizFrequency() {
        store.edit { it[QUIZ_FREQUENCY] = "" }
    }

    override suspend fun setLyricsFontStep(step: Int) {
        store.edit { it[LYRICS_FONT_STEP] = clampLyricsFontStep(step) }
    }

    override suspend fun setLyricsTranslationFontStep(step: Int) {
        store.edit { it[LYRICS_TRANSLATION_FONT_STEP] = clampLyricsFontStep(step) }
    }

    override suspend fun setLyricsOffset(key: String, offsetMs: Int) {
        store.edit { it[LYRICS_OFFSETS] = (decodeLyricsOffsets(it[LYRICS_OFFSETS]) + (key to offsetMs)).encodeLyricsOffsets() }
    }

    override suspend fun reportQuizQuestion(reportKey: String) {
        store.edit {
            val reported = it[QUIZ_REPORTED].orEmpty().split(REPORT_SEPARATOR).filter { key -> key.isNotEmpty() }.toSet() + reportKey
            it[QUIZ_REPORTED] = reported.joinToString(REPORT_SEPARATOR)
        }
    }

    override suspend fun clearQuizReports() {
        store.edit { it[QUIZ_REPORTED] = "" }
    }

    override suspend fun setDetailOrder(order: List<DetailBlock>) {
        store.edit { it[DETAIL_ORDER] = order.encodeDetailOrder() }
    }

    override suspend fun setKpiLayout(screen: KpiScreen, encoded: String) {
        store.edit { it[kpiKey(screen)] = encoded }
    }

    private fun kpiKey(screen: KpiScreen) = when (screen) {
        KpiScreen.Spending -> KPI_SPENDING
        KpiScreen.Overview -> KPI_OVERVIEW
        KpiScreen.Listening -> KPI_LISTENING
        KpiScreen.Artist -> KPI_ARTIST
    }

    override suspend fun restore(preferences: UserPreferences) {
        store.edit {
            it[VIEW_MODE] = preferences.viewMode.name
            it[SORT_FIELD] = preferences.sortOrder.field.name
            it[SORT_ASCENDING] = preferences.sortOrder.ascending
            it[LISTENING_NOTIFICATION] = preferences.listeningNotification
            it[NOTIFICATION_COUNTDOWN] = preferences.notificationCountdown
            it[FLIP_REMINDER] = preferences.flipReminder
            it[SPOTIFY_BUTTON] = preferences.spotifyButton
            it[SPOTIFY_AUTO_PLAY] = preferences.spotifyAutoPlay
            it[SONG_RECOGNITION] = preferences.songRecognition
            if (preferences.lastfmUser.isBlank()) it.remove(LASTFM_USER) else it[LASTFM_USER] = preferences.lastfmUser
            it[LASTFM_IN_STATS] = preferences.lastfmInStats
            it[LASTFM_ENABLED] = preferences.lastfmEnabled
            it[STATS_TAB] = preferences.statsTab
            it[PATHS_TAB] = preferences.pathsTab
            it[SPENDING_TAB] = preferences.spendingTab
            it[OVERVIEW_TAB] = preferences.overviewTab
            it[GROUP_STATS] = preferences.groupStats
            it[COLLAPSED_CARDS] = preferences.collapsedCards.encodeIds()
            it[RADAR_CARDS] = preferences.radarCards.encodeIds()
            it[BIRTH_YEAR] = preferences.birthYear
            it[TAB_ORDER] = preferences.tabOrder.encodeTabOrder()
            it[HIDE_RIP_OFFS] = preferences.hideRipOffs
            it[TIMING_HINTS] = preferences.timingHints
            it[CRATE_HAPTICS] = preferences.crateHaptics
            it[NOW_PLAYING_LOGO] = preferences.nowPlayingLogo
            it[LIVE_BADGE] = preferences.liveBadge
            it[WISHLIST_ENABLED] = preferences.wishlistEnabled
            it[WISHLIST_VIEW] = preferences.wishlistView.name
            it[DETAIL_ORDER] = preferences.detailOrder.encodeDetailOrder()
            it[KPI_SPENDING] = preferences.spendingKpis.encode()
            it[KPI_OVERVIEW] = preferences.overviewKpis.encode()
            it[KPI_LISTENING] = preferences.listeningKpis.encode()
            it[KPI_ARTIST] = preferences.artistKpis.encode()
            it[QUIZ_CATEGORIES] = preferences.quizCategories.encodeQuizCategories(preferences.quizLyricsOrigins)
            it[QUIZ_DIFFICULTY] = preferences.quizDifficulty.name
            it[QUIZ_ROUND_SIZE] = preferences.quizRoundSize
            it[QUIZ_FREQUENCY] = preferences.quizFrequency.encodeQuizFrequency()
            it[LYRICS_FONT_STEP] = clampLyricsFontStep(preferences.lyricsFontStep)
            it[LYRICS_TRANSLATION_FONT_STEP] = clampLyricsFontStep(preferences.lyricsTranslationFontStep)
            it[LYRICS_OFFSETS] = preferences.lyricsOffsets.encodeLyricsOffsets()
            it[QUIZ_REPORTED] = preferences.quizReported.joinToString(REPORT_SEPARATOR)
        }
    }

    private fun String?.toIdSet(): Set<String> = orEmpty().split(',').filter { it.isNotBlank() }.toSet()

    private fun Set<String>.encodeIds(): String = sorted().joinToString(",")

    private inline fun <reified E : Enum<E>> String?.toEnum(default: E): E =
        enumValues<E>().firstOrNull { it.name == this } ?: default

    private companion object {
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val SORT_FIELD = stringPreferencesKey("sort_field")
        val SORT_ASCENDING = booleanPreferencesKey("sort_ascending")
        val LISTENING_NOTIFICATION = booleanPreferencesKey("listening_notification")
        val NOTIFICATION_COUNTDOWN = booleanPreferencesKey("notification_countdown")
        val FLIP_REMINDER = booleanPreferencesKey("flip_reminder")
        val SPOTIFY_BUTTON = booleanPreferencesKey("spotify_button")
        val SPOTIFY_AUTO_PLAY = booleanPreferencesKey("spotify_auto_play")
        val SONG_RECOGNITION = booleanPreferencesKey("song_recognition")
        val LASTFM_USER = stringPreferencesKey("lastfm_user")
        val LASTFM_IN_STATS = booleanPreferencesKey("lastfm_in_stats")
        val LASTFM_ENABLED = booleanPreferencesKey("lastfm_enabled")
        val STATS_TAB = booleanPreferencesKey("stats_tab")
        val PATHS_TAB = booleanPreferencesKey("paths_tab")
        val SPENDING_TAB = booleanPreferencesKey("spending_tab")
        val OVERVIEW_TAB = booleanPreferencesKey("overview_tab")
        val GROUP_STATS = booleanPreferencesKey("group_stats")
        val COLLAPSED_CARDS = stringPreferencesKey("collapsed_cards")
        val RADAR_CARDS = stringPreferencesKey("radar_cards")
        val BIRTH_YEAR = intPreferencesKey("birth_year")
        val TAB_ORDER = stringPreferencesKey("tab_order")
        val HIDE_RIP_OFFS = booleanPreferencesKey("hide_rip_offs")
        val TIMING_HINTS = booleanPreferencesKey("timing_hints")
        val CRATE_HAPTICS = booleanPreferencesKey("crate_haptics")
        val NOW_PLAYING_LOGO = booleanPreferencesKey("now_playing_logo")
        val LIVE_BADGE = booleanPreferencesKey("live_badge")
        val WISHLIST_ENABLED = booleanPreferencesKey("wishlist_enabled")
        val WISHLIST_VIEW = stringPreferencesKey("wishlist_view")
        val DETAIL_ORDER = stringPreferencesKey("detail_order")
        val KPI_SPENDING = stringPreferencesKey("kpi_spending")
        val KPI_OVERVIEW = stringPreferencesKey("kpi_overview")
        val KPI_LISTENING = stringPreferencesKey("kpi_listening")
        val KPI_ARTIST = stringPreferencesKey("kpi_artist")
        val QUIZ_CATEGORIES = stringPreferencesKey("quiz_categories")
        val QUIZ_DIFFICULTY = stringPreferencesKey("quiz_difficulty")
        val QUIZ_FREQUENCY = stringPreferencesKey("quiz_frequency")
        val LYRICS_FONT_STEP = intPreferencesKey("lyrics_font_step")
        val LYRICS_TRANSLATION_FONT_STEP = intPreferencesKey("lyrics_translation_font_step")
        val LYRICS_OFFSETS = stringPreferencesKey("lyrics_offsets")
        val QUIZ_ROUND_SIZE = intPreferencesKey("quiz_round_size")
        val QUIZ_REPORTED = stringPreferencesKey("quiz_reported")

        /** Between the reported keys (they contain commas and bars, never this control character). */
        const val REPORT_SEPARATOR = "\u001F"
    }
}
