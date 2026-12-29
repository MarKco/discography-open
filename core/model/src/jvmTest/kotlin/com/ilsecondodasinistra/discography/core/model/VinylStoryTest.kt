package com.ilsecondodasinistra.discography.core.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import testsupport.orFail

class VinylStoryTest {
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.parse("2026-12-20")

    private fun record(id: Long, added: String, genre: String = "Rock") = RecordSummary(
        key = "$id", releaseId = id, title = "t$id", artist = "a$id", year = 1970 + id.toInt(), originalYear = null, label = "", catalogNumber = "",
        formatDisplay = "LP", formatCategory = FormatCategory.SingleLp, discCount = 1, rating = null, folder = "", genres = listOf(genre), styles = emptyList(),
        dateAdded = "$added 10:00:00", cover = RecordImage("c$id", "t$id", 1, 1), searchText = "",
    )

    private fun listen(id: Long, date: String, weight: Float = 1f, streamed: Boolean = false) = Listen(
        0, id, "$id", LocalDate.parse(date).atTime(21, 0).toInstant(zone).toEpochMilli(), 0, 3_600_000, 3_600_000, weight, manual = false, streamed = streamed,
    )

    private val records = listOf(record(1, "2020-01-01"), record(2, "2026-03-01", "Jazz"), record(3, "2026-05-01"), record(4, "2020-01-01"))
    private val artists = mapOf("1" to listOf(ArtistRef(194, "Various")), "2" to listOf(ArtistRef(20, "Due")), "3" to listOf(ArtistRef(30, "Tre")), "4" to listOf(ArtistRef(40, "Q")))
    private val listens = listOf(
        listen(1, "2026-01-04"), listen(1, "2026-01-11"), listen(1, "2026-02-01"), listen(2, "2026-02-01"), listen(2, "2026-02-02"), listen(4, "2026-02-03", 0.5f),
        listen(4, "2025-06-01"), listen(4, "2025-06-02"), listen(4, "2025-06-03"), listen(4, "2025-06-04"),
        listen(3, "2026-07-01", streamed = true),
    )

    private fun story(year: Int = 2026, span: StorySpan = StorySpan.Year(year), purchases: List<SpendingItem> = emptyList(), streaming: LastfmData? = null, listens: List<Listen> = this.listens, today: LocalDate = this.today) =
        VinylStory.build(span, listens, records, artists, purchases, streaming, zone, today)

    private inline fun <reified T : StorySlide> List<StorySlide>.one(): T = filterIsInstance<T>().singleOrNull().orFail()

    @Test
    fun onlyTheTurntableOfThatYearCounts() {
        val numbers = story().one<StorySlide.Numbers>()
        assertEquals(5.5f, numbers.listens)
        assertEquals(3, numbers.records)
        assertEquals(5, numbers.days)
        assertEquals(3, numbers.streak)
        val top = story().one<StorySlide.TopRecord>()
        assertEquals(1L, top.top.record.releaseId)
        assertEquals(listOf(2L, 4L), top.others.map { it.record.releaseId })
    }

    @Test
    fun variousIsNobodysFavouriteArtist() {
        val artist = story().one<StorySlide.TopArtist>()
        assertEquals("Due", artist.top.artist.name)
        assertEquals(2L, artist.record?.releaseId)
        assertEquals(listOf("Q"), artist.others.map { it.artist.name })
    }

    @Test
    fun theMomentsOfTheYear() {
        val moments = story().one<StorySlide.Moments>()
        assertEquals(12, moments.columns.size)
        assertEquals(listOf(2f, 3.5f, 0f), moments.columns.take(3).map { it.value })
        assertEquals(DayOfWeek.SUNDAY, moments.day)
        assertEquals(DayPart.Evening, moments.part)
        assertEquals(LocalDate.parse("2026-02-01"), moments.recordDay)
        assertEquals(2f, moments.recordDayListens)
        assertTrue(story(2025).none { it is StorySlide.Moments })
    }

    @Test
    fun theRecordsThatArrivedInTheYear() {
        val arrivals = story().one<StorySlide.Arrivals>()
        assertEquals(2, arrivals.count)
        assertEquals(1, arrivals.listened)
        assertEquals(2L, arrivals.favourite?.record?.releaseId)
        assertTrue(story(2025).none { it is StorySlide.Arrivals })
    }

    @Test
    fun theBargainIsAPurchaseOfTheYearWithACertainPrice() {
        fun item(record: RecordSummary, year: Int, paid: Int, review: Set<ReviewFlag> = emptySet()) = SpendingItem(
            record, Purchase(record.key, record.releaseId, PurchaseKind.Purchased, null, PartialDate(year), paid, review), MarketValue(5_000, MarketSource.entries.first(), null, today),
        )
        val items = listOf(item(records[0], 2025, 100), item(records[1], 2026, 1_000), item(records[2], 2026, 500, setOf(ReviewFlag.ApproximatePrice)))
        val bargain = story(purchases = items).one<StorySlide.Bargain>()
        assertEquals(2L, bargain.record.releaseId)
        assertEquals(4_000, bargain.savedCents)
        assertTrue(story().none { it is StorySlide.Bargain })
    }

