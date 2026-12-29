package com.ilsecondodasinistra.discography.core.data.backup

import com.ilsecondodasinistra.discography.core.model.QUIZ_ROUND_SIZES
import com.ilsecondodasinistra.discography.core.model.clampLyricsFontStep
import com.ilsecondodasinistra.discography.core.model.decodeLyricsOffsets
import com.ilsecondodasinistra.discography.core.model.encodeLyricsOffsets
import com.ilsecondodasinistra.discography.core.model.QuizLevel
import com.ilsecondodasinistra.discography.core.model.UserPreferences
import com.ilsecondodasinistra.discography.core.model.SortField
import com.ilsecondodasinistra.discography.core.model.SortOrder
import com.ilsecondodasinistra.discography.core.model.ViewMode
import com.ilsecondodasinistra.discography.core.model.WishlistView
import com.ilsecondodasinistra.discography.core.model.decodeArtistKpis
import com.ilsecondodasinistra.discography.core.model.decodeDetailOrder
import com.ilsecondodasinistra.discography.core.model.decodeListeningKpis
import com.ilsecondodasinistra.discography.core.model.decodeOverviewKpis
import com.ilsecondodasinistra.discography.core.model.decodeQuizCategories
import com.ilsecondodasinistra.discography.core.model.decodeQuizLyricsOrigins
import com.ilsecondodasinistra.discography.core.model.decodeQuizFrequency
import com.ilsecondodasinistra.discography.core.model.encodeQuizFrequency
import com.ilsecondodasinistra.discography.core.model.decodeSpendingKpis
import com.ilsecondodasinistra.discography.core.model.decodeTabOrder
import com.ilsecondodasinistra.discography.core.model.encodeDetailOrder
import com.ilsecondodasinistra.discography.core.model.encodeQuizCategories
import com.ilsecondodasinistra.discography.core.model.encodeTabOrder

/*
 * The settings of a `.discography` file: a new setting goes in UserPreferences, BackupSettings and these two
 * functions (BackupSettingsTest checks that every one survives the round trip).
 */

internal fun UserPreferences.toBackupSettings() = BackupSettings(
    viewMode = viewMode.name,
    sortField = sortOrder.field.name,
    sortAscending = sortOrder.ascending,
    listeningNotification = listeningNotification,
    notificationCountdown = notificationCountdown,
    flipReminder = flipReminder,
    spotifyButton = spotifyButton,
    spotifyAutoPlay = spotifyAutoPlay,
    songRecognition = songRecognition,
    lastfmUser = lastfmUser,
    lastfmInStats = lastfmInStats,
    lastfmEnabled = lastfmEnabled,
    statsTab = statsTab,
    pathsTab = pathsTab,
    spendingTab = spendingTab,
    overviewTab = overviewTab,
    birthYear = birthYear,
    groupStats = groupStats,
    collapsedCards = collapsedCards.sorted().joinToString(","),
    radarCards = radarCards.sorted().joinToString(","),
    tabOrder = tabOrder.encodeTabOrder(),
    hideRipOffs = hideRipOffs,
    timingHints = timingHints,
    crateHaptics = crateHaptics,
    nowPlayingLogo = nowPlayingLogo,
    liveBadge = liveBadge,
    wishlistEnabled = wishlistEnabled,
    wishlistView = wishlistView.name,
    detailOrder = detailOrder.encodeDetailOrder(),
    spendingKpis = spendingKpis.encode(),
    overviewKpis = overviewKpis.encode(),
    listeningKpis = listeningKpis.encode(),
    artistKpis = artistKpis.encode(),
    quizCategories = quizCategories.encodeQuizCategories(quizLyricsOrigins),
    quizDifficulty = quizDifficulty.name,
    quizFrequency = quizFrequency.encodeQuizFrequency(),
    lyricsFontStep = lyricsFontStep,
    lyricsTranslationFontStep = lyricsTranslationFontStep,
    lyricsOffsets = lyricsOffsets.encodeLyricsOffsets(),
    quizRoundSize = quizRoundSize,
    quizReported = quizReported.sorted(),
)

