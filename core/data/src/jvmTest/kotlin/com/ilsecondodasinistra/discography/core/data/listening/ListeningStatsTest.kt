package com.ilsecondodasinistra.discography.core.data.listening

import testsupport.orFail
import com.ilsecondodasinistra.discography.core.model.ArtistRef
import com.ilsecondodasinistra.discography.core.model.FormatCategory
import com.ilsecondodasinistra.discography.core.model.Listen
import com.ilsecondodasinistra.discography.core.model.ListeningCuriosity
import com.ilsecondodasinistra.discography.core.model.GenderVerdict
import com.ilsecondodasinistra.discography.core.model.ListeningStats
import com.ilsecondodasinistra.discography.core.model.LiveState
import com.ilsecondodasinistra.discography.core.model.liveShare
import com.ilsecondodasinistra.discography.core.model.femaleShare
import com.ilsecondodasinistra.discography.core.model.Nationality
import com.ilsecondodasinistra.discography.core.model.OverviewStats
import com.ilsecondodasinistra.discography.core.model.italianShare
import com.ilsecondodasinistra.discography.core.model.forgottenRecords
import com.ilsecondodasinistra.discography.core.model.listeningYears
import com.ilsecondodasinistra.discography.core.model.rotating
import com.ilsecondodasinistra.discography.core.model.yearInFocus
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.StatsGrouping
import com.ilsecondodasinistra.discography.core.model.StatsMeasure
import com.ilsecondodasinistra.discography.core.model.StatsPeriod
import com.ilsecondodasinistra.discography.core.model.TrendBy
import com.ilsecondodasinistra.discography.core.model.TrendScale
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class ListeningStatsTest {

    private val zone = ZoneOffset.UTC
    private val today = LocalDate.parse("2026-10-02")

    private fun record(id: Long, year: Int, genres: List<String>) = RecordSummary(
        key = "$id", releaseId = id, title = "t$id", artist = "a$id", year = year, originalYear = null,
        label = "L$id", catalogNumber = "", formatDisplay = "LP", formatCategory = FormatCategory.SingleLp,
        discCount = 1, rating = null, folder = "F", genres = genres, styles = emptyList(),
        dateAdded = "2020-01-01 00:00:00", cover = null, searchText = "",
    )

    private fun listen(id: Long, date: String, weight: Float = 1f) = Listen(
        id = 0, releaseId = id, instanceKey = "$id",
        startedAt = LocalDate.parse(date).atTime(20, 0).toInstant(zone).toEpochMilli(),
        endedAt = 0, listenedMs = (weight * 3_600_000).toLong(), durationMs = 3_600_000, weight = weight, manual = false,
    )

    private val records = listOf(record(1, 1975, listOf("Jazz", "Funk")), record(2, 1984, listOf("Rock")), record(3, 1991, listOf("Rock")))
    private val stats = ListeningStats(
        listens = listOf(
            listen(1, "2026-09-29"), listen(1, "2026-09-30", 0.5f), listen(2, "2026-10-01"), listen(2, "2026-10-02"),
            listen(2, "2025-01-10"),
        ),
        records = records,
        mainArtists = mapOf("1" to listOf(ArtistRef(10, "Ten")), "2" to listOf(ArtistRef(20, "Twenty"))),
        zone = zone,
        today = today,
    )

    @Test
    fun `kpis follow the period, streaks are all time`() {
        val kpis = stats.kpis(StatsPeriod.Days30)
        assertEquals(3.5f, kpis.listens, 0.001f)
        assertEquals(2, kpis.records)
        assertEquals(2f / 3, kpis.collectionShare, 0.001f)
        assertEquals(4, kpis.currentStreak)
        assertEquals(4, kpis.bestStreak)
        assertEquals(4.5f, stats.kpis(StatsPeriod.All).listens, 0.001f)
    }

    @Test
    fun `trend splits months in top artists and the rest`() {
        val trend = stats.trend(TrendBy.Artist, StatsMeasure.Listens, 1)
        assertEquals(22, trend.starts.size)
        assertEquals(listOf("Twenty"), trend.series.map { it.label })
        assertEquals(3f, trend.series.single().total, 0.001f)
        assertEquals(1.5f, trend.others.orFail().sum(), 0.001f)
        assertEquals(4.5f, trend.totals.sum(), 0.001f)
        assertEquals(0f, trend.totals[1], 0.001f)
        assertEquals(null, stats.trend(TrendBy.Artist, StatsMeasure.Listens, 5).others)
    }

    @Test
    fun `trend scale follows the length of the history`() {
        assertEquals(TrendScale.Day, TrendScale.auto(30))
        assertEquals(TrendScale.Week, TrendScale.auto(200))
        assertEquals(TrendScale.Month, TrendScale.auto(600))
        assertEquals(TrendScale.Month, stats.trend(TrendBy.Artist, StatsMeasure.Listens, 5).scale)
        val short = ListeningStats(
            listens = listOf(listen(1, "2026-09-20"), listen(2, "2026-09-21"), listen(2, "2026-10-02")),
            records = records, mainArtists = mapOf("1" to listOf(ArtistRef(10, "Ten")), "2" to listOf(ArtistRef(20, "Twenty"))),
            zone = zone, today = today,
        )
        val days = short.trend(TrendBy.Artist, StatsMeasure.Listens, 5)
        assertEquals(TrendScale.Day, days.scale)
        assertEquals(13, days.starts.size)
        // a day counts the listens of the 7 days up to it
        assertEquals(1f, days.totals[0], 0.001f)
        assertEquals(2f, days.totals[1], 0.001f)
        assertEquals(2f, days.totals[6], 0.001f)
        assertEquals(1f, days.totals[7], 0.001f)
        assertEquals(0f, days.totals[8], 0.001f)
        assertEquals(1f, days.totals[12], 0.001f)
        val weeks = short.trend(TrendBy.Artist, StatsMeasure.Listens, 5, TrendScale.Week)
        assertEquals(listOf("2026-09-14", "2026-09-21", "2026-09-28"), weeks.starts.map { it.toString() })
        assertEquals(listOf(1f, 1f, 1f), weeks.totals)
    }

    @Test
    fun `trend by record uses titles and a record with two artists counts in both`() {
        val byRecord = stats.trend(TrendBy.Record, StatsMeasure.Hours, 5)
        assertEquals(listOf("t2", "t1"), byRecord.series.map { it.label })
        val shared = ListeningStats(
            listens = listOf(listen(1, "2026-10-01")), records = records,
            mainArtists = mapOf("1" to listOf(ArtistRef(10, "Ten"), ArtistRef(11, "Eleven"))), zone = zone, today = today,
        ).trend(TrendBy.Artist, StatsMeasure.Listens, 5)
        assertEquals(2, shared.series.size)
        assertEquals(2f, shared.totals.last(), 0.001f)
    }

    @Test
    fun `live slices follow the live state of the records, listened or in the collection`() {
        val live = records.map { if (it.releaseId == 2L) it.copy(live = LiveState.Live) else if (it.releaseId == 3L) it.copy(live = LiveState.Partial) else it }
        val s = ListeningStats(
            listens = listOf(listen(1, "2026-09-29"), listen(2, "2026-10-01"), listen(2, "2026-10-02"), listen(3, "2026-10-02", 0.5f)),
            records = live, mainArtists = emptyMap(), zone = zone, today = today,
        )
        val byRecords = s.liveSlices(StatsPeriod.All, byListens = false).associate { it.live to it.value }
        assertEquals(mapOf(LiveState.None to 1f, LiveState.Partial to 1f, LiveState.Live to 1f), byRecords)
        val byListens = s.liveSlices(StatsPeriod.All, byListens = true).associate { it.live to it.value }
        assertEquals(mapOf(LiveState.None to 1f, LiveState.Partial to 0.5f, LiveState.Live to 2f), byListens)
        assertEquals(mapOf(LiveState.None to 1f, LiveState.Partial to 1f, LiveState.Live to 1f), s.collectionLiveSlices().associate { it.live to it.value })
        assertEquals(1f / 3, liveShare(s.collectionLiveSlices()).orFail(), 0.001f)
        assertEquals(null, liveShare(emptyList()))
    }

    @Test
    fun `multi genre records count in each genre`() {
        val genres = stats.groups(StatsGrouping.Genre, StatsMeasure.Listens, StatsPeriod.All).associate { it.key to it.value }
        assertEquals(mapOf("Rock" to 3f, "Jazz" to 1.5f, "Funk" to 1.5f), genres)
    }

    @Test
    fun `months include empty ones within the period`() {
        val months = stats.groups(StatsGrouping.Month, StatsMeasure.Listens, StatsPeriod.All)
        assertEquals("2025-01", months.first().key)
        assertEquals("2026-10", months.last().key)
        assertEquals(22, months.size)
        assertEquals(2f, months.last().value, 0.001f)
    }

    @Test
    fun `top artists and records`() {
        assertEquals(listOf("Twenty", "Ten"), stats.topArtists(StatsPeriod.All, StatsMeasure.Listens, 5).map { it.artist.name })
        assertEquals(listOf(2L, 1L), stats.records(StatsPeriod.All, StatsMeasure.Listens).map { it.record.releaseId })
    }

    @Test
    fun `group records count only the listens of the group`() {
        val october = stats.groupRecords(StatsGrouping.Month, "2026-10", StatsMeasure.Listens, StatsPeriod.All)
        assertEquals(listOf(2L), october.map { it.record.releaseId })
        assertEquals(2f, october.single().listens, 0.001f)
        val jazz = stats.groupRecords(StatsGrouping.Genre, "Jazz", StatsMeasure.Listens, StatsPeriod.All)
        assertEquals(1.5f, jazz.single().listens, 0.001f)
    }

    @Test
    fun `least listened goes from the fewest listens up`() {
        assertEquals(listOf("1", "2"), stats.leastListened(StatsPeriod.All, 10).map { it.record.key })
        assertEquals(listOf("1"), stats.leastListened(StatsPeriod.All, 1).map { it.record.key })
        // The never listened record is not part of it: it has no listens to rank.
        assertEquals(false, stats.leastListened(StatsPeriod.All, 10).any { it.record.key == "3" })
    }

    @Test
    fun `curiosities describe the history`() {
        val c = stats.curiosities()
        assertEquals(ListeningCuriosity.MostListened(records[1], 3f), c[0])
        assertEquals(ListeningCuriosity.Hours(4.5f), c[1])
        assertEquals(ListeningCuriosity.TopArtist(ArtistRef(20, "Twenty"), 3f), c[2])
        assertEquals(ListeningCuriosity.TopDecade(1980), c[3])
        assertEquals(ListeningCuriosity.BestStreak(4), c[4])
        assertEquals(ListeningCuriosity.CollectionShare(66), c[5])
        assertEquals(ListeningCuriosity.NeverListened(records[2], LocalDate.parse("2020-01-01")), c[6])
    }

    @Test
    fun `no curiosities without listens`() {
        assertEquals(emptyList<ListeningCuriosity>(), ListeningStats(emptyList(), records, emptyMap(), zone, today).curiosities())
    }

    @Test
    fun `forgotten records start with the never listened, then the longest ago`() {
        val forgotten = forgottenRecords(records, stats.listens(StatsPeriod.All), zone)
        assertEquals(listOf("3", "1", "2"), forgotten.map { it.record.key })
        assertEquals(null, forgotten[0].lastListen)
        assertEquals(LocalDate.parse("2026-09-30"), forgotten[1].lastListen)
    }

    @Test
    fun `rotating moves with the day and with Altri`() {
        val items = listOf(1, 2, 3, 4, 5)
        assertEquals(listOf(1, 2), items.rotating(day = 0, presses = 0, count = 2))
        assertEquals(listOf(3, 4), items.rotating(day = 0, presses = 1, count = 2))
        assertEquals(listOf(5, 1), items.rotating(day = 0, presses = 2, count = 2))
        assertEquals(emptyList<Int>(), emptyList<Int>().rotating(3, 1, 2))
    }

    @Test
    fun `year in focus falls back to last year while this one is almost empty`() {
        val lastYear = listOf(listen(1, "2025-03-01"))
        assertEquals(2025, yearInFocus(lastYear, today, zone))
        val thisYear = (1..5).map { listen(1, "2026-0$it-10") }
        assertEquals(2026, yearInFocus(lastYear + thisYear, today, zone))
        assertEquals(2026, yearInFocus(emptyList(), today, zone))
        assertEquals(listOf(2026, 2025), listeningYears(lastYear + thisYear, zone))
    }

    @Test
    fun paceAndRecentListens() {
        assertEquals(1f, stats.listensToday(), 0.001f)
        // Monday 28 September to Friday 2 October.
        assertEquals(3.5f, stats.listensThisWeek(), 0.001f)
        assertEquals(3.5f / 30, stats.averagePerDay(StatsPeriod.Days30), 0.001f)
        // 2025-01-10 to 2026-10-02 is 630 days, both ends counted: 631.
        assertEquals(4.5f / 631, stats.averagePerDay(StatsPeriod.All), 0.0001f)
        assertEquals(1, stats.neverListenedCount())
    }

    private val nationalities = mapOf(1L to Nationality.Italian, 2L to Nationality.Foreign) // record 3 is unknown

    @Test
    fun `nationality slices count the records of the period or their listens, in a fixed order`() {
        val records = stats.nationalitySlices(StatsPeriod.Days30, nationalities, byListens = false)
        assertEquals(listOf(Nationality.Italian to 1f, Nationality.Foreign to 1f), records.map { it.nationality to it.value })
        val listens = stats.nationalitySlices(StatsPeriod.All, nationalities, byListens = true)
        assertEquals(listOf(Nationality.Italian to 1.5f, Nationality.Foreign to 3f), listens.map { it.nationality to it.value })
    }

    @Test
    fun `the collection slices count every copy, including the never listened ones`() {
        val slices = stats.collectionNationalitySlices(nationalities)
        assertEquals(listOf(Nationality.Italian to 1f, Nationality.Foreign to 1f, Nationality.Unknown to 1f), slices.map { it.nationality to it.value })
    }

    @Test
    fun `italian share leaves the unknown ones out`() {
        val slices = stats.collectionNationalitySlices(nationalities)
        assertEquals(0.5f, italianShare(slices).orFail(), 0.001f)
        assertEquals(null, italianShare(stats.nationalitySlices(StatsPeriod.All, emptyMap(), byListens = false)))
    }

    @Test
    fun `country slices count a record in each country, gather the tail and keep the unknown apart`() {
        val countries = mapOf(1L to listOf("IT", "GB"), 2L to listOf("GB"), 3L to listOf(""))
        val all = stats.countrySlices(StatsPeriod.All, countries, byListens = false)
        assertEquals(listOf("GB" to 2f, "IT" to 1f), all.map { it.key to it.value })
        // top = 1: IT goes in "Altri"; record 3 was never listened, so there is no unknown slice.
        val compact = stats.countrySlices(StatsPeriod.All, countries, byListens = true, top = 1)
        assertEquals(listOf("GB" to 4.5f, OverviewStats.OTHERS_KEY to 1.5f), compact.map { it.key to it.value })
    }

    private val verdicts = mapOf(1L to GenderVerdict.Female, 2L to GenderVerdict.Male) // record 3 is unknown

    @Test
    fun `the collection gender slices count every copy and the female share leaves the unknown out`() {
        val slices = stats.collectionGenderSlices(verdicts)
        assertEquals(listOf(GenderVerdict.Male to 1f, GenderVerdict.Female to 1f, GenderVerdict.Unknown to 1f), slices.map { it.verdict to it.value })
        assertEquals(0.5f, femaleShare(slices).orFail(), 0.001f)
        assertEquals(null, femaleShare(stats.genderSlices(StatsPeriod.All, emptyMap(), byListens = false)))
    }
}
