package com.ilsecondodasinistra.discography.core.model

import testsupport.orFail
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OverviewStatsTest {
    private val today = LocalDate.of(2026, 10, 7)
    private val hour = OverviewStats.HOUR_MS

    private fun fact(
        id: Long,
        artist: Pair<Long, String> = 1L to "A",
        year: Int? = 1975,
        original: Int? = year,
        genres: List<String> = listOf("Rock"),
        country: String? = "Italy",
        minutes: Long = 40,
        estimated: Boolean = false,
        tracks: Int = 8,
        added: String = "2020-05-01",
        format: FormatCategory = FormatCategory.SingleLp,
        condition: String? = null,
        credits: List<Credit> = emptyList(),
        artistCountries: List<String> = emptyList(),
        artistInfos: List<ArtistInfo>? = null,
    ) = RecordFacts(
        record = RecordSummary(
            key = "$id", releaseId = id, title = "T$id", artist = artist.second, year = year, originalYear = original, label = "L",
            catalogNumber = "", formatDisplay = "LP", formatCategory = format, discCount = 1, rating = null, folder = "",
            genres = genres, styles = emptyList(), dateAdded = added, cover = null, searchText = "", mediaCondition = condition,
        ),
        country = country,
        durationMs = minutes * 60_000,
        durationEstimated = estimated,
        trackCount = tracks,
        labels = listOf("L"),
        artists = listOf(ArtistRef(artist.first, artist.second)),
        credits = credits,
        artistInfos = artistInfos ?: artistCountries.map { ArtistInfo(country = it) },
    )

    private fun listen(releaseId: Long, day: LocalDate, ms: Long) = Listen(
        id = releaseId, releaseId = releaseId, instanceKey = "$releaseId",
        startedAt = day.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(), endedAt = 0, listenedMs = ms, durationMs = ms,
        weight = 1f, manual = false,
    )

    private fun stats(facts: List<RecordFacts>, listens: List<Listen> = emptyList(), values: Map<String, Int> = emptyMap(), birthYear: Int = 1984) =
        OverviewStats(facts, listens, today, ZoneOffset.UTC, values, birthYear)

    private fun credit(name: String, role: String, id: Long = 100) = Credit(id, name, role, null)

    @Test
    fun kpisSumDurationsAndCountDistinctArtists() {
        val k = stats(listOf(fact(1, minutes = 30), fact(2, minutes = 60), fact(3, artist = 2L to "B", minutes = 90, estimated = true))).kpis()
        assertEquals(3, k.records)
        assertEquals(2, k.artists)
        assertEquals(180 * 60_000L, k.totalMs)
        assertEquals(60 * 60_000L, k.averageMs)
        assertEquals(1, k.estimated)
        assertEquals(24, k.tracks)
    }

    @Test
    fun recordsIgnoreEstimatedDurations() {
        val r = stats(listOf(fact(1, minutes = 30), fact(2, minutes = 60), fact(3, minutes = 200, estimated = true))).records()
        assertEquals("2", r.longest?.record?.key)
        assertEquals("1", r.shortest?.record?.key)
    }

    @Test
    fun decadesAreChronologicalWithUnknownLast() {
        val groups = stats(listOf(fact(1, year = 1985), fact(2, year = 1972), fact(3, year = null), fact(4, year = 1979))).groups(OverviewDimension.Decade)
        assertEquals(listOf("1970", "1980", ""), groups.map { it.key })
        assertEquals(2f, groups.first().value)
    }

    @Test
    fun decadeUsesTheOriginalYear() {
        val groups = stats(listOf(fact(1, year = 2019, original = 1973))).groups(OverviewDimension.Decade)
        assertEquals(listOf("1970"), groups.map { it.key })
    }

    @Test
    fun multiValuedDimensionsCountEachValueOnce() {
        val groups = stats(listOf(fact(1, genres = listOf("Rock", "Rock", "Jazz")), fact(2, genres = listOf("Rock")))).groups(OverviewDimension.Genre)
        assertEquals(listOf("Rock" to 2f, "Jazz" to 1f), groups.map { it.key to it.value })
    }

    @Test
    fun pressingSplitsOriginalsFromReissues() {
        val groups = stats(listOf(fact(1, year = 1975), fact(2, year = 2019, original = 1975), fact(3, year = null))).groups(OverviewDimension.Pressing)
        assertEquals(setOf("Original", "Reissue", ""), groups.map { it.key }.toSet())
    }

    @Test
    fun artistHoursSumTheirRecords() {
        val groups = stats(listOf(fact(1, minutes = 30), fact(2, minutes = 90), fact(3, artist = 2L to "B", minutes = 60))).groups(OverviewDimension.ArtistHours)
        assertEquals("A", groups[0].key)
        assertEquals(2f, groups[0].value, 0.001f)
        assertEquals(1f, groups[1].value, 0.001f)
    }

    @Test
    fun conditionsFollowTheirQuality() {
        val groups = stats(
            listOf(fact(1, condition = "Very Good Plus (VG+)"), fact(2, condition = "Near Mint (NM or M-)"), fact(3, condition = null)),
        ).groups(OverviewDimension.Condition)
        assertEquals(listOf("NearMint", "VeryGoodPlus", ""), groups.map { it.key })
    }

    @Test
    fun coverageListsNeverListenedAndEstimatesTheDaysToFinish() {
        val facts = listOf(fact(1, minutes = 60), fact(2, minutes = 60), fact(3, minutes = 60))
        // One hour listened over the 10 days since the first listen: 3 hours of music = 30 days.
        val c = stats(facts, listOf(listen(1, today.minusDays(9), hour))).coverage()
        assertEquals(1, c.listened)
        assertEquals(listOf("2", "3"), c.neverListened.map { it.key })
        assertEquals(30, c.daysToFinish)
    }

    @Test
    fun coverageWithoutListens() {
        val c = stats(listOf(fact(1))).coverage()
        assertEquals(0, c.listened)
        assertNull(c.daysToFinish)
    }

    @Test
    fun radarOnlyForFewBars() {
        assertFalse(OverviewStats.radarCapable(2))
        assertTrue(OverviewStats.radarCapable(3))
        assertTrue(OverviewStats.radarCapable(8))
        assertFalse(OverviewStats.radarCapable(9))
    }

    @Test
    fun averageAgeUsesTheOriginalYear() {
        val k = stats(listOf(fact(1, year = 1976), fact(2, year = 2016, original = 1996), fact(3, year = null))).kpis()
        // 2026-1976 = 50, 2026-1996 = 30
        assertEquals(40f, k.averageAge.orFail(), 0.001f)
    }

    @Test
    fun ageAtReleaseGroupsByYearsSinceBirth() {
        val groups = stats(listOf(fact(1, year = 1980), fact(2, year = 1984), fact(3, year = 1984), fact(4, year = 1999), fact(5, year = null)))
            .groups(OverviewDimension.AgeAtRelease)
        assertEquals(listOf("-1" to 1f, "0" to 2f, "15" to 1f, "" to 1f), groups.map { it.key to it.value })
    }

    @Test
    fun producersComeFromTheCredits() {
        val credits = listOf(
            credit("Eno", "Producer", 1), credit("Gilmour (2)", "Guitar", 2), credit("Mastering Joe", "Mastered By", 3),
            credit("A", "Bass", 4), credit("Co", "Co-producer", 5), credit("Boss", "Executive-Producer", 6),
        )
        val s = stats(listOf(fact(1, artist = 4L to "A", credits = credits), fact(2, credits = listOf(credit("Eno", "Producer", 1), credit("Gilmour", "Guitar", 2)))))
        assertEquals(listOf("Eno" to 2f, "Co" to 1f), s.groups(OverviewDimension.Producer).map { it.key to it.value })
    }

    @Test
    fun aProducerWithJoinedRolesIsStillAProducer() {
        val s = stats(listOf(fact(1, credits = listOf(credit("Eno", "Producer, Executive-Producer", 1), credit("Boss", "Executive-Producer, Management", 2)))))
        assertEquals(listOf("Eno" to 1f), s.groups(OverviewDimension.Producer).map { it.key to it.value })
    }

    @Test
    fun decadeValuesSumPricesAndCountTheUnpriced() {
        val facts = listOf(fact(1, year = 1972), fact(2, year = 1975), fact(3, year = 1975), fact(4, year = 1988))
        val v = stats(facts, values = mapOf("1" to 1000, "2" to 3000, "4" to 500)).decadeValues()
        assertEquals(listOf(1970, 1980), v.rows.map { it.decade })
        assertEquals(4000L, v.rows[0].totalCents)
        assertEquals(2000L, v.rows[0].averageCents)
        assertEquals(1, v.withoutValue)
    }

    @Test
    fun artistCountriesCountEachRecordOncePerCountry() {
        val groups = stats(
            listOf(
                fact(1, artistCountries = listOf("GB")),
                fact(2, artistCountries = listOf("GB", "IT")),
                fact(3, artistCountries = listOf("")),
                fact(4),
            ),
        ).groups(OverviewDimension.ArtistCountry)
        assertEquals(listOf("" to 2f, "GB" to 2f, "IT" to 1f), groups.map { it.key to it.value })
    }

    @Test
    fun artistNationalityIsOneVerdictPerRecord() {
        val groups = stats(
            listOf(
                fact(1, artistCountries = listOf("IT")),
                fact(2, artistCountries = listOf("IT", "IT", "GB")),
                fact(3, artistCountries = listOf("GB")),
                fact(4, artistCountries = listOf("IT", "GB")),
                fact(5, artistCountries = listOf("")),
            ),
        ).groups(OverviewDimension.ArtistNationality)
        assertEquals(listOf("Italian" to 2f, "Foreign" to 1f, "Mixed" to 1f, "" to 1f), groups.map { it.key to it.value })
    }

    @Test
    fun compactKeepsTheFirstCountriesAndGathersTheRestOnceEach() {
        val records = (1L..6L).map { fact(it, artistCountries = listOf("A$it", "B")) }
        val groups = stats(records + fact(7, artistCountries = listOf(""))).groups(OverviewDimension.ArtistCountry)
        val compact = OverviewStats.compact(groups, top = 2)
        // "B" has 6 records, then one of the A's (1 each, by key); the others are one group counting each record once.
        assertEquals("B", compact[0].key)
        assertEquals(OverviewStats.OTHERS_KEY, compact[2].key)
        assertEquals(5f, compact[2].value)
        assertEquals("", compact.last().key)
        assertEquals(4, compact.size)
    }

    @Test
    fun compactLeavesAShortRankingAlone() {
        val groups = stats(listOf(fact(1, artistCountries = listOf("IT")), fact(2, artistCountries = listOf("GB")))).groups(OverviewDimension.ArtistCountry)
        assertEquals(groups.map { it.key }, OverviewStats.compact(groups).map { it.key })
    }

    @Test
    fun artistStatusCrossesTypeAndEnd() {
        val groups = stats(
            listOf(
                fact(1, artistInfos = listOf(ArtistInfo(type = "Group", ended = true))),
                fact(2, artistInfos = listOf(ArtistInfo(type = "Person"))),
                fact(3, artistInfos = listOf(ArtistInfo(type = "Person", ended = true))),
                fact(4, artistInfos = listOf(ArtistInfo(type = "Orchestra"))),
                fact(5),
            ),
        ).groups(OverviewDimension.ArtistStatus)
        assertEquals(listOf("GroupActive", "GroupEnded", "PersonActive", "PersonEnded", ""), groups.map { it.key })
    }

    @Test
    fun artistFormationGroupsByDecadeOfBirthOrFormation() {
        val groups = stats(
            listOf(
                fact(1, artistInfos = listOf(ArtistInfo(beginYear = 1967))),
                fact(2, artistInfos = listOf(ArtistInfo(beginYear = 1969), ArtistInfo(beginYear = 1981))),
                fact(3),
            ),
        ).groups(OverviewDimension.ArtistFormation)
        assertEquals(listOf("1960" to 2f, "1980" to 1f, "" to 1f), groups.map { it.key to it.value })
    }
}
