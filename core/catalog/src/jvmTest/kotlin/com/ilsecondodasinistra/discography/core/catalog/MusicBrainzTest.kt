package com.ilsecondodasinistra.discography.core.catalog

import testsupport.orFail
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MusicBrainzTest {
    private fun response(vararg artists: String) = Json.parseToJsonElement("""{"artists":[${artists.joinToString(",")}]}""").jsonObject

    private fun artist(name: String, score: Int, country: String? = null, area: String? = null, begin: String? = null, id: String = "x") = buildString {
        append("""{"id":"$id","name":"$name","score":$score""")
        country?.let { append(""","country":"$it"""") }
        area?.let { append(""","area":{"iso-3166-1-codes":["$it"]}""") }
        begin?.let { append(""","begin-area":{"iso-3166-1-codes":["$it"]}""") }
        append("}")
    }

    @Test
    fun picksTheExactNameWithItsCountry() {
        val match = MusicBrainz.pick("Pink Floyd", response(artist("Pink Floyd", 100, country = "GB", id = "a"), artist("Pink Floyds", 90, country = "US"))).orFail()
        assertEquals("GB", match.country)
        assertEquals("a", match.id)
        assertEquals(1, match.exactMatches)
    }

    @Test
    fun ignoresCaseAccentsAndPunctuation() {
        assertEquals("FR", MusicBrainz.pick("Mylène Farmer", response(artist("Mylene Farmer", 100, country = "FR")))?.country)
        assertEquals("US", MusicBrainz.pick("P!nk", response(artist("Pnk", 100, country = "US")))?.country)
    }

    @Test
    fun fallsBackToTheAreaThenTheBeginArea() {
        assertEquals("IT", MusicBrainz.pick("Premiata", response(artist("Premiata", 100, area = "IT")))?.country)
        assertEquals("IT", MusicBrainz.pick("Premiata", response(artist("Premiata", 100, begin = "IT")))?.country)
    }

    @Test
    fun prefersAMatchThatKnowsACountryAndCountsHomonyms() {
        val match = MusicBrainz.pick("Genesis", response(artist("Genesis", 100, id = "1"), artist("Genesis", 95, country = "GB", id = "2"))).orFail()
        assertEquals("2", match.id)
        assertEquals(2, match.exactMatches)
    }

    @Test
    fun rejectsLowScoresAndOtherNames() {
        assertNull(MusicBrainz.pick("Yes", response(artist("Yes", 60, country = "GB"))))
        assertNull(MusicBrainz.pick("Yes", response(artist("Yes Sir", 100, country = "GB"))))
    }

    @Test
    fun searchUrlQuotesTheName() {
        assertEquals(
            "https://musicbrainz.org/ws/2/artist/?query=artist%3A%22Emerson%2C+Lake+%26+Palmer%22&fmt=json&limit=5",
            MusicBrainz.searchUrl("Emerson, Lake & Palmer"),
        )
    }

    @Test
    fun nationsOfTheUnitedKingdomCountAsGb() {
        val england = """{"id":"x","name":"Sting","score":100,"area":{"name":"England","type":"Subdivision"}}"""
        assertEquals("GB", MusicBrainz.pick("Sting", response(england))?.country)
        val city = """{"id":"x","name":"Sting","score":100,"area":{"name":"Seattle","type":"City"}}"""
        assertNull(MusicBrainz.pick("Sting", response(city))?.country)
    }

    @Test
    fun readsTypeAndLifeSpan() {
        val group = """{"id":"x","name":"Beastie Boys","score":100,"country":"US","type":"Group","life-span":{"begin":"1979","end":"2014","ended":true}}"""
        val match = MusicBrainz.pick("Beastie Boys", response(group)).orFail()
        assertEquals("Group", match.type)
        assertEquals(1979, match.beginYear)
        assertEquals(2014, match.endYear)
        assertEquals(true, match.ended)
        val person = """{"id":"x","name":"Sting","score":100,"type":"Person","life-span":{"begin":"1951-10-02","ended":null}}"""
        val p = MusicBrainz.pick("Sting", response(person)).orFail()
        assertEquals(1951, p.beginYear)
        assertEquals(false, p.ended)
    }

    @Test
    fun readsTheGenderOfAPerson() {
        fun gender(value: String) = MusicBrainz.pick("A", response("""{"id":"a","name":"A","score":100,"type":"Person","gender":"$value"}"""))?.gender
        assertEquals("M", gender("male"))
        assertEquals("F", gender("Female"))
        assertEquals("O", gender("non-binary"))
        assertNull(gender("not applicable"))
        assertNull(MusicBrainz.pick("A", response(artist("A", 100)))?.gender)
    }

    @Test
    fun listsTheMembersOfABandOnce() {
        val lookup = Json.parseToJsonElement(
            """{"relations":[
                {"type":"member of band","direction":"backward","artist":{"id":"p1","name":"One"}},
                {"type":"member of band","direction":"backward","artist":{"id":"p2","name":"Two"}},
                {"type":"member of band","direction":"backward","artist":{"id":"p1","name":"One"}},
                {"type":"member of band","direction":"forward","artist":{"id":"band","name":"Other band"}},
                {"type":"collaboration","direction":"backward","artist":{"id":"p3","name":"Three"}}
            ]}""",
        ).jsonObject
        assertEquals(listOf("p1", "p2"), MusicBrainz.memberIds(lookup))
    }

    @Test
    fun gendersOfASearchByIdsKeepTheMemberOrder() {
        val search = response(
            """{"id":"p2","name":"Two","gender":"female"}""",
            """{"id":"p1","name":"One","gender":"male"}""",
            """{"id":"p4","name":"Four"}""",
        )
        val known = MusicBrainz.genders(search)
        assertEquals(mapOf("p2" to "F", "p1" to "M"), known)
        assertEquals("MF??", MusicBrainz.memberGenders(listOf("p1", "p2", "p3", "p4"), known))
        assertEquals("", MusicBrainz.memberGenders(emptyList(), known))
    }

    @Test
    fun searchByIdsQuotesTheQuery() {
        val url = MusicBrainz.searchByIdsUrl(listOf("a", "b"))
        assertEquals("https://musicbrainz.org/ws/2/artist/?query=arid%3A%28a+OR+b%29&fmt=json&limit=100", url)
        assertEquals("https://musicbrainz.org/ws/2/artist/abc?inc=artist-rels&fmt=json", MusicBrainz.lookupUrl("abc"))
    }
}
