package com.ilsecondodasinistra.discography.core.data.backup

import com.ilsecondodasinistra.discography.core.model.DetailBlock
import com.ilsecondodasinistra.discography.core.model.ArtistKpi
import com.ilsecondodasinistra.discography.core.model.ListeningKpi
import com.ilsecondodasinistra.discography.core.model.OverviewKpi
import com.ilsecondodasinistra.discography.core.model.SpendingKpi
import com.ilsecondodasinistra.discography.core.model.decodeArtistKpis
import com.ilsecondodasinistra.discography.core.model.decodeListeningKpis
import com.ilsecondodasinistra.discography.core.model.decodeOverviewKpis
import com.ilsecondodasinistra.discography.core.model.decodeSpendingKpis
import com.ilsecondodasinistra.discography.core.model.HomeTab
import com.ilsecondodasinistra.discography.core.model.QUIZ_NEVER
import com.ilsecondodasinistra.discography.core.model.QuizCategory
import com.ilsecondodasinistra.discography.core.model.QuizType
import com.ilsecondodasinistra.discography.core.model.QuizLevel
import com.ilsecondodasinistra.discography.core.model.SortField
import com.ilsecondodasinistra.discography.core.model.SortOrder
import com.ilsecondodasinistra.discography.core.model.UserPreferences
import com.ilsecondodasinistra.discography.core.model.ViewMode
import com.ilsecondodasinistra.discography.core.model.WishlistView
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupSettingsTest {

    /** Every setting different from its default: one forgotten in the mapper would come back as the default. */
    private val everythingChanged = UserPreferences(
        viewMode = ViewMode.Crate,
        sortOrder = SortOrder(SortField.Price, ascending = false),
        listeningNotification = false,
        notificationCountdown = true,
        flipReminder = false,
        spotifyButton = true,
        spotifyAutoPlay = false,
        songRecognition = false,
        lastfmUser = "someone",
        lastfmInStats = true,
        lastfmEnabled = true,
        statsTab = false,
        pathsTab = false,
        spendingTab = false,
        overviewTab = false,
        groupStats = true,
        collapsedCards = setOf("genre", "+stats.gender"),
        radarCards = setOf("stats.timing"),
        birthYear = 1970,
        tabOrder = HomeTab.entries.reversed(),
        hideRipOffs = true,
        timingHints = false,
        crateHaptics = false,
        nowPlayingLogo = false,
        liveBadge = false,
        wishlistEnabled = false,
        wishlistView = WishlistView.Crate,
        detailOrder = DetailBlock.entries.reversed(),
        spendingKpis = decodeSpendingKpis("Profit,-Spent").moved(SpendingKpi.entries.reversed()),
        overviewKpis = decodeOverviewKpis(null).toggled(OverviewKpi.Longest),
        listeningKpis = decodeListeningKpis(null).toggled(ListeningKpi.Hours),
        artistKpis = decodeArtistKpis(null).toggled(ArtistKpi.TopRecord),
        quizCategories = setOf(QuizCategory.Musicians, QuizCategory.You),
        quizLyricsOrigins = emptySet(),
        quizFrequency = mapOf(QuizType.Money to QUIZ_NEVER, QuizType.WhichFirst to 3, QuizType.Ordering to -2),
        quizDifficulty = QuizLevel.Hard,
        quizRoundSize = 20,
        quizReported = setOf("WhoPlays|single|aA|7,8", "WhichFirst|earlier||r1,r2"),
        lyricsFontStep = 5,
        lyricsTranslationFontStep = 3,
        lyricsOffsets = mapOf("12|A1" to 500, "34|B2" to -1500),
    )

    @Test
    fun `every setting survives the round trip`() {
        assertEquals(everythingChanged, everythingChanged.toBackupSettings().applyTo(UserPreferences()))
    }

    @Test
    fun `settings missing from an older file stay as they are`() {
        assertEquals(everythingChanged, BackupSettings().applyTo(everythingChanged))
    }
}