/** [current] with what the file says; a setting the file doesn't have (an older version) stays as it is. */
internal fun BackupSettings.applyTo(current: UserPreferences) = UserPreferences(
    viewMode = ViewMode.entries.firstOrNull { it.name == viewMode } ?: current.viewMode,
    sortOrder = SortOrder(
        field = SortField.entries.firstOrNull { it.name == sortField } ?: current.sortOrder.field,
        ascending = sortAscending ?: current.sortOrder.ascending,
    ),
    listeningNotification = listeningNotification ?: current.listeningNotification,
    notificationCountdown = notificationCountdown ?: current.notificationCountdown,
    flipReminder = flipReminder ?: current.flipReminder,
    spotifyButton = spotifyButton ?: current.spotifyButton,
    spotifyAutoPlay = spotifyAutoPlay ?: current.spotifyAutoPlay,
    songRecognition = songRecognition ?: current.songRecognition,
    lastfmUser = lastfmUser ?: current.lastfmUser,
    lastfmInStats = lastfmInStats ?: current.lastfmInStats,
    lastfmEnabled = lastfmEnabled ?: current.lastfmEnabled,
    statsTab = statsTab ?: current.statsTab,
    pathsTab = pathsTab ?: current.pathsTab,
    spendingTab = spendingTab ?: current.spendingTab,
    overviewTab = overviewTab ?: current.overviewTab,
    birthYear = birthYear ?: current.birthYear,
    groupStats = groupStats ?: current.groupStats,
    collapsedCards = collapsedCards?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: current.collapsedCards,
    radarCards = radarCards?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: current.radarCards,
    tabOrder = tabOrder?.let(::decodeTabOrder) ?: current.tabOrder,
    hideRipOffs = hideRipOffs ?: current.hideRipOffs,
    timingHints = timingHints ?: current.timingHints,
    crateHaptics = crateHaptics ?: current.crateHaptics,
    nowPlayingLogo = nowPlayingLogo ?: current.nowPlayingLogo,
    liveBadge = liveBadge ?: current.liveBadge,
    wishlistEnabled = wishlistEnabled ?: current.wishlistEnabled,
    wishlistView = WishlistView.entries.firstOrNull { it.name == wishlistView } ?: current.wishlistView,
    detailOrder = detailOrder?.let(::decodeDetailOrder) ?: current.detailOrder,
    spendingKpis = spendingKpis?.let(::decodeSpendingKpis) ?: current.spendingKpis,
    overviewKpis = overviewKpis?.let(::decodeOverviewKpis) ?: current.overviewKpis,
    listeningKpis = listeningKpis?.let(::decodeListeningKpis) ?: current.listeningKpis,
    artistKpis = artistKpis?.let(::decodeArtistKpis) ?: current.artistKpis,
    quizCategories = quizCategories?.let(::decodeQuizCategories) ?: current.quizCategories,
    quizLyricsOrigins = quizCategories?.let(::decodeQuizLyricsOrigins) ?: current.quizLyricsOrigins,
    quizFrequency = quizFrequency?.let(::decodeQuizFrequency) ?: current.quizFrequency,
    lyricsFontStep = lyricsFontStep?.let(::clampLyricsFontStep) ?: current.lyricsFontStep,
    lyricsTranslationFontStep = lyricsTranslationFontStep?.let(::clampLyricsFontStep) ?: current.lyricsTranslationFontStep,
    lyricsOffsets = lyricsOffsets?.let(::decodeLyricsOffsets) ?: current.lyricsOffsets,
    quizDifficulty = QuizLevel.entries.firstOrNull { it.name == quizDifficulty } ?: current.quizDifficulty,
    quizRoundSize = quizRoundSize?.takeIf { it in QUIZ_ROUND_SIZES } ?: current.quizRoundSize,
    quizReported = quizReported?.toSet() ?: current.quizReported,
)
