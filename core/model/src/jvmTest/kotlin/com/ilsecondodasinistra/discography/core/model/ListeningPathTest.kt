package com.ilsecondodasinistra.discography.core.model

import testsupport.orFail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ListeningPathTest {
    private fun record(id: Long, original: String?, genre: String = "Rock", style: String = "Prog Rock") = RecordSummary(
        key = "$id", releaseId = id, title = "T$id", artist = "A$id", year = null,
        originalYear = original?.take(4)?.toInt(), label = "", catalogNumber = "", formatDisplay = "LP",
        formatCategory = FormatCategory.SingleLp, discCount = 1, rating = null, folder = "", genres = listOf(genre),
        styles = listOf(style), dateAdded = "2020-01-01", originalReleased = original, cover = null, searchText = "",
    )

    private fun main(release: Long, id: Long) = SeparationLink(release, id, "P$id", "", true)
    private fun credit(release: Long, id: Long, role: String) = SeparationLink(release, id, "P$id", role, false)

    // Release 1 (artist 1) and 2 (artist 2) share Parsons (50, a technician on 1 and producer on 2); 2 and 3 share the year 1973;
    // 3 and 4 share artist 4 as main artist on 4 and bass player on 3; 5 has the same main artist as 1.
    private val records = listOf(
        record(1, "1973-03-01"), record(2, "1977-06-01"), record(3, "1977-09-01"), record(4, "1990"), record(5, "1981", genre = "Jazz"), record(6, null),
    )
    private val links = listOf(
        main(1, 1), credit(1, 50, "Engineer"),
        main(2, 2), credit(2, 50, "Producer"),
        main(3, 3), credit(3, 4, "Bass"),
        main(4, 4),
        main(5, 1),
        main(6, 6),
    )
    private val engine = PathEngine(PathData(records, links))

    @Test
    fun aStepGoesToARelatedRecordOfAnotherArtistWithItsReason() {
        val step = engine.next(listOf(1), PathFilter(), Random(1)).orFail()
        assertEquals(2L, step.releaseId)
        val person = step.reasons.filterIsInstance<PathReason.Person>().single()
        assertEquals(50L, person.personId)
        assertEquals(listOf("Engineer"), person.fromRoles)
        assertEquals(listOf("Producer"), person.toRoles)
    }

    @Test
    fun theSameMainArtistIsNeverTheNextOne() {
        // 5 is also by artist 1: nothing but 2 can follow 1, whatever the draw.
        repeat(50) { seed -> assertEquals(2L, engine.next(listOf(1), PathFilter(), Random(seed)).orFail().releaseId) }
    }

    @Test
    fun aRecordAlreadyOnThePathIsNotRepeatedAndThePathCanRunOut() {
        assertNull(engine.next(listOf(1, 2), PathFilter(PathScope.People), Random(1)))
        assertEquals(listOf(1L, 2L, 3L), engine.extend(listOf(1), 5, PathFilter(), Random(3)).take(3))
    }

    @Test
    fun aBandMemberLinksTheirSoloRecord() {
        val step = engine.next(listOf(3), PathFilter(PathScope.Musicians), Random(1)).orFail()
        assertEquals(4L, step.releaseId)
        assertTrue(step.reasons.single() is PathReason.Person)
    }

    @Test
    fun musiciansScopeDropsTechnicalCredits() {
        // 1 and 2 are joined only by an engineer on one side: Musicians refuses it, People accepts it.
        assertNull(engine.next(listOf(1), PathFilter(PathScope.Musicians), Random(1)))
        assertEquals(2L, engine.next(listOf(1), PathFilter(PathScope.People), Random(1)).orFail().releaseId)
    }

    @Test
    fun datesLinkOnlyInAnyScope() {
        val reasons = engine.explain(2, 3, PathScope.Any)
        assertEquals("1977", reasons.filterIsInstance<PathReason.SameDate>().single().date.take(4))
        assertTrue(engine.explain(2, 3, PathScope.People).isEmpty())
    }

    @Test
    fun theSameMonthIsStrongerThanTheSameYear() {
        val sameMonth = PathReason.SameDate("1977-06")
        assertTrue(sameMonth.weight > PathReason.SameDate("1977").weight)
        assertTrue(PathReason.SameDate("1977-06-12").weight > sameMonth.weight)
    }

    @Test
    fun filtersKeepOtherRecordsOut() {
        val onlyJazz = PathFilter(genres = setOf("Jazz"))
        assertEquals(listOf(5L), engine.accepted(onlyJazz).map { it.releaseId })
        assertNull(engine.next(listOf(4), onlyJazz, Random(1)))
    }

    @Test
    fun nationalityFilterUsesTheMainArtistsCountries() {
        val italian = PathEngine(PathData(records, links, releaseCountries = mapOf(1L to listOf("IT"), 2L to listOf("GB"))))
        assertEquals(listOf(1L), italian.accepted(PathFilter(nationalities = setOf(Nationality.Italian))).map { it.releaseId })
        assertEquals(listOf(2L), italian.accepted(PathFilter(nationalities = setOf(Nationality.Foreign))).map { it.releaseId })
    }

    @Test
    fun recentlyListenedRecordsCanBeSkipped() {
        val now = 100L * 86_400_000
        val data = PathData(records, links, lastListened = mapOf(1L to now - 3 * 86_400_000L, 2L to now - 40 * 86_400_000L))
        val e = PathEngine(data)
        assertFalse(1L in e.accepted(PathFilter(notListenedDays = 7), now).map { it.releaseId })
        assertTrue(2L in e.accepted(PathFilter(notListenedDays = 7), now).map { it.releaseId })
        assertFalse(2L in e.accepted(PathFilter(notListenedDays = 90), now).map { it.releaseId })
        assertEquals(setOf(3L, 4L, 5L, 6L), e.accepted(PathFilter(notListenedDays = 0), now).map { it.releaseId }.toSet())
    }

    @Test
    fun theSameSongAndItsWriterLinkRecords() {
        val songs = listOf(
            PathSong(1, "Wish You Were Here", listOf(7L to "P7")), PathSong(4, "Wish You Were Here (Live)", listOf(7L to "P7")),
            PathSong(1, "Intro"), PathSong(4, "Intro"),
        )
        val e = PathEngine(PathData(records, links, songs))
        val reasons = e.explain(1, 4)
        assertTrue(reasons.any { it is PathReason.SameSong })
        assertTrue(reasons.any { it is PathReason.SameWriter })
        // "Intro" is too generic to count: only one song reason.
        assertEquals(1, reasons.count { it is PathReason.SameSong })
    }

    @Test
    fun changeKeepsTheHeadAndReplacesTheStep() {
        val path = listOf(2L, 3L, 4L)
        val data = PathData(
            records + record(7, "1977-01", genre = "Folk"),
            links + main(7, 7),
        )
        val e = PathEngine(data)
        val folk = PathFilter(genres = setOf("Folk"))
        val changed = e.change(path, 1, folk, Random(5), keep = 0).orFail()
        assertEquals(2L, changed[0])
        assertEquals(7L, changed[1])
        assertEquals(2, changed.size)
        // The only other related record has been tried: nothing to change to.
        assertNull(e.change(path, 1, folk, Random(5), tried = setOf(7L)))
    }

    @Test
    fun startPicksAmongTheAcceptedRecords() {
        repeat(20) { assertEquals(5L, engine.start(PathFilter(genres = setOf("Jazz")), Random(it))) }
        assertNull(engine.start(PathFilter(genres = setOf("Blues")), Random(1)))
    }

    @Test
    fun optionsAreDifferentRecordsOrFewerWhenTheRoadRunsOut() {
        val data = PathData(records + record(7, "1977-02"), links + main(7, 7))
        val e = PathEngine(data)
        val two = e.options(listOf(2L), PathFilter(), Random(1))
        assertEquals(2, two.size)
        assertEquals(2, two.map { it.releaseId }.toSet().size)
        assertTrue(two.none { it.releaseId == 2L })
        // From 1 only 2 is related (5 has the same artist): one option.
        assertEquals(listOf(2L), engine.options(listOf(1L), PathFilter(), Random(1)).map { it.releaseId })
        assertTrue(engine.options(listOf(6L), PathFilter(PathScope.People), Random(1)).isEmpty())
    }

    @Test
    fun moodFilterKeepsOnlyRecordsWithThatMood() {
        val data = PathData(records, links, moods = mapOf(1L to listOf(Mood.Calm), 2L to listOf(Mood.Party, Mood.Calm), 3L to listOf(Mood.Energetic)))
        val e = PathEngine(data)
        assertEquals(setOf(1L, 2L), e.accepted(PathFilter(moods = setOf(Mood.Calm))).map { it.releaseId }.toSet())
        assertEquals(setOf(2L, 3L), e.accepted(PathFilter(moods = setOf(Mood.Party, Mood.Energetic))).map { it.releaseId }.toSet())
    }

    // The radar: 1 is the center (Jazz / Bebop, 1970). 2 shares a bass player and the year range, 3 only a sound engineer, 4 only genre and style, 5 nothing at all.
    private val radarRecords = listOf(
        record(1, "1970", "Jazz", "Bebop"), record(2, "1971", "Rock", "Prog Rock"), record(3, "1995", "Pop", "Synth-pop"),
        record(4, "1998", "Jazz", "Bebop"), record(5, "2010", "Folk", "Country"),
    )
    private val radarLinks = listOf(
        main(1, 1), credit(1, 40, "Bass"), main(2, 2), credit(2, 40, "Bass"),
        main(3, 3), credit(3, 60, "Engineer"), credit(1, 60, "Engineer"),
        main(4, 4), main(5, 5),
    )
    private val radarEngine = PathEngine(PathData(radarRecords, radarLinks))

    @Test
    fun theRadarListsRelatedRecordsNearestFirstAndLeavesOutTheUnrelatedAndTheCenter() {
        val radar = radarEngine.radar(1, PathFilter())
        val ids = radar.ships.map { it.releaseId }
        assertEquals(listOf(2L, 4L, 3L), ids)
        assertFalse(1L in ids)
        assertFalse(5L in ids)
        assertEquals(listOf(0, 1, 2), radar.ships.map { it.rank })
        assertEquals(radar.ships.sortedByDescending { it.closeness }, radar.ships)
    }

    @Test
    fun eachShipSitsInTheSectorOfWhatItOwesItsClosenessTo() {
        val bySector = radarEngine.radar(1, PathFilter()).ships.associate { it.releaseId to it.sector }
        assertEquals(RadarSector.Players, bySector.getValue(2))
        assertEquals(RadarSector.Genre, bySector.getValue(4))
        assertEquals(RadarSector.Technicians, bySector.getValue(3))
    }

    @Test
    fun theRadarOnlyHoldsRecordsThatPassTheFilter() {
        val onlyJazz = radarEngine.radar(1, PathFilter(genres = setOf("Jazz")))
        assertEquals(listOf(4L), onlyJazz.ships.map { it.releaseId })
    }

    @Test
    fun theOrbitGrowsFromTheMinimumToEveryRecord() {
        assertEquals(5, PathRadar.insideCount(5, 0))
        assertEquals(PathRadar.MIN_INSIDE, PathRadar.insideCount(400, 0))
        assertEquals(400, PathRadar.insideCount(400, PathFilter.ORBIT_FULL))
        val sizes = (0..PathFilter.ORBIT_FULL step 50).map { PathRadar.insideCount(400, it) }
        assertEquals(sizes.sorted(), sizes)
        assertTrue(sizes.all { it in PathRadar.MIN_INSIDE..400 })
        assertEquals(PathRadar.insideCount(radarEngine.radar(1, PathFilter()).ships.size, 300), radarEngine.radar(1, PathFilter(orbit = 300)).insideCount)
    }

    // 1 is the center; 2..16 share a style with it (near), 17..31 only the bass player (far): both groups are linked by the same person.
    private val crowdRecords = listOf(record(1, "1970", "Jazz", "Bebop")) +
        (2L..16L).map { record(it, "1970", "Jazz", "Bebop") } + (17L..31L).map { record(it, "1970", "Rock", "Prog Rock") }
    private val crowdLinks = (1L..31L).flatMap { listOf(main(it, 100 + it), credit(it, 7, "Bass")) }
    private val crowd = PathEngine(PathData(crowdRecords, crowdLinks))

    @Test
    fun aNarrowOrbitKeepsThePathAmongTheNearestRecords() {
        val near = (2L..16L).toSet()
        repeat(60) { seed ->
            val step = crowd.next(listOf(1), PathFilter(orbit = 0), Random(seed)).orFail()
            assertTrue("seed $seed went to ${step.releaseId}", step.releaseId in near)
        }
        val wide = (0 until 200).map { seed -> crowd.next(listOf(1), PathFilter(), Random(seed)).orFail().releaseId }.toSet()
        assertTrue(wide.any { it > 16 })
    }

    @Test
    fun theOrbitIsAroundTheFirstRecordWhateverTheLastOneIs() {
        val path = crowd.extend(listOf(1), 12, PathFilter(orbit = 0), Random(5))
        assertTrue(path.size > 3)
        assertTrue(path.drop(1).all { it in 2L..16L })
    }

    @Test
    fun startingARecordIgnoresTheOrbit() {
        assertEquals(setOf(1L), setOf(crowd.start(PathFilter(orbit = 0), Random(1), avoid = (2L..31L).toSet())))
    }

    @Test
    fun orbitForIsTheInverseOfInsideCount() {
        listOf(30, 40, 100, 250).forEach { want ->
            val orbit = PathRadar.orbitFor(600, want)
            val got = PathRadar.insideCount(600, orbit)
            assertTrue("wanted $want got $got", kotlin.math.abs(got - want) <= 2)
        }
        assertEquals(PathFilter.ORBIT_FULL, PathRadar.orbitFor(600, 600))
        assertEquals(PathFilter.ORBIT_FULL, PathRadar.orbitFor(8, 5))
        assertEquals(0, PathRadar.orbitFor(600, 5))
    }

    @Test
    fun theLinkBetweenTwoRecordsSaysHowMuchAndWhy() {
        val link = radarEngine.link(1, 2)
        assertTrue(link.total > radarEngine.link(1, 5).total)
        assertTrue(link.parts.getValue(RadarSector.Players) > 0.0)
        assertEquals(40L, link.reasons.filterIsInstance<PathReason.Person>().single().personId)
        // 5 has nothing in common with 1: no closeness at all, no reason.
        val none = radarEngine.link(1, 5)
        assertEquals(0.0, none.parts.getValue(RadarSector.Players), 0.0)
        assertTrue(none.reasons.isEmpty())
        // The link is the same one the radar ranked by.
        assertEquals(radarEngine.radar(1, PathFilter()).ships.first { it.releaseId == 2L }.closeness, link.total, 1e-9)
    }

    @Test
    fun relativeClosenessIsAShareOfTheNearestShip() {
        val radar = radarEngine.radar(1, PathFilter())
        assertEquals(1.0, radar.relative(radar.ships.first()), 1e-9)
        assertTrue(radar.ships.all { radar.relative(it) in 0.0..1.0 })
        assertTrue(radar.relative(radar.ships.last()) < 1.0)
    }

    @Test
    fun shipsAreSpreadAroundTheWholeCircle() {
        val radar = crowd.radar(1, PathFilter())
        val angles = radar.ships.map { kotlin.math.atan2(radarPositionOf(it, radar).y, radarPositionOf(it, radar).x) }
        // Thirty ships in the four quadrants: none of them is left empty.
        val quadrants = angles.map { (((it + Math.PI) / (Math.PI / 2)).toInt()).coerceIn(0, 3) }.toSet()
        assertEquals(4, quadrants.size)
    }

    // The layout lives in core:ui; this repeats its rule (golden angle by rank) to check the ships don't pile up on one side.
    private fun radarPositionOf(ship: RadarShip, radar: PathRadar): Pair2 {
        val turn = (((radar.center * 2654435761L) and 0xFFFFL) / 65535.0) * 2 * Math.PI
        val angle = turn + ship.rank * 2.399963
        return Pair2(kotlin.math.cos(angle), kotlin.math.sin(angle))
    }

    private data class Pair2(val x: Double, val y: Double)
}
