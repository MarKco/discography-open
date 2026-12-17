package com.ilsecondodasinistra.discography.core.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CreditMergeTest {
    private fun track(position: String, title: String, vararg credits: CreditDto) = TrackDto(position, "track", title, credits = credits.toList())

    private fun record(vararg tracks: TrackDto, credits: List<CreditDto> = emptyList(), artists: List<ArtistCreditDto> = emptyList()) = RecordDto(
        instanceKey = "1", releaseId = 1, title = "Vol. 4", artistsDisplay = "Lucio Battisti", artists = artists, formatDisplay = "LP", tracklist = tracks.toList(), credits = credits,
        catalogNumber = "", labelDisplay = "", folder = "", dateAdded = "",
    )

    private fun mbTrack(number: String, title: String, vararg credits: Pair<String, String>) =
        MbTrack(number, title, credits.map { (name, role) -> MbCredit(uuidOf(name), name, role) })

    private fun uuidOf(name: String): String {
        val n = name.hashCode().toLong() and 0xFFFFFFFFL
        return "%08x-0000-0000-0000-%012x".format(n, n)
    }

    private val battisti = CreditDto(1, "Lucio Battisti", null, "Written-By")
    private val twoTracks = arrayOf(track("A1", "Le tre verità"), track("A2", "Dio mio no"))

    @Test
    fun peopleDiscogsDoesNotHaveAreAddedOnTheirTracksAndFlagged() {
        val result = CreditMerge.merge(
            record(*twoTracks),
            MbRelease("m", listOf(mbTrack("A1", "Le tre verità"), mbTrack("A2", "Dio mio no", "Alberto Radius" to "Guitar", "Franz Di Cioccio" to "Drums"))),
            emptyMap(),
        )
        val added = result.record.tracklist[1].credits
        assertEquals(listOf("Alberto Radius" to "Guitar", "Franz Di Cioccio" to "Drums"), added.map { it.name to it.role })
        assertTrue(added.all { it.mb && it.artistId >= MusicBrainzCredits.SYNTHETIC_BASE })
        assertEquals(2, result.added)
    }

    @Test
    fun aPersonKnownElsewhereInTheCatalogKeepsTheirDiscogsId() {
        val result = CreditMerge.merge(
            record(*twoTracks),
            MbRelease("m", listOf(mbTrack("A1", "Le tre verità", "Mogol" to "Lyrics By"), mbTrack("A2", "Dio mio no"))),
            idByName = mapOf("mogol" to 77L),
        )
        assertEquals(77L, result.record.tracklist[0].credits.single().artistId)
    }

    @Test
    fun aPersonOfTheRecordKeepsTheirIdEvenWithAnAccentOrHomonymNumber() {
        val r = record(*twoTracks, credits = listOf(CreditDto(5, "Détto Mariano (2)", null, "Conductor")))
        val result = CreditMerge.merge(r, MbRelease("m", listOf(mbTrack("A1", "Le tre verità", "Detto Mariano" to "Lyrics By"), mbTrack("A2", "Dio mio no"))), emptyMap())
        assertEquals(5L, result.record.tracklist[0].credits.single().artistId)
    }

    @Test
    fun aDuplicateOfTheSameKindKeepsDiscogs() {
        // Discogs has Battisti as writer on the release; MusicBrainz says composer: Discogs stays, nothing added.
        val result = CreditMerge.merge(record(*twoTracks, credits = listOf(battisti)), MbRelease("m", listOf(mbTrack("A1", "Le tre verità", "Lucio Battisti" to "Composed By"), mbTrack("A2", "Dio mio no"))), emptyMap())
        assertEquals(0, result.added)
        assertEquals(listOf(battisti), result.record.credits)
    }

    @Test
    fun aDifferentKindIsAddedForTheSamePerson() {
        val result = CreditMerge.merge(record(*twoTracks, credits = listOf(battisti)), MbRelease("m", listOf(mbTrack("A1", "Le tre verità", "Lucio Battisti" to "Vocals"), mbTrack("A2", "Dio mio no"))), emptyMap())
        assertEquals("Vocals", result.record.tracklist[0].credits.single().role)
    }

    @Test
    fun sameInstrumentKeepsDiscogsButMoreInstrumentsReplaceIt() {
        val guitar = CreditDto(9, "Franco Mussida", null, "Guitar")
        val same = CreditMerge.merge(record(*twoTracks, credits = listOf(guitar)), MbRelease("m", listOf(mbTrack("A1", "Le tre verità", "Franco Mussida" to "Electric Guitar"), mbTrack("A2", "Dio mio no", "Franco Mussida" to "Electric Guitar"))), emptyMap())
        assertEquals(listOf(guitar), same.record.credits)
        assertEquals(0, same.replaced)

        val keys = CreditDto(10, "Flavio Premoli", null, "Keyboards")
        val more = CreditMerge.merge(record(*twoTracks, credits = listOf(keys)), MbRelease("m", listOf(mbTrack("A1", "Le tre verità"), mbTrack("A2", "Dio mio no", "Flavio Premoli" to "Organ", "Flavio Premoli" to "Piano", "Flavio Premoli" to "Tambourine"))), emptyMap())
        assertTrue(more.record.credits.isEmpty())
        assertEquals(listOf("Organ", "Piano", "Tambourine"), more.record.tracklist[1].credits.map { it.role })
        assertTrue(more.record.tracklist[1].credits.all { it.mb && it.artistId == 10L })
        assertEquals(1, more.replaced)
    }

    @Test
    fun theTracksWhereAPersonPlaysReplaceADiscogsCreditThatSaysNone() {
        val bass = CreditDto(11, "Giorgio Piazza", null, "Bass")
        val result = CreditMerge.merge(record(*twoTracks, credits = listOf(bass)), MbRelease("m", listOf(mbTrack("A1", "Le tre verità"), mbTrack("A2", "Dio mio no", "Giorgio Piazza" to "Bass Guitar"))), emptyMap())
        assertTrue(result.record.credits.isEmpty())
        assertEquals("Bass Guitar", result.record.tracklist[1].credits.single().role)
    }

    @Test
    fun aCreditMixingKindsStaysAsDiscogsHasIt() {
        val mixed = CreditDto(12, "Mogol", null, "Vocals, Lyrics By")
        val result = CreditMerge.merge(record(*twoTracks, credits = listOf(mixed)), MbRelease("m", listOf(mbTrack("A1", "Le tre verità", "Mogol" to "Guitar"), mbTrack("A2", "Dio mio no"))), emptyMap())
        assertEquals(listOf(mixed), result.record.credits)
        assertEquals(0, result.added)
    }

    @Test
    fun tracksAreMatchedByTitleWhenThePositionsDiffer() {
        val r = record(track("1", "Pensieri e parole"), track("2", "Mi ritorni in mente"))
        val matched = CreditMerge.matchTracks(r, listOf(MbTrack("A1", "Mi ritorni in mente", emptyList()), MbTrack("A2", "Pensieri e parole", emptyList())))
        assertEquals(mapOf(0 to 1, 1 to 0), matched)
    }

    @Test
    fun anotherEditionIsNotGuessed() {
        val r = record(track("A1", "One"), track("A2", "Two"), track("A3", "Three"), track("A4", "Four"))
        assertEquals(emptyMap<Int, Int>(), CreditMerge.matchTracks(r, listOf(MbTrack("1", "Alpha", emptyList()), MbTrack("2", "Beta", emptyList()), MbTrack("3", "Gamma", emptyList()), MbTrack("4", "Delta", emptyList()), MbTrack("5", "Eps", emptyList()))))
    }

    @Test
    fun homonymsAreNotUsedToIdentifyAPerson() {
        val a = record(track("A1", "x", CreditDto(1, "John Smith", null, "Bass")))
        val b = record(track("A1", "x", CreditDto(2, "John Smith", null, "Guitar")), credits = listOf(CreditDto(3, "Mogol", null, "Lyrics By")))
        val ids = CreditMerge.idsByName(listOf(a, b))
        assertEquals(mapOf("mogol" to 3L), ids)
    }

    @Test
    fun recordsSavedBeforeMusicBrainzCreditsStillDecode() {
        // An added record (added.db) or a backup written by an older version has no "mb" on its credits.
        val old = """{"instanceKey":"9","releaseId":9,"title":"T","artistsDisplay":"A","formatDisplay":"LP","catalogNumber":"","labelDisplay":"","folder":"","dateAdded":"",
            "credits":[{"artistId":3,"name":"Mogol","role":"Lyrics By"}],"tracklist":[{"position":"A1","title":"x","credits":[{"artistId":4,"name":"Eno","role":"Producer","tracks":"A1"}]}]}"""
        val record = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString<RecordDto>(old)
        assertTrue(record.credits.none { it.mb } && record.tracklist.single().credits.none { it.mb })
        // And a newer file read by the app as it is now, or by an older one that ignores unknown keys, keeps the credit.
        val withMb = kotlinx.serialization.json.Json.encodeToString(CreditDto.serializer(), CreditDto(1, "A", null, "Guitar", null, mb = true))
        assertTrue("\"mb\":true" in withMb)
    }

    @Test
    fun instrumentIsTheHeadwordOfTheRole() {
        assertEquals(CreditMerge.instrument("Electric Guitar"), CreditMerge.instrument("Guitar"))
        assertEquals("bass", CreditMerge.instrument("Bass Guitar"))
        assertEquals("drum", CreditMerge.instrument("Drums [Drum Set]"))
        assertEquals("vocal", CreditMerge.instrument("Lead Vocals"))
        assertEquals("keyboard", CreditMerge.instrument("Keyboards"))
    }
}
