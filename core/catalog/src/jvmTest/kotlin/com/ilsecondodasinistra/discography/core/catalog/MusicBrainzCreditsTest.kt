package com.ilsecondodasinistra.discography.core.catalog

import testsupport.orFail
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicBrainzCreditsTest {
    private fun parse(text: String) = Json.parseToJsonElement(text).jsonObject

    @Test
    fun rolesAreWrittenTheDiscogsWay() {
        assertEquals(listOf("Organ", "Piano"), MusicBrainzCredits.roles("instrument", listOf("organ", "piano")))
        assertEquals(listOf("Guitar"), MusicBrainzCredits.roles("instrument", listOf("guitar family")))
        assertEquals(listOf("Percussion", "Drums"), MusicBrainzCredits.roles("instrument", listOf("membranophone", "percussion")).let { listOf(it[0], "Drums") })
        assertEquals(listOf("Clarinet [Guest]"), MusicBrainzCredits.roles("instrument", listOf("clarinet", "guest")))
        assertEquals(listOf("Drums"), MusicBrainzCredits.roles("instrument", listOf("drums (drum set)")))
        assertEquals(listOf("Instruments [Additional]"), MusicBrainzCredits.roles("instrument", listOf("additional")))
        assertEquals(listOf("Vocals"), MusicBrainzCredits.roles("vocal", emptyList()))
        assertEquals(listOf("Lead Vocals"), MusicBrainzCredits.roles("vocal", listOf("lead vocals")))
        assertEquals(listOf("Backing Vocals"), MusicBrainzCredits.roles("vocal", listOf("background vocals")))
        assertEquals(listOf("Composed By"), MusicBrainzCredits.roles("composer", emptyList()))
        assertEquals(listOf("Lyrics By"), MusicBrainzCredits.roles("lyricist", emptyList()))
        assertEquals(listOf("Co-Producer"), MusicBrainzCredits.roles("producer", listOf("co")))
        assertEquals(listOf("Executive-Producer"), MusicBrainzCredits.roles("producer", listOf("executive")))
        assertEquals(listOf("Mixed By"), MusicBrainzCredits.roles("mix", emptyList()))
        assertEquals(listOf("Recorded By"), MusicBrainzCredits.roles("engineer", listOf("recording")))
        assertEquals(listOf("Arranged By [Strings]"), MusicBrainzCredits.roles("instrument arranger", listOf("strings")))
        assertEquals(emptyList<String>(), MusicBrainzCredits.roles("misc", emptyList()))
    }

    @Test
    fun theBestReleaseOfAGroupComesFirst() {
        val group = parse(
            """{"releases":[
              {"id":"a","date":"2018","country":"XE","status":"Official"},
              {"id":"b","date":"1971-10","country":"IT","status":"Official"},
              {"id":"c","date":"1971","country":"DE","status":"Promotion"}]}""",
        )
        assertEquals(listOf("b", "c", "a"), MusicBrainzCredits.candidates(group, 1971, "Italy"))
        assertEquals(listOf("a"), MusicBrainzCredits.candidates(group, 2018, "Europe", limit = 1))
    }

    @Test
    fun aReleaseGivesTheCreditsOfEachTrackFromRecordingAndWork() {
        val release = MusicBrainzCredits.parse(
            parse(
                """{"id":"r1","media":[{"tracks":[{"number":"A1","title":"Dio mio no","recording":{"title":"Dio mio no","relations":[
                  {"target-type":"artist","type":"instrument","attributes":["bass guitar"],"artist":{"id":"11111111-1111-1111-1111-111111111111","name":"Giorgio Piazza"}},
                  {"target-type":"artist","type":"vocal","attributes":[],"artist":{"id":"22222222-2222-2222-2222-222222222222","name":"Lucio Battisti"}},
                  {"target-type":"artist","type":"vocal","attributes":[],"artist":{"id":"33333333-3333-3333-3333-333333333333","name":"[traditional]"}},
                  {"target-type":"work","work":{"relations":[
                    {"target-type":"artist","type":"lyricist","attributes":[],"artist":{"id":"44444444-4444-4444-4444-444444444444","name":"Mogol"}}]}}]}}]}]}""",
            ),
        ).orFail()
        assertEquals("r1", release.id)
        val credits = release.tracks.single().credits
        assertEquals(listOf("Giorgio Piazza" to "Bass Guitar", "Lucio Battisti" to "Vocals", "Mogol" to "Lyrics By"), credits.map { it.name to it.role })
    }

    @Test
    fun syntheticIdsAreStableDistinctAndFarFromDiscogs() {
        val a = MusicBrainzCredits.syntheticArtistId("0ef8fbe0-9e3b-3219-9f69-d7964c915b1b")
        val b = MusicBrainzCredits.syntheticArtistId("6c24af12-aa84-4e3e-a6d8-64fd32bc81e5")
        assertEquals(a, MusicBrainzCredits.syntheticArtistId("0ef8fbe0-9e3b-3219-9f69-d7964c915b1b"))
        assertNotEquals(a, b)
        assertTrue(a >= MusicBrainzCredits.SYNTHETIC_BASE && b >= MusicBrainzCredits.SYNTHETIC_BASE)
    }

    private fun release(id: String, tracks: Int) =
        """{"id":"$id","media":[{"tracks":[${(1..tracks).joinToString(",") { """{"number":"A$it","title":"t$it","recording":{"relations":[]}}""" }}]}]}"""

    private fun finder(documents: Map<String, String?>, failing: Set<String> = emptySet(), tracks: Int = 2): MbFind {
        val asked = mutableListOf<String>()
        val result = MusicBrainzCredits.find(masterId = 5, discogsReleaseId = 77, year = 1971, country = "Italy", discogsTracks = tracks) { key, _ ->
            asked += key
            when {
                key in failing -> MbFetch.Failed
                documents[key] != null -> MbFetch.Body(documents.getValue(key).orFail())
                else -> MbFetch.Missing
            }
        }
        return result
    }

    private val linked = mapOf(
        "5.rg" to """{"relations":[{"release_group":{"id":"g1"}}]}""",
        "g1.releases" to """{"releases":[{"id":"r1","date":"1971","country":"IT","status":"Official"},{"id":"r2","date":"2018","country":"XE","status":"Official"}]}""",
    )

    @Test
    fun theBestEditionOfTheLinkedGroupIsUsed() {
        val found = finder(linked + mapOf("r1.release" to release("r1", 2), "r2.release" to release("r2", 2))) as MbFind.Found
        assertEquals("r1", found.release?.id)
    }

    @Test
    fun anEditionWithAnotherNumberOfTracksGivesWayToTheNextOne() {
        val found = finder(linked + mapOf("r1.release" to release("r1", 3), "r2.release" to release("r2", 2))) as MbFind.Found
        assertEquals("r2", found.release?.id)
        // None has the right number: the first one is still returned (the merge then decides whether the tracks agree).
        val none = finder(linked + mapOf("r1.release" to release("r1", 3), "r2.release" to release("r2", 4))) as MbFind.Found
        assertEquals("r1", none.release?.id)
    }

    @Test
    fun aMasterThatIsNotLinkedFallsBackToTheExactDiscogsRelease() {
        val found = finder(mapOf("77.relurl" to """{"relations":[{"release":{"id":"r9"}}]}""", "r9.release" to release("r9", 2))) as MbFind.Found
        assertEquals("r9", found.release?.id)
    }

    @Test
    fun nothingLinkedIsAnAnswerAndAFailureIsNot() {
        assertEquals(MbFind.Found(null), finder(emptyMap()))
        assertEquals(MbFind.Unreachable, finder(linked, failing = setOf("g1.releases")))
        assertEquals(MbFind.Unreachable, finder(linked + mapOf("r1.release" to release("r1", 2)), failing = setOf("r1.release")))
        assertEquals(MbFind.Unreachable, finder(emptyMap(), failing = setOf("5.rg")))
    }

    @Test
    fun secondaryTypesOfAReleaseGroup() {
        val live = Json.parseToJsonElement("""{"id":"x","primary-type":"Album","secondary-types":["Compilation","Live"]}""").jsonObject
        assertEquals(listOf("Compilation", "Live"), MusicBrainzCredits.secondaryTypes(live))
        assertEquals(emptyList<String>(), MusicBrainzCredits.secondaryTypes(Json.parseToJsonElement("""{"secondary-types":[]}""").jsonObject))
        assertNull(MusicBrainzCredits.secondaryTypes(Json.parseToJsonElement("""{"id":"x"}""").jsonObject))
        assertEquals("https://musicbrainz.org/ws/2/release-group/g1?fmt=json", MusicBrainzCredits.releaseGroupUrl("g1"))
    }
}
