package com.ilsecondodasinistra.discography.core.model

import testsupport.orFail
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizGeneratorTest {
    private val instrumentOf = listOf("Guitar", "Drums", "Bass", "Piano", "Vocals [Lead]", "Saxophone", "Acoustic Guitar")

    private fun summary(id: Long, title: String, artist: String, year: Int, date: String?, genre: String, tracks: List<String>) = RecordSummary(
        key = "$id", releaseId = id, title = title, artist = artist, year = year, originalYear = year, label = "Label ${id % 7}", catalogNumber = "", formatDisplay = "LP",
        formatCategory = FormatCategory.SingleLp, discCount = 1, rating = null, folder = "", genres = listOf(genre), styles = emptyList(), dateAdded = "%d-%02d-%02d 12:00:00".format(2010 + id * 7 % 13, 1 + id % 12, 1 + id % 27),
        originalReleased = date, cover = RecordImage("images/$id.webp", "images/${id}_t.webp", 600, 600), searchText = "", trackTitles = tracks,
    )

    /** 60 releases in 24 years over eight decades (two or three records a year), 12 artists, 5 genres and labels, 15 musicians who play on a release when (release + musician) % (3 + musician % 4) == 0 (so they play on different numbers of records), six producers. */
    private val records = (1L..60L).map { i ->
        val year = 1950 + 10 * (i % 8).toInt() + (i % 3).toInt()
        val date = when (i % 3) { 0L -> "$year-%02d-%02d".format(1 + i % 12, 1 + i % 28); 1L -> "$year-%02d".format(1 + i % 12); else -> "$year" }
        summary(i, "Album $i", "Artist ${i % 12}", year, date, listOf("Rock", "Rock", "Jazz", "Folk", "Pop", "Blues")[(i % 6).toInt()], (1..8).map { "Song $i-$it" } + listOf("Blues", "Intro (Live)"))
    }

    private val links = buildList {
        records.forEach { r -> add(SeparationLink(r.releaseId, 1000 + r.releaseId % 12, r.artist, "", true)) }
        for (p in 1L..15L) for (r in 1L..60L) if ((r + p) % (3 + p % 4) == 0L) add(SeparationLink(r, p, "Musician $p", instrumentOf[(p % instrumentOf.size).toInt()], false))
        // Producers and technicians are not players.
        for (r in 1L..60L) add(SeparationLink(r, 500 + r % 6, "Producer ${r % 6}", "Producer, Guitar Technician", false))
    }

    private val artistCountry = listOf("IT", "GB", "US", "FR", "DE", "JP")

    /** Durations, label, country, main artist (with origin and birth year) and Discogs numbers for each record. */
    private val facts = records.map { r ->
        val artist = r.releaseId % 12
        RecordFacts(
            record = r,
            country = listOf("Italy", "UK", "US", "Europe", "Germany")[(r.releaseId % 5).toInt()],
            durationMs = (30 + r.releaseId * 7 % 41) * 60_000,
            durationEstimated = r.releaseId % 7 == 0L,
            trackCount = (8 + r.releaseId % 9).toInt(),
            labels = listOf(r.label),
            artists = listOf(ArtistRef(1000 + artist, r.artist)),
            artistInfos = listOf(ArtistInfo(country = artistCountry[(artist % 6).toInt()], type = if (artist % 2 == 0L) "Person" else "Group", beginYear = 1930 + (artist * 7).toInt())),
            community = Community(rating = 3.0 + r.releaseId % 20 / 10.0, ratingCount = 50, have = (100 + r.releaseId * 13 % 997).toInt(), want = (50 + r.releaseId * 29 % 811).toInt()),
        )
    }

    private val bands = (0L..11L).associate { 1000 + it to ArtistMembers("Artist $it", listOf("Member ${it}a", "Member ${it}b", "Member ${it}c", "Member ${it}d")) }

    private val utc = java.time.ZoneOffset.UTC

    /** Releases 1–30 played 1–5 times each (one a day from 2026-09-01, so every weekday gets some); 31–60 never. */
    private val listens = (1L..30L).flatMap { r ->
        (1..(r % 5 + 1).toInt()).map { n ->
            val at = java.time.LocalDate.of(2026, 9, 1).plusDays(r * 3 + n).atTime(20, 0).toInstant(utc).toEpochMilli()
            Listen(id = r * 10 + n, releaseId = r, instanceKey = "$r", startedAt = at, endedAt = at + 2_400_000, listenedMs = 2_400_000, durationMs = 2_400_000, weight = if (n == 3) 0.5f else 1f, manual = false)
        }
    }

    /** Every copy bought in a shop (five of them) for 5–95 euro some year 2010–2021, worth 8–78 euro on Discogs. */
    private val money = records.associate { r ->
        val i = r.releaseId
        r.key to CopyMoney(
            Purchase(r.key, i, PurchaseKind.Purchased, Shop(i % 5, "Shop ${i % 5}"), PartialDate(2010 + (i % 12).toInt(), 1 + (i % 12).toInt()), (500 + i * 137 % 9000).toInt(), emptySet()),
            MarketValue((800 + i * 91 % 7000).toInt(), MarketSource.Suggested, null, java.time.LocalDate.of(2026, 10, 1)),
        )
    }

    /** Ten lines for each of the first five tracks of every release; track 1 of records 1 and 2 have the very same text (a song on two records). */
    private val lyrics = records.flatMap { r ->
        (1..5).map { k ->
            val shared = k == 1 && r.releaseId <= 2
            QuizLyrics(r.releaseId, "A$k", "Song ${r.releaseId}-$k", (1..10).map { n -> if (shared) "shared words number $n of the old tune" else "words number $n of the tale ${r.releaseId} and $k" })
        }
    }

    private val data = QuizData(records, links, facts, bands, listens, money, utc, birthYear = 1982, lyrics = lyrics)

    private fun questions(type: QuizType, seeds: Int = 150): List<QuizQuestion> =
        (0 until seeds).mapNotNull { QuizGenerator.generate(type, data, Random(it)) }

    private fun record(item: QuizItem) = records.first { it.key == (item.ref as QuizRef.Record).key }

    @Test
    fun everyTypeCanBeAskedAndEveryQuestionIsWellFormed() {
        QuizType.entries.forEach { type ->
            val all = questions(type)
            assertTrue("$type made ${all.size}", all.size > 100)
            all.forEach { q ->
                assertTrue(q.correctIndex in 0 until q.choices)
                assertEquals("$type options repeat", q.options.size, q.options.map { it.identity }.distinct().size)
                assertTrue(q.options.size in 2..4)
            }
        }
    }

    @Test
    fun whichFirstHasOneExtremeTheDatesTellApart() {
        questions(QuizType.WhichFirst).forEach { q ->
            val dates = q.options.map { PartialDate.parse(it.reveal).orFail() }
            val correct = dates[q.correctIndex]
            dates.forEachIndexed { i, other ->
                if (i == q.correctIndex) return@forEachIndexed
                val order = QuizGenerator.compareDates(correct, other)
                assertNotNull("${q.options.map { it.reveal }}", order)
                assertTrue(if (q.variant == QuizVariant.EARLIER) order.orFail() < 0 else order.orFail() > 0)
            }
        }
    }

    @Test
    fun datesInTheSameYearNeedAMonthOrADayToBeTold() {
        assertNull(QuizGenerator.compareDates(PartialDate(1975), PartialDate(1975, 3)))
        assertNull(QuizGenerator.compareDates(PartialDate(1975, 3), PartialDate(1975, 3)))
        assertNull(QuizGenerator.compareDates(PartialDate(1975, 3), PartialDate(1975, 3, 4)))
        assertEquals(-1, QuizGenerator.compareDates(PartialDate(1975, 3), PartialDate(1975, 5)))
        assertEquals(1, QuizGenerator.compareDates(PartialDate(1975, 3, 9), PartialDate(1975, 3, 4)))
        assertEquals(-1, QuizGenerator.compareDates(PartialDate(1974), PartialDate(1975, 1, 1)))
    }

    @Test
    fun theCommonMusicianPlayedOnBothAndTheOthersDidNot() {
        questions(QuizType.CommonMusician).forEach { q ->
            val (a, b) = q.prompt.map { record(it).releaseId }
            val correct = (q.options[q.correctIndex].ref as QuizRef.Artist).id
            assertTrue(a in data.playerReleases.getValue(correct) && b in data.playerReleases.getValue(correct))
            q.options.forEachIndexed { i, option ->
                if (i == q.correctIndex) return@forEachIndexed
                val releases = data.releasesOf[(option.ref as QuizRef.Artist).id].orEmpty()
                assertFalse("${option.text} is on both", a in releases && b in releases)
            }
            // The producer and the technician are not musicians.
            assertFalse(q.options.any { it.text.startsWith("Producer") })
        }
    }

    @Test
    fun whatPlaysBothUsesAnInstrumentCreditedOnBothAndWrongOnesTheyDontPlay() {
        questions(QuizType.WhatPlays).filter { it.variant == QuizVariant.BOTH }.also { assertTrue(it.isNotEmpty()) }.forEach { q ->
            val person = (q.prompt[0].ref as QuizRef.Artist).id
            val (a, b) = q.prompt.drop(1).map { record(it).releaseId }
            val correct = q.options[q.correctIndex].text.lowercase()
            assertTrue(correct in data.instruments.getValue(person).getValue(a).keys && correct in data.instruments.getValue(person).getValue(b).keys)
            assertNoRelatedWrongInstrument(person, q)
        }
    }

    @Test
    fun whatPlaysSingleUsesAnInstrumentCreditedThereAndWrongOnesTheyDontPlay() {
        questions(QuizType.WhatPlays).filter { it.variant == QuizVariant.SINGLE }.also { assertTrue(it.isNotEmpty()) }.forEach { q ->
            val person = (q.prompt[0].ref as QuizRef.Artist).id
            val release = record(q.prompt[1]).releaseId
            assertTrue(q.options[q.correctIndex].text.lowercase() in data.instruments.getValue(person).getValue(release).keys)
            assertNoRelatedWrongInstrument(person, q)
        }
    }

    @Test
    fun whatPlaysNeverAsksOrOffersVoice() {
        questions(QuizType.WhatPlays).also { assertTrue(it.isNotEmpty()) }.forEach { q ->
            assertFalse(q.options.any { QuizInstruments.isVoice(it.text) })
        }
    }

    @Test
    fun frequencyNeverExcludesAndMoreOftenWinsMoreOften() {
        val never = mapOf(QuizType.WhichFirst to QUIZ_NEVER)
        repeat(300) { assertFalse(QuizGenerator.weightedOrder(QuizType.entries, never, Random(it)).contains(QuizType.WhichFirst)) }
        assertTrue(QuizGenerator.next(data, setOf(QuizType.WhichFirst), Random(1), frequency = never) == null)
        val boosted = mapOf(QuizType.YearCount to 5, QuizType.WhichFirst to -5)
        val firsts = (0 until 2000).map { QuizGenerator.weightedOrder(setOf(QuizType.YearCount, QuizType.WhichFirst), boosted, Random(it)).first() }
        assertTrue("year count first ${firsts.count { it == QuizType.YearCount }} of 2000", firsts.count { it == QuizType.YearCount } > 1800)
        assertTrue(decodeQuizFrequency(boosted.encodeQuizFrequency()) == boosted)
        assertTrue(decodeQuizFrequency("Nope:3,Money:x,Money:-9,Ordering:2") == mapOf(QuizType.Money to QUIZ_NEVER, QuizType.Ordering to 2))
        assertTrue(stepQuizFrequency(QUIZ_FREQUENCY_MIN, -1) == QUIZ_NEVER && stepQuizFrequency(QUIZ_NEVER, 1) == QUIZ_FREQUENCY_MIN && stepQuizFrequency(QUIZ_FREQUENCY_MAX, 1) == QUIZ_FREQUENCY_MAX)
    }

    private fun assertNoRelatedWrongInstrument(person: Long, q: QuizQuestion) {
        val played = data.personInstruments.getValue(person).flatMap { QuizInstruments.tokens(it) }.toSet()
        q.options.forEachIndexed { i, option ->
            if (i != q.correctIndex) assertTrue("${option.text} vs $played", QuizInstruments.tokens(option.text).none { it in played })
        }
    }

    @Test
    fun theCoverIsShownAsADetailInsideTheImageAndSmallerWhenHarder() {
        val all = questions(QuizType.CoverArtist)
        all.forEach { q ->
            val crop = q.prompt.single().crop.orFail()
            assertTrue(crop.left >= 0.1f && crop.top >= 0.1f && crop.left + crop.size <= 0.9f && crop.top + crop.size <= 0.9f)
        }
        val sizes = all.groupBy({ it.difficulty }, { it.prompt.single().crop.orFail().size }).mapValues { it.value.distinct() }
        assertEquals(listOf(0.55f), sizes[0])
        assertEquals(listOf(0.42f), sizes[1])
        assertEquals(listOf(0.33f), sizes[2])
    }

    @Test
    fun theCoverBelongsToTheCorrectArtistOnly() {
        questions(QuizType.CoverArtist).forEach { q ->
            val target = record(q.prompt.single())
            assertEquals(target.artist, q.options[q.correctIndex].text)
            q.options.forEachIndexed { i, option -> if (i != q.correctIndex) assertTrue(option.text != target.artist) }
        }
    }

    @Test
    fun tracksWhichAreOnTheCorrectRecordOnly() {
        questions(QuizType.TracklistRecord).filter { it.variant == QuizVariant.WHICH }.also { assertTrue(it.isNotEmpty()) }.forEach { q ->
            val titles = q.prompt.map { QuizData.normalizeTrack(it.text) }
            val owners = q.options.map { record(it) }
            titles.forEach { t -> assertEquals(listOf(owners[q.correctIndex].releaseId), owners.filter { o -> o.trackTitles.any { QuizData.normalizeTrack(it) == t } }.map { it.releaseId }) }
            // "Blues" is on every record and "Intro (Live)" is too short once the note is gone: neither is asked.
            assertTrue(q.prompt.none { it.text == "Blues" || it.text.startsWith("Intro") })
        }
    }

    @Test
    fun theOddTrackIsNotOnTheRecordAndTheOthersAre() {
        questions(QuizType.TracklistRecord).filter { it.variant == QuizVariant.ODD }.also { assertTrue(it.isNotEmpty()) }.forEach { q ->
            val target = record(q.prompt.single())
            val own = target.trackTitles.map(QuizData::normalizeTrack).toSet()
            q.options.forEachIndexed { i, option ->
                assertEquals(i != q.correctIndex, QuizData.normalizeTrack(option.text) in own)
            }
            assertTrue(q.options[q.correctIndex].reveal.isNotBlank())
        }
    }

    @Test
    fun theYearWithMoreRecordsIsTheCorrectOne() {
        questions(QuizType.YearCount).forEach { q ->
            val counts = q.options.map { it.reveal.toInt() }
            assertEquals(counts.max(), counts[q.correctIndex])
            assertEquals(2, counts.distinct().size)
            q.options.forEach { assertEquals(it.reveal.toInt(), records.count { r -> r.originalYear.toString() == it.text }) }
        }
    }

    @Test
    fun theYearOrDecadeOfARecordIsTheOneItCameOutIn() {
        val all = questions(QuizType.WhichYear)
        assertTrue(all.any { it.variant == QuizVariant.YEAR } && all.any { it.variant == QuizVariant.DECADE })
        all.forEach { q ->
            val year = PartialDate.parse(q.prompt.single().reveal).orFail().year
            val shown = q.options.map { it.text.toInt() }
            assertEquals(shown.sorted(), shown)
            assertEquals(4, shown.distinct().size)
            assertEquals(if (q.variant == QuizVariant.DECADE) year / 10 * 10 else year, shown[q.correctIndex])
            if (q.variant == QuizVariant.DECADE) assertTrue(shown.all { it % 10 == 0 })
        }
    }

    @Test
    fun whoPlaysHasTheRightPersonAndWrongOnesWhoNeverPlayThat() {
        questions(QuizType.WhoPlays).also { assertTrue(it.size > 100) }.forEach { q ->
            val release = record(q.prompt[0]).releaseId
            val words = QuizInstruments.tokens(q.prompt[1].text)
            q.options.forEachIndexed { i, option ->
                val id = (option.ref as QuizRef.Artist).id
                val plays = data.personInstruments[id].orEmpty().any { QuizInstruments.tokens(it).any { w -> w in words } }
                if (i == q.correctIndex) assertTrue(data.instruments.getValue(id).getValue(release).values.any { it == q.prompt[1].text })
                else assertFalse("${option.text} plays $words", plays)
            }
        }
    }

    @Test
    fun theRecordWithoutThePersonHasNoCreditForThemAndTheOthersDo() {
        questions(QuizType.NotInRecord).also { assertTrue(it.size > 100) }.forEach { q ->
            val person = (q.prompt.single().ref as QuizRef.Artist).id
            val name = data.names.getValue(person)
            q.options.forEachIndexed { i, option ->
                val r = record(option)
                val appears = r.releaseId in data.releasesOf.getValue(person)
                assertEquals(i != q.correctIndex, appears)
                if (i == q.correctIndex) {
                    assertFalse(r.artist.contains(name, ignoreCase = true) || r.creditNames.any { it.equals(name, ignoreCase = true) })
                    assertEquals("", option.reveal)
                } else {
                    assertTrue(option.reveal.isNotBlank())
                }
            }
        }
    }

    @Test
    fun theTopOfTheCollectionIsTheOnlyHighestCountAmongTheOptions() {
        val all = questions(QuizType.CollectionTop)
        assertTrue(all.isNotEmpty())
        all.forEach { q ->
            val counts = q.options.map { it.reveal.toInt() }
            assertEquals(counts.max(), counts[q.correctIndex])
            assertEquals(1, counts.count { it == counts.max() })
            // The numbers are the real ones.
            q.options.forEach { option ->
                val real = when (q.variant) {
                    QuizVariant.GENRE -> records.count { option.text in it.genres }
                    QuizVariant.DECADE -> records.count { it.decade.toString() == option.text }
                    QuizVariant.ARTIST -> records.count { it.artist == option.text }
                    else -> records.count { it.label == option.text }
                }
                assertEquals(real, option.reveal.toInt())
            }
        }
    }

    @Test
    fun theNumberOfRecordsOfAnArtistIsTheRealOne() {
        questions(QuizType.ArtistCount).also { assertTrue(it.size > 100) }.forEach { q ->
            val id = (q.prompt.single().ref as QuizRef.Artist).id
            val real = records.count { it.releaseId in data.mainReleases.getValue(id) }
            assertEquals(real, q.options[q.correctIndex].text.toInt())
            val shown = q.options.map { it.text.toInt() }
            assertEquals(4, shown.distinct().size)
            assertTrue(shown.all { it >= 1 })
        }
    }

    private fun factsOf(item: QuizItem) = facts.first { it.record.key == (item.ref as QuizRef.Record).key }

    @Test
    fun theLongestRecordHasKnownTimesAndTheMostTracksIsTheMost() {
        val all = questions(QuizType.Longest)
        assertTrue(all.any { it.variant == QuizVariant.LONGEST } && all.any { it.variant == QuizVariant.TRACKS })
        all.forEach { q ->
            val values = q.options.map { it.reveal.toLong() }
            assertEquals(values.max(), values[q.correctIndex])
            assertEquals(1, values.count { it == values.max() })
            if (q.variant == QuizVariant.LONGEST) assertTrue(q.options.none { factsOf(it).durationEstimated })
        }
    }

    @Test
    fun theLabelAndTheCountryOfThePressingAreTheRecordsOwn() {
        val all = questions(QuizType.Pressing)
        assertTrue(all.any { it.variant == QuizVariant.LABEL } && all.any { it.variant == QuizVariant.COUNTRY })
        all.forEach { q ->
            val own = factsOf(q.prompt.single())
            val shown = q.options.map { it.text }
            assertEquals(4, shown.distinct().size)
            if (q.variant == QuizVariant.LABEL) {
                assertTrue(shown[q.correctIndex] in own.labels)
                shown.forEachIndexed { i, label -> if (i != q.correctIndex) assertFalse(label.lowercase() in own.labels.map { it.lowercase() }) }
            } else {
                assertEquals(own.country, shown[q.correctIndex])
            }
        }
    }

    @Test
    fun theMostWantedHasTheStrictlyHighestNumber() {
        val all = questions(QuizType.MostWanted)
        assertEquals(setOf(QuizVariant.WANT, QuizVariant.HAVE, QuizVariant.RATING), all.map { it.variant }.toSet())
        all.forEach { q ->
            q.options.forEach { option ->
                val c = factsOf(option).community.orFail()
                val real = when (q.variant) { QuizVariant.WANT -> c.want.orFail().toDouble(); QuizVariant.HAVE -> c.have.orFail().toDouble(); else -> c.rating.orFail() }
                assertEquals(real, option.reveal.toDouble(), 0.006)
            }
            val values = q.options.map { it.reveal.toDouble() }
            assertEquals(values.max(), values[q.correctIndex], 0.0)
            assertEquals(1, values.count { it == values.max() })
        }
    }

    @Test
    fun theCountryOfAnArtistIsTheOneMusicBrainzGives() {
        questions(QuizType.ArtistOrigin).also { assertTrue(it.size > 100) }.forEach { q ->
            val artist = (q.prompt[0].ref as QuizRef.Artist).id
            val expected = artistCountry[((artist - 1000) % 6).toInt()]
            assertEquals(expected, q.options[q.correctIndex].text)
            assertEquals(4, q.options.map { it.text }.distinct().size)
        }
    }

    @Test
    fun theArtistBornFirstOrLastIsTheOnlyExtremeAndYearsAreTheRealOnes() {
        val all = questions(QuizType.ArtistBorn)
        assertTrue(all.any { it.variant == QuizVariant.EARLIER } && all.any { it.variant == QuizVariant.LATER })
        all.forEach { q ->
            val years = q.options.map { it.reveal.toInt() }
            q.options.forEach { option -> assertEquals(1930 + ((option.ref as QuizRef.Artist).id - 1000) * 7, option.reveal.toLong()) }
            val best = if (q.variant == QuizVariant.EARLIER) years.min() else years.max()
            assertEquals(best, years[q.correctIndex])
            assertEquals(1, years.count { it == best })
        }
    }

    @Test
    fun threeOptionsAreMembersOfTheBandAndTheFourthIsNot() {
        questions(QuizType.NotMember).also { assertTrue(it.size > 100) }.forEach { q ->
            val band = bands.getValue((q.prompt[0].ref as QuizRef.Artist).id)
            q.options.forEachIndexed { i, option ->
                assertEquals(i != q.correctIndex, option.text in band.members)
            }
        }
    }

    @Test
    fun theMostPlayedRecordHasTheStrictlyHighestWeight() {
        questions(QuizType.ListenStats).filter { it.variant == QuizVariant.MOST }.also { assertTrue(it.size > 10) }.forEach { q ->
            q.options.forEach { assertEquals(data.listenWeight.getValue(record(it).releaseId), it.reveal.toFloat(), 0.001f) }
            val weights = q.options.map { it.reveal.toFloat() }
            assertEquals(weights.max(), weights[q.correctIndex], 0f)
            assertEquals(1, weights.count { it == weights.max() })
        }
    }

    @Test
    fun theRecordNotInTheLogIsTheOnlyOneWithoutListens() {
        questions(QuizType.ListenStats).filter { it.variant == QuizVariant.NEVER }.also { assertTrue(it.size > 10) }.forEach { q ->
            q.options.forEachIndexed { i, option ->
                assertEquals(i != q.correctIndex, record(option).releaseId in data.listenWeight)
            }
        }
    }

    @Test
    fun theDecadeAndTheWeekdayWithMoreListeningAreTheRealOnes() {
        val all = questions(QuizType.ListenStats)
        assertTrue(all.any { it.variant == QuizVariant.DECADE } && all.any { it.variant == QuizVariant.WEEKDAY })
        all.filter { it.variant == QuizVariant.DECADE }.forEach { q ->
            q.options.forEach { option ->
                val real = data.listenWeight.entries.filter { (release, _) -> data.byRelease.getValue(release).decade.toString() == option.text }.sumOf { it.value.toDouble() }
                assertEquals(real, option.reveal.toDouble(), 0.001)
            }
            val weights = q.options.map { it.reveal.toFloat() }
            assertEquals(weights.max(), weights[q.correctIndex], 0f)
            assertEquals(1, weights.count { it == weights.max() })
        }
        val timing = ListeningTiming.of(listens, utc)
        all.filter { it.variant == QuizVariant.WEEKDAY }.forEach { q ->
            val days = q.options.map { java.time.DayOfWeek.valueOf(it.text) }
            assertEquals(4, days.distinct().size)
            val weights = days.map { timing.day(it) }
            assertEquals(weights.max(), weights[q.correctIndex], 0f)
            assertEquals(1, weights.count { it == weights.max() })
        }
    }

    @Test
    fun withTooLittleListeningTheLogIsNotAskedAbout() {
        val quiet = QuizData(records, links, facts, bands, listens.take(5), money, utc)
        (0 until 50).forEach { assertNull(QuizGenerator.generate(QuizType.ListenStats, quiet, Random(it))) }
    }

    @Test
    fun theCopyThatCostsOrIsWorthMostIsTheStrictMaximum() {
        val all = questions(QuizType.Money)
        assertEquals(setOf(QuizVariant.PAID, QuizVariant.WORTH, QuizVariant.SHOP, QuizVariant.BOUGHT_YEAR), all.map { it.variant }.toSet())
        all.filter { it.variant == QuizVariant.PAID || it.variant == QuizVariant.WORTH }.forEach { q ->
            q.options.forEach { option ->
                val m = money.getValue(record(option).key)
                assertEquals(if (q.variant == QuizVariant.PAID) m.paidCents else m.value.orFail().cents, option.reveal.toInt())
            }
            val values = q.options.map { it.reveal.toInt() }
            assertEquals(values.max(), values[q.correctIndex])
            assertEquals(1, values.count { it == values.max() })
        }
    }

    @Test
    fun theShopAndTheYearOfPurchaseAreTheCopysOwn() {
        val all = questions(QuizType.Money)
        all.filter { it.variant == QuizVariant.SHOP }.forEach { q ->
            val purchase = money.getValue(record(q.prompt.single()).key).purchase.orFail()
            assertEquals(purchase.shop.orFail().name, q.options[q.correctIndex].text)
            assertEquals(4, q.options.map { it.text }.distinct().size)
        }
        all.filter { it.variant == QuizVariant.BOUGHT_YEAR }.forEach { q ->
            val purchase = money.getValue(record(q.prompt.single()).key).purchase.orFail()
            val years = q.options.map { it.text.toInt() }
            assertEquals(years.sorted(), years)
            assertEquals(4, years.distinct().size)
            assertEquals(purchase.date.orFail().year, years[q.correctIndex])
        }
    }

    @Test
    fun aPurchaseWithSomethingToReviewIsNeverAskedAbout() {
        val doubtful = money.mapValues { (_, m) -> m.copy(purchase = m.purchase.orFail().copy(review = setOf(ReviewFlag.UncertainShop))) }
        val unsure = QuizData(records, links, facts, bands, listens, doubtful, utc)
        QuizType.entries.forEach { type ->
            (0 until 40).mapNotNull { QuizGenerator.generate(type, unsure, Random(it)) }.filter { it.type == QuizType.Money && it.variant != QuizVariant.WORTH }
                .also { assertTrue("$type", it.isEmpty()) }
        }
    }

    @Test
    fun theDegreesOfSeparationAreTheGraphsAndTheChainJoinsTheTwoPeople() {
        questions(QuizType.Separation).also { assertTrue(it.size > 100) }.forEach { q ->
            val (a, b) = q.prompt.map { (it.ref as QuizRef.Artist).id }
            val real = data.separation.find(a, b).orFail()
            val shown = q.options.map { it.text.toInt() }
            assertEquals(shown.sorted(), shown)
            assertEquals(4, shown.distinct().size)
            assertEquals(real.degrees, shown[q.correctIndex])
            val chain = q.options[q.correctIndex].reveal
            assertTrue(chain.startsWith(data.names.getValue(a)) && chain.endsWith(data.names.getValue(b)))
            q.options.forEachIndexed { i, option -> assertEquals(i == q.correctIndex, option.reveal.isNotEmpty()) }
        }
    }

    @Test
    fun theOrderingAnswerFollowsTheDatesAndIsNeverAlreadyShown() {
        val all = questions(QuizType.Ordering)
        assertTrue(all.size > 100)
        assertTrue(all.any { it.variant == QuizVariant.EARLIER } && all.any { it.variant == QuizVariant.LATER })
        all.forEach { q ->
            assertTrue(q.options.size in 3..4)
            val answer = QuizOrder.unrank(q.correctIndex, q.options.size)
            assertTrue("already in order", answer != q.options.indices.toList())
            answer.map { PartialDate.parse(q.options[it].reveal).orFail() }.zipWithNext().forEach { (a, b) ->
                val order = QuizGenerator.compareDates(a, b).orFail()
                assertTrue(if (q.variant == QuizVariant.EARLIER) order < 0 else order > 0)
            }
        }
    }

    @Test
    fun everyOrderOfFewItemsHasItsOwnRankAndComesBack() {
        fun permutations(items: List<Int>): List<List<Int>> =
            if (items.size <= 1) listOf(items) else items.flatMap { first -> permutations(items - first).map { listOf(first) + it } }
        (1..5).forEach { n ->
            val all = permutations((0 until n).toList())
            assertEquals(QuizOrder.factorial(n), all.size)
            assertEquals((0 until all.size).toList(), all.map(QuizOrder::rank).sorted())
            all.forEach { assertEquals(it, QuizOrder.unrank(QuizOrder.rank(it), n)) }
        }
        assertEquals(0, QuizOrder.rank(listOf(0, 1, 2)))
        assertEquals(5, QuizOrder.rank(listOf(2, 1, 0)))
    }

    @Test
    fun aQuestionToOrderAcceptsAnyOrderAsItsAnswerAndOthersOnlyTheirOptions() {
        val items = (1..4).map { QuizItem("R$it") }
        QuizQuestion(QuizType.Ordering, QuizVariant.EARLIER, emptyList(), items, correctIndex = 23)
        assertEquals(24, QuizQuestion(QuizType.Ordering, QuizVariant.EARLIER, emptyList(), items, 0).choices)
        assertEquals(4, QuizQuestion(QuizType.WhichFirst, QuizVariant.EARLIER, emptyList(), items, 3).choices)
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { QuizQuestion(QuizType.WhichFirst, QuizVariant.EARLIER, emptyList(), items, 4) }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { QuizQuestion(QuizType.Ordering, QuizVariant.EARLIER, emptyList(), items, 24) }
    }

    // --- What an answer opens ---

    private fun sheetOf(q: QuizQuestion, index: Int) = data.sheet(q.detailOf(q.options[index]).orFail())

    @Test
    fun everyOptionCanBeTappedAfterTheAnswer() {
        QuizType.entries.forEach { type ->
            questions(type).forEach { q ->
                q.options.forEach { option ->
                    val detail = q.detailOf(option)
                    // Either a sheet or, for a record, the record itself.
                    assertTrue("$type ${q.variant} ${option.text}", detail != null || option.ref is QuizRef.Record)
                    if (detail != null) assertEquals(detail, data.sheet(detail).detail)
                }
            }
        }
    }

    @Test
    fun theSheetOfWhatYouHaveMostListsExactlyThoseCopies() {
        questions(QuizType.CollectionTop).also { assertTrue(it.map { q -> q.variant }.distinct().size >= 3) }.forEach { q ->
            q.options.indices.forEach { assertEquals("${q.variant} ${q.options[it].text}", q.options[it].reveal.toInt(), sheetOf(q, it).rows.size) }
        }
        questions(QuizType.YearCount).forEach { q -> q.options.indices.forEach { assertEquals(q.options[it].reveal.toInt(), sheetOf(q, it).rows.size) } }
    }

    @Test
    fun everyNumberOfRecordsOfAnArtistOpensTheSameRealList() {
        questions(QuizType.ArtistCount).forEach { q ->
            val real = q.options[q.correctIndex].text.toInt()
            q.options.indices.forEach { i ->
                val sheet = sheetOf(q, i)
                assertEquals(real, sheet.rows.size)
                assertEquals((q.prompt.single().ref as QuizRef.Artist).id, sheet.artistId)
            }
        }
    }

    @Test
    fun anInstrumentSheetIsEmptyForTheWrongAnswersAndHoldsThePromptRecordsForTheRightOne() {
        questions(QuizType.WhatPlays).also { assertTrue(it.size > 100) }.forEach { q ->
            val promptReleases = q.prompt.drop(1).map { record(it).releaseId }
            q.options.indices.forEach { i ->
                val rows = sheetOf(q, i).rows
                if (i == q.correctIndex) {
                    assertTrue(rows.map { it.record.releaseId }.containsAll(promptReleases))
                    assertTrue(rows.all { (it.figure as QuizFigure.Text).value.isNotBlank() })
                } else {
                    assertTrue("a wrong instrument is never played", rows.isEmpty())
                }
            }
        }
    }

    @Test
    fun aPersonSheetListsEveryRecordTheyAppearOnWithTheirRoles() {
        (questions(QuizType.CommonMusician) + questions(QuizType.WhoPlays)).forEach { q ->
            q.options.indices.forEach { i ->
                val id = (q.options[i].ref as QuizRef.Artist).id
                val sheet = sheetOf(q, i)
                assertEquals(data.releasesOf.getValue(id), sheet.rows.map { it.record.releaseId }.toSet())
                assertEquals(id, sheet.artistId)
                assertTrue(sheet.rows.all { (it.figure as QuizFigure.Text).value.isNotBlank() || it.record.releaseId in data.mainReleases[id].orEmpty() })
            }
        }
        // A member known by name opens the sheet of the credited person of that name; an unknown one nothing.
        assertEquals(data.releasesOf.getValue(3L), data.sheet(QuizDetail.PersonNamed("Musician 3")).rows.map { it.record.releaseId }.toSet())
        assertTrue(data.sheet(QuizDetail.PersonNamed("Nobody At All")).rows.isEmpty())
    }

    @Test
    fun theSeparationSheetShowsTheRealChainWhicheverNumberIsTapped() {
        questions(QuizType.Separation).forEach { q ->
            val degrees = q.options[q.correctIndex].text.toInt()
            q.options.indices.forEach { i ->
                val sheet = sheetOf(q, i)
                assertEquals(degrees, sheet.rows.size)
                assertTrue(sheet.rows.all { (it.figure as QuizFigure.Text).value.contains(" → ") })
            }
        }
    }

    @Test
    fun aTrackSheetHoldsTheRecordThatHasIt() {
        questions(QuizType.TracklistRecord).filter { it.variant == QuizVariant.ODD }.forEach { q ->
            val own = record(q.prompt.single())
            q.options.forEachIndexed { i, option ->
                val releases = sheetOf(q, i).rows.map { it.record.releaseId }
                if (i == q.correctIndex) assertTrue(record(QuizItem("", ref = option.ref)).releaseId in releases) else assertTrue(own.releaseId in releases)
            }
        }
    }

    @Test
    fun yearDecadePressingAndOriginSheetsHoldThePromptRecordForTheRightAnswer() {
        questions(QuizType.WhichYear).forEach { q ->
            val release = record(q.prompt.single()).releaseId
            q.options.indices.forEach { i ->
                val has = release in sheetOf(q, i).rows.map { it.record.releaseId }
                assertEquals(i == q.correctIndex, has)
            }
        }
        (questions(QuizType.Pressing) + questions(QuizType.ArtistOrigin)).forEach { q ->
            val release = record(q.prompt.last()).releaseId
            q.options.indices.forEach { i -> assertEquals("${q.type} ${q.variant}", i == q.correctIndex, release in sheetOf(q, i).rows.map { it.record.releaseId }) }
        }
    }

    @Test
    fun listeningSheetsAddUpToWhatTheOptionSays() {
        questions(QuizType.ListenStats).filter { it.variant == QuizVariant.DECADE || it.variant == QuizVariant.WEEKDAY }.forEach { q ->
            q.options.indices.forEach { i ->
                val rows = sheetOf(q, i).rows
                assertEquals(q.options[i].reveal.toFloat(), rows.sumOf { (it.figure as QuizFigure.Listens).weight.toDouble() }.toFloat(), 0.001f)
                assertEquals(rows.map { (it.figure as QuizFigure.Listens).weight }.sortedDescending(), rows.map { (it.figure as QuizFigure.Listens).weight })
            }
        }
    }

    @Test
    fun purchaseSheetsHoldTheCopyForTheRightAnswerAndOnlyCopiesOfThatShopOrYear() {
        questions(QuizType.Money).filter { it.variant == QuizVariant.SHOP || it.variant == QuizVariant.BOUGHT_YEAR }.forEach { q ->
            val key = record(q.prompt.single()).key
            q.options.indices.forEach { i ->
                val rows = sheetOf(q, i).rows
                assertEquals(i == q.correctIndex, key in rows.map { it.record.key })
                rows.forEach {
                    val purchase = money.getValue(it.record.key).purchase.orFail()
                    if (q.variant == QuizVariant.SHOP) assertEquals(q.options[i].text, purchase.shop.orFail().name) else assertEquals(q.options[i].text.toInt(), purchase.date.orFail().year)
                }
            }
        }
    }

    @Test
    fun recordSheetsAreOrderedOldestFirst() {
        val rows = data.sheet(QuizDetail.Genre("Rock")).rows
        val dates = rows.map { (it.figure as QuizFigure.Date).raw }
        assertEquals(dates.sorted(), dates)
        assertEquals(records.count { "Rock" in it.genres }, rows.size)
    }

    // --- Newer types, difficulty, repetition, reports ---

    @Test
    fun theAgeIsTheYearOfTheRecordMinusTheYearOfBirthAndOptionsAreInOrder() {
        questions(QuizType.AgeAtRelease).also { assertTrue(it.size > 50) }.forEach { q ->
            val artist = (q.prompt[0].ref as QuizRef.Artist).id
            val born = 1930 + ((artist - 1000) * 7).toInt()
            val year = PartialDate.parse(q.prompt[1].reveal).orFail().year
            val ages = q.options.map { it.text.toInt() }
            assertEquals(year - born, ages[q.correctIndex])
            assertEquals(ages.sorted(), ages)
            assertEquals(4, ages.distinct().size)
            assertTrue(record(q.prompt[1]).releaseId in data.mainReleases.getValue(artist))
        }
    }

    @Test
    fun onlyOneRecordCameOutTheYearTheUserWasBorn() {
        questions(QuizType.BornYear).also { assertTrue(it.size > 50) }.forEach { q ->
            assertEquals("1982", q.prompt.single().text)
            q.options.forEachIndexed { i, option -> assertEquals(i == q.correctIndex, PartialDate.parse(option.reveal).orFail().year == 1982) }
        }
        assertNull(QuizGenerator.generate(QuizType.BornYear, QuizData(records, links, facts, bands, listens, money, utc), Random(1)))
    }

    @Test
    fun theArrivalOfACopyIsTheStrictExtremeOfItsDate() {
        val all = questions(QuizType.Arrival)
        assertEquals(setOf(QuizVariant.LAST_ADDED, QuizVariant.FIRST_ADDED, QuizVariant.LAST_BOUGHT, QuizVariant.FIRST_BOUGHT), all.map { it.variant }.toSet())
        all.forEach { q ->
            val dates = q.options.map { PartialDate.parse(it.reveal).orFail() }
            q.options.forEach { option ->
                val copy = records.first { it.key == (option.ref as QuizRef.Record).key }
                val real = if (q.variant.endsWith("Added")) copy.dateAdded.take(10) else money.getValue(copy.key).purchase.orFail().date.toString()
                assertEquals(real, option.reveal)
            }
            val last = q.variant == QuizVariant.LAST_ADDED || q.variant == QuizVariant.LAST_BOUGHT
            dates.forEachIndexed { i, d -> if (i != q.correctIndex) assertTrue(QuizGenerator.compareDates(dates[q.correctIndex], d).orFail().let { if (last) it > 0 else it < 0 }) }
        }
    }

    @Test
    fun theProducerIsCreditedAsOneAndTheOthersAreNot() {
        questions(QuizType.WhoProduced).also { assertTrue(it.size > 100) }.forEach { q ->
            val release = record(q.prompt.single()).releaseId
            q.options.forEachIndexed { i, option ->
                val id = (option.ref as QuizRef.Artist).id
                assertEquals("${option.text} on $release", i == q.correctIndex, id in data.producersOf.getValue(release))
                assertFalse(id in data.mainArtists[release].orEmpty().map { it.first })
            }
        }
    }

    @Test
    fun theLinkPlayedWithBothAndTheOthersDidNotWithBoth() {
        questions(QuizType.LinkPerson).also { assertTrue(it.size > 20) }.forEach { q ->
            val (a, b) = q.prompt.map { (it.ref as QuizRef.Artist).id }
            fun linksBoth(id: Long) = data.releasesOf.getValue(a).any { id in data.peopleOf[it].orEmpty() } && data.releasesOf.getValue(b).any { id in data.peopleOf[it].orEmpty() }
            q.options.forEachIndexed { i, option -> assertEquals(option.text, i == q.correctIndex, linksBoth((option.ref as QuizRef.Artist).id)) }
            assertTrue(q.options[q.correctIndex].reveal.contains(" · "))
        }
    }

    @Test
    fun theTopMusicianHasTheStrictlyMostRecordsAndTheNumbersAreReal() {
        questions(QuizType.TopMusician).also { assertTrue(it.size > 20) }.forEach { q ->
            q.options.forEach { assertEquals(data.playerReleases.getValue((it.ref as QuizRef.Artist).id).size, it.reveal.toInt()) }
            val counts = q.options.map { it.reveal.toInt() }
            assertEquals(counts.max(), counts[q.correctIndex])
            assertEquals(1, counts.count { it == counts.max() })
            q.options.indices.forEach { i -> assertEquals(q.options[i].reveal.toInt(), sheetOf(q, i).rows.size) }
        }
    }

    @Test
    fun aCoverDetailHasTitlesWithoutCoversAndTheRightOne() {
        questions(QuizType.CoverTitle).also { assertTrue(it.size > 100) }.forEach { q ->
            val target = record(q.prompt.single())
            assertTrue(q.options.all { it.cover == null })
            assertEquals(target.title, q.options[q.correctIndex].text)
            val crop = q.prompt.single().crop.orFail()
            assertTrue(crop.left >= 0.1f && crop.left + crop.size <= 0.9f)
            assertEquals(4, q.options.map { it.text.lowercase() }.distinct().size)
        }
    }

    @Test
    fun theLatestOrOldestListenIsTheStrictExtremeAndTheDayIsTheRealOne() {
        val all = questions(QuizType.ListenStats).filter { it.variant == QuizVariant.RECENT || it.variant == QuizVariant.OLDEST }
        assertTrue(all.any { it.variant == QuizVariant.RECENT } && all.any { it.variant == QuizVariant.OLDEST })
        all.forEach { q ->
            q.options.forEach { assertEquals(data.lastListen.getValue(record(it).releaseId).toString(), it.reveal) }
            val days = q.options.map { java.time.LocalDate.parse(it.reveal) }
            val best = if (q.variant == QuizVariant.RECENT) days.max() else days.min()
            assertEquals(best, days[q.correctIndex])
            assertEquals(1, days.count { it == best })
        }
    }

    @Test
    fun aWantedDifficultyIsTheOnlyOneAsked() {
        (0..2).forEach { level ->
            val asked = (0 until 120).mapNotNull { QuizGenerator.next(data, QuizType.entries.toSet(), Random(it), level = level) }
            assertTrue("level $level gave ${asked.size}", asked.size > 90)
            assertEquals(setOf(level), asked.map { it.difficulty }.toSet())
        }
    }

    @Test
    fun noTypeComesUpThreeTimesInARowUnlessItIsTheOnlyOne() {
        (0 until 60).forEach { seed ->
            val q = QuizGenerator.next(data, QuizType.entries.toSet(), Random(seed), recent = listOf(QuizType.WhichFirst, QuizType.WhichFirst)).orFail()
            assertTrue(q.type != QuizType.WhichFirst)
            // After two different ones the type may repeat.
            assertNotNull(QuizGenerator.next(data, QuizType.entries.toSet(), Random(seed), recent = listOf(QuizType.WhichFirst, QuizType.CoverArtist)))
        }
        assertEquals(QuizType.WhichFirst, QuizGenerator.next(data, setOf(QuizType.WhichFirst), Random(1), recent = listOf(QuizType.WhichFirst, QuizType.WhichFirst)).orFail().type)
    }

    @Test
    fun aReportedSubjectNeverComesBack() {
        QuizType.entries.forEach { type ->
            val first = QuizGenerator.generate(type, data, Random(5)) ?: return@forEach
            (0 until 40).mapNotNull { QuizGenerator.next(data, setOf(type), Random(it), blocked = setOf(first.reportKey)) }
                .also { asked -> assertTrue("$type came back", asked.none { it.reportKey == first.reportKey }) }
        }
    }

    @Test
    fun theReportKeyIsThePromptWhateverTheOptionsAndTheOptionsWhenThereIsNone() {
        val a = QuizQuestion(QuizType.WhoPlays, "single", listOf(QuizItem("X", ref = QuizRef.Artist(1))), listOf(QuizItem("a"), QuizItem("b")), 0)
        val b = a.copy(options = listOf(QuizItem("c"), QuizItem("d")))
        assertEquals(a.reportKey, b.reportKey)
        assertTrue(a.key != b.key)
        val c = QuizQuestion(QuizType.WhichFirst, "earlier", emptyList(), listOf(QuizItem("a"), QuizItem("b")), 0)
        assertTrue(c.reportKey != c.copy(options = listOf(QuizItem("a"), QuizItem("z"))).reportKey)
    }

    @Test
    fun aRecentQuestionIsNotAskedAgain() {
        QuizType.entries.forEach { type ->
            val first = QuizGenerator.generate(type, data, Random(1)).orFail()
            val again = (0 until 30).mapNotNull { QuizGenerator.generate(type, data, Random(1), avoid = setOf(first.key)) }
            assertTrue(again.none { it.key == first.key })
        }
    }

    @Test
    fun nextTriesTheOtherTypesWhenOneCantBeMade() {
        // Records without any credit: only the types that need none can be asked.
        val bare = QuizData(records, emptyList())
        val types = (0 until 100).mapNotNull { QuizGenerator.next(bare, QuizType.entries.toSet(), Random(it)) }.map { it.type }.toSet()
        assertEquals(setOf(QuizType.WhichFirst, QuizType.CoverArtist, QuizType.TracklistRecord, QuizType.YearCount, QuizType.WhichYear, QuizType.CollectionTop, QuizType.Ordering, QuizType.CoverTitle, QuizType.Arrival), types)
        assertNull(QuizGenerator.next(bare, setOf(QuizType.CommonMusician), Random(1)))
    }

    @Test
    fun aSingleRecordAsksNothing() {
        val tiny = QuizData(records.take(1), emptyList())
        QuizType.entries.forEach { assertNull("$it", QuizGenerator.generate(it, tiny, Random(1))) }
    }

    @Test
    fun theSameSeedGivesTheSameQuestion() {
        QuizType.entries.forEach { assertEquals(QuizGenerator.generate(it, data, Random(7)), QuizGenerator.generate(it, data, Random(7))) }
    }

    @Test
    fun onlyPlayedRolesAreInstruments() {
        assertEquals("Guitar", QuizInstruments.of("Guitar"))
        assertEquals("Vocals", QuizInstruments.of("Vocals [Lead]"))
        assertEquals("Recorder", QuizInstruments.of("Recorder"))
        assertEquals("Backing Vocals", QuizInstruments.of("Backing Vocals"))
        listOf("Guitar Technician", "Producer", "Mixed By", "Recorded By", "Arranged By", "Written-By", "Design", "Conductor", "Photography By").forEach { assertNull(it, QuizInstruments.of(it)) }
    }

    @Test
    fun trackTitlesAreComparedWithoutNotesAccentsAndPunctuation() {
        assertEquals(QuizData.normalizeTrack("Café Society (Remastered 2011)"), QuizData.normalizeTrack("cafe society"))
        assertEquals(QuizData.normalizeTrack("Don't Stop!"), QuizData.normalizeTrack("Dont stop"))
    }

    /** Each genre with the countries of the main artists of each of its records (one list per record, "" = unknown). */
    private fun nationalityData(genres: Map<String, List<List<String>>>): QuizData {
        var id = 0L
        val rows = genres.flatMap { (genre, records) ->
            records.map { countries ->
                id++
                summary(id, "Album $id", "Artist $id", 1970, "1970", genre, emptyList()) to countries
            }
        }
        val facts = rows.map { (record, countries) ->
            RecordFacts(record, null, 0, false, 0, emptyList(), emptyList(), artistInfos = countries.map { ArtistInfo(country = it) })
        }
        return QuizData(rows.map { it.first }, emptyList(), facts)
    }

    private fun times(n: Int, vararg countries: String) = List(n) { countries.toList() }

    private fun nationalityQuestions(type: QuizType, data: QuizData, seeds: Int = 60) = (0 until seeds).mapNotNull { QuizGenerator.generate(type, data, Random(it)) }

    @Test
    fun theGenreWithMostItalianRecordsHasMoreOfThemThanAnyOtherCouldHave() {
        val data = nationalityData(
            mapOf(
                "A" to times(6, "IT") + times(1, "GB"), "B" to times(3, "IT") + times(2, "") + times(2, "GB"),
                "C" to times(2, "IT") + times(4, "FR"), "D" to times(5, "US"),
            ),
        )
        val all = nationalityQuestions(QuizType.NationalityGenre, data).filter { it.variant == QuizVariant.ITALIAN }
        assertTrue(all.isNotEmpty())
        all.forEach { q ->
            assertEquals("A", q.options[q.correctIndex].text)
            assertEquals(mapOf("A" to "6", "B" to "3", "C" to "2", "D" to "0"), q.options.associate { it.text to it.reveal })
        }
    }

    @Test
    fun withUnknownCountriesThatCouldChangeTheAnswerTheGenreQuestionIsNotAsked() {
        // B could have 3 + 4 = 7 Italian records once its unknown artists are known: more than the 6 A surely has.
        val data = nationalityData(
            mapOf("A" to times(6, "IT"), "B" to times(3, "IT") + times(4, ""), "C" to times(2, "IT") + times(3, "FR"), "D" to times(5, "US")),
        )
        assertTrue(nationalityQuestions(QuizType.NationalityGenre, data).none { it.variant == QuizVariant.ITALIAN })
    }

    @Test
    fun aMixedOrForeignMajorityRecordIsNotAnItalianOne() {
        val data = nationalityData(
            mapOf(
                "A" to times(2, "IT") + times(5, "IT", "GB"), "B" to times(1, "IT") + times(5, "GB", "FR", "IT"),
                "C" to times(1, "IT") + times(4, "DE"), "D" to times(4, "US"),
            ),
        )
        nationalityQuestions(QuizType.NationalityGenre, data).filter { it.variant == QuizVariant.ITALIAN }.forEach { q ->
            // Ties are mixed and a 2-1 foreign majority is foreign: only the single-artist Italian ones count.
            assertEquals(mapOf("A" to "2", "B" to "1", "C" to "1", "D" to "0"), q.options.associate { it.text to it.reveal })
            assertEquals("A", q.options[q.correctIndex].text)
        }
    }

    @Test
    fun theForeignVariantCountsForeignRecordsAndNeverTheItalianOnes() {
        val data = nationalityData(
            mapOf("A" to times(7, "GB"), "B" to times(4, "FR") + times(3, "IT"), "C" to times(2, "DE") + times(5, "IT"), "D" to times(4, "IT")),
        )
        val all = nationalityQuestions(QuizType.NationalityGenre, data).filter { it.variant == QuizVariant.FOREIGN }
        assertTrue(all.isNotEmpty())
        all.forEach { q ->
            assertEquals("A", q.options[q.correctIndex].text)
            assertEquals(mapOf("A" to "7", "B" to "4", "C" to "2", "D" to "0"), q.options.associate { it.text to it.reveal })
        }
    }

    @Test
    fun theHighestShareIsTheOnlyOneThatBeatsEveryOtherEvenIfUnknownsTurnOutItalian() {
        val data = nationalityData(
            mapOf(
                "A" to times(6, "IT") + times(4, "GB"), "B" to times(3, "IT") + times(2, "") + times(5, "GB"),
                "C" to times(2, "IT") + times(8, "FR"), "D" to times(10, "US"),
            ),
        )
        val all = nationalityQuestions(QuizType.NationalityShare, data)
        assertTrue(all.isNotEmpty())
        all.filter { it.variant == QuizVariant.ITALIAN }.forEach { q ->
            assertEquals("A", q.options[q.correctIndex].text)
            assertEquals(mapOf("A" to "60", "B" to "30", "C" to "20", "D" to "0"), q.options.associate { it.text to it.reveal })
        }
        // C could reach 20 + 30 = 50%... but here B could reach 50%, below A's surely 60%: fine. Now B could reach 70%.
        val unsafe = nationalityData(
            mapOf("A" to times(6, "IT") + times(4, "GB"), "B" to times(3, "IT") + times(4, "") + times(3, "GB"), "C" to times(2, "IT") + times(8, "FR"), "D" to times(10, "US")),
        )
        assertTrue(nationalityQuestions(QuizType.NationalityShare, unsafe).none { it.variant == QuizVariant.ITALIAN })
    }

    @Test
    fun smallGenresHaveNoShareToAskAbout() {
        val data = nationalityData(mapOf("A" to times(7, "IT"), "B" to times(7, "GB"), "C" to times(7, "FR"), "D" to times(7, "US")))
        assertTrue(nationalityQuestions(QuizType.NationalityShare, data).isEmpty())
    }

    @Test
    fun theNationalitySheetListsTheGenresRecordsWithThatVerdict() {
        val data = nationalityData(mapOf("A" to times(3, "IT") + times(2, "GB") + times(1, "IT", "GB"), "B" to times(4, "IT")))
        val italian = data.sheet(QuizDetail.GenreByNationality("A", Nationality.Italian))
        assertEquals(3, italian.rows.size)
        assertEquals("A", italian.title)
        assertEquals(2, data.sheet(QuizDetail.GenreByNationality("A", Nationality.Foreign)).rows.size)
        assertEquals(1, data.sheet(QuizDetail.GenreByNationality("A", Nationality.Mixed)).rows.size)
    }

    private fun tracksWithVerse(verse: List<String>) = lyrics.filter { t -> t.lines.map(::normalizeLyric).containsAll(verse.map(::normalizeLyric)) || t.lines.map(::normalizeLyric).any { it in verse.map(::normalizeLyric) } }

    @Test
    fun aVerseIsInOneTrackOfTheCollectionOnly() {
        questions(QuizType.LyricVerse).also { assertTrue(it.size > 100) }.forEach { q ->
            val verse = q.prompt.single().text.split("\n")
            assertEquals(2, verse.size)
            assertEquals("${q.variant}: ${verse}", 1, tracksWithVerse(verse).size)
        }
    }

    @Test
    fun theSongsOfAVerseQuestionNeverHoldTheVerseOrShareTheTitle() {
        questions(QuizType.LyricVerse).filter { it.variant == QuizVariant.SONG }.also { assertTrue(it.isNotEmpty()) }.forEach { q ->
            val owner = tracksWithVerse(q.prompt.single().text.split("\n")).single()
            val right = q.options[q.correctIndex]
            assertEquals(owner.title, right.text)
            assertEquals("${owner.releaseId}", (right.ref as QuizRef.Record).key)
            q.options.forEachIndexed { i, o ->
                if (i != q.correctIndex) assertTrue(o.text != owner.title)
            }
            assertEquals(4, q.options.map { QuizData.normalizeTrack(it.text) }.distinct().size)
        }
    }

    @Test
    fun theRecordsOfAVerseQuestionNeverHaveTheSong() {
        questions(QuizType.LyricVerse).filter { it.variant == QuizVariant.DISC }.also { assertTrue(it.isNotEmpty()) }.forEach { q ->
            val owner = tracksWithVerse(q.prompt.single().text.split("\n")).single()
            assertEquals("${owner.releaseId}", (q.options[q.correctIndex].ref as QuizRef.Record).key)
            q.options.forEachIndexed { i, o ->
                if (i == q.correctIndex) return@forEachIndexed
                assertTrue(record(o).trackTitles.none { QuizData.normalizeTrack(it) == QuizData.normalizeTrack(owner.title) })
            }
        }
    }

    @Test
    fun withoutLyricsThereIsNoVerseQuestion() {
        val bare = QuizData(records, links, facts, bands, listens, money, utc)
        assertNull(QuizGenerator.generate(QuizType.LyricVerse, bare, Random(1)))
    }

    // Origin of the lyric questions: by the country of the main artists (3k = Italian, 3k+1 = British, 3k+2 = unknown).
    private val countries = records.associate { it.releaseId to listOf(when (it.releaseId % 3) { 0L -> "IT"; 1L -> "GB"; else -> "" }) }
    private val dataWithOrigins = QuizData(records, links, facts, bands, listens, money, utc, birthYear = 1982, lyrics = lyrics, releaseCountries = countries)

    private fun verseQuestions(origins: Set<LyricsOrigin>) =
        (0 until 200).mapNotNull { QuizGenerator.generate(QuizType.LyricVerse, dataWithOrigins, Random(it), lyricsOrigins = origins) }

    private fun keysOf(q: QuizQuestion) = q.options.map { (it.ref as QuizRef.Record).key.toLong() }

    @Test
    fun onlyItalianLyricsAskAboutItalianArtistsRightAndWrong() {
        val asked = verseQuestions(setOf(LyricsOrigin.Italian))
        assertTrue(asked.size > 50)
        asked.forEach { q -> assertTrue(keysOf(q).all { countries.getValue(it).single() == "IT" }) }
    }

    @Test
    fun onlyForeignLyricsAskAboutForeignArtistsAndNeverUnknownOnes() {
        val asked = verseQuestions(setOf(LyricsOrigin.Foreign))
        assertTrue(asked.size > 50)
        asked.forEach { q -> assertTrue(keysOf(q).all { countries.getValue(it).single() == "GB" }) }
    }

    @Test
    fun bothOriginsAskAboutEveryoneAndNoneAsksNothing() {
        val every = verseQuestions(LyricsOrigin.entries.toSet())
        assertTrue(every.flatMap(::keysOf).map { countries.getValue(it).single() }.toSet().containsAll(setOf("IT", "GB", "")))
        assertTrue(verseQuestions(emptySet()).isEmpty())
    }

    @Test
    fun theOriginFilterKeepsTheVerseUnique() {
        // The verse is judged on the whole collection even when only some artists are asked about
        verseQuestions(setOf(LyricsOrigin.Italian)).forEach { q ->
            assertEquals(1, tracksWithVerse(q.prompt.single().text.split("\n")).size)
        }
    }
}