    @Test
    fun aYearWithoutListensHasNoStoryAndAFinishedOneHasNoLastDay() {
        assertEquals(emptyList<StorySlide>(), story(2024))
        assertFalse(hasStory(listens, StorySpan.Year(2024)))
        assertFalse(hasStory(listOf(listen(3, "2024-07-01", streamed = true)), StorySpan.Year(2024)))
        assertTrue(hasStory(listens, StorySpan.Year(2025)))
        assertEquals(today, story().one<StorySlide.Intro>().until)
        assertNull(story(2025).one<StorySlide.Intro>().until)
        assertNull(story(today = LocalDate.parse("2026-12-31")).one<StorySlide.Intro>().until)
    }

    private fun hasStory(listens: List<Listen>, span: StorySpan) = VinylStory.hasStory(VinylStory.days(listens, zone), span, today)

    @Test
    fun theLastMonthsEndTodayAndBeginTheDayAfter() {
        // 12 months to 2026-12-20 = from 2025-12-21: the listens of June 2025 are out
        assertEquals(5.5f, story(span = StorySpan.LastMonths(12)).one<StorySlide.Numbers>().listens)
        val edge = listOf(listen(1, "2026-09-20"), listen(1, "2026-09-21"), listen(1, "2026-12-20"))
        assertEquals(2f, story(span = StorySpan.LastMonths(3), listens = edge).one<StorySlide.Numbers>().listens)
        assertFalse(hasStory(listens, StorySpan.LastMonths(3)))
        assertNull(story(span = StorySpan.LastMonths(12)).one<StorySlide.Intro>().until)
    }

    @Test
    fun everythingStartsAtTheFirstListenAndHasNoArrivals() {
        val story = story(span = StorySpan.Everything)
        assertEquals(9.5f, story.one<StorySlide.Numbers>().listens)
        assertEquals(LocalDate.parse("2025-06-01"), story.one<StorySlide.Intro>().from)
        assertTrue(story.none { it is StorySlide.Arrivals })
        val moments = story.one<StorySlide.Moments>()
        assertTrue(moments.byYear)
        assertEquals(listOf(4f, 5.5f), moments.columns.map { it.value })
    }

    @Test
    fun aStretchChosenByHandIncludesBothItsDays() {
        val span = StorySpan.Between(LocalDate.parse("2026-01-11"), LocalDate.parse("2026-02-02"))
        val story = story(span = span)
        assertEquals(4f, story.one<StorySlide.Numbers>().listens)
        assertTrue(story.none { it is StorySlide.Arrivals })
        assertEquals(1, story(span = StorySpan.Between(LocalDate.parse("2026-02-01"), LocalDate.parse("2026-03-01"))).one<StorySlide.Arrivals>().count)
    }

    @Test
    fun aPurchaseKnownOnlyByItsYearIsNotInAFewMonths() {
        val item = SpendingItem(records[1], Purchase("2", 2, PurchaseKind.Purchased, null, PartialDate(2026), 1_000, emptySet()), MarketValue(5_000, MarketSource.entries.first(), null, today))
        assertTrue(story(span = StorySpan.LastMonths(12), purchases = listOf(item)).none { it is StorySlide.Bargain })
        assertEquals(4_000, story(purchases = listOf(item)).one<StorySlide.Bargain>().savedCents)
        assertEquals(4_000, story(span = StorySpan.Everything, purchases = listOf(item)).one<StorySlide.Bargain>().savedCents)
    }

    @Test
    fun aSpanSurvivesItsText() {
        val spans = listOf(StorySpan.Year(2026), StorySpan.LastMonths(9), StorySpan.Everything, StorySpan.Between(LocalDate.parse("2026-01-11"), LocalDate.parse("2026-02-02")))
        spans.forEach { assertEquals(it, StorySpan.decode(it.encode())) }
        listOf("", "m", "m0", "x", "2026-02-02_2026-01-11", "2026-02-30_2026-03-01", "12").forEach { assertNull(it, StorySpan.decode(it)) }
    }

    @Test
    fun theStreamingHasItsScreenOnlyWhenThereIsSome() {
        assertTrue(story().none { it is StorySlide.Streaming })
        assertTrue(story(streaming = LastfmData.Empty).none { it is StorySlide.Streaming })
        fun streamed(date: String) = StreamListen(null, "a:x|y", "x", "y", null, LocalDate.parse(date).atTime(9, 0).toEpochSecond(zone), 0, 9, 9, 1f, false, 1_800, estimated = true, hasAlbum = true)
        val data = LastfmData(listOf(streamed("2026-01-05"), streamed("2025-06-01"), streamed("2010-06-01")), 240)
        assertEquals(1_800L, story(streaming = data).one<StorySlide.Streaming>().versus.streamSeconds)
        // Everything = since the turntable has a history: the years of streaming before it would not be a comparison.
        assertEquals(3_600L, story(span = StorySpan.Everything, streaming = data).one<StorySlide.Streaming>().versus.streamSeconds)
    }
}
