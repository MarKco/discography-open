package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class GenderVerdictTest {
    private fun band(members: String) = ArtistInfo(type = "Group", memberGenders = members)
    private fun person(gender: String?) = ArtistInfo(type = "Person", gender = gender)

    @Test
    fun aBandWithAtLeastHalfWomenIsFemale() {
        assertEquals(GenderVerdict.Female, recordGenderVerdict(listOf(band("FFMM"))))
        assertEquals(GenderVerdict.Female, recordGenderVerdict(listOf(band("FFM"))))
        assertEquals(GenderVerdict.Male, recordGenderVerdict(listOf(band("FMMM"))))
    }

    @Test
    fun unknownMembersNeedTwoThirdsKnown() {
        // 2 of 3 known: decided on the known ones.
        assertEquals(GenderVerdict.Female, recordGenderVerdict(listOf(band("FF?"))))
        assertEquals(GenderVerdict.Male, recordGenderVerdict(listOf(band("MM?"))))
        // 1 of 3 known: too little.
        assertEquals(GenderVerdict.Unknown, recordGenderVerdict(listOf(band("F??"))))
        assertEquals(GenderVerdict.Unknown, recordGenderVerdict(listOf(band(""))))
    }

    @Test
    fun otherCountsAsNotFemaleAndAloneDecidesNothing() {
        assertEquals(GenderVerdict.Male, recordGenderVerdict(listOf(band("MOOF"))))
        assertEquals(GenderVerdict.Unknown, recordGenderVerdict(listOf(band("OO"))))
        assertEquals(GenderVerdict.Unknown, recordGenderVerdict(listOf(person("O"))))
    }

    @Test
    fun soloArtists() {
        assertEquals(GenderVerdict.Female, recordGenderVerdict(listOf(person("F"))))
        assertEquals(GenderVerdict.Male, recordGenderVerdict(listOf(person("M"))))
        assertEquals(GenderVerdict.Unknown, recordGenderVerdict(listOf(person(null))))
    }

    @Test
    fun severalMainArtistsUseTheSameRule() {
        // A duet of a man and a woman: half are women.
        assertEquals(GenderVerdict.Female, recordGenderVerdict(listOf(person("M"), person("F"))))
        assertEquals(GenderVerdict.Male, recordGenderVerdict(listOf(person("M"), person("M"), person("F"))))
        // A female band and a man: one of the two votes is female.
        assertEquals(GenderVerdict.Female, recordGenderVerdict(listOf(band("FF"), person("M"))))
        // One of three unknown is still enough, two of three is not.
        assertEquals(GenderVerdict.Male, recordGenderVerdict(listOf(person("M"), person("M"), person(null))))
        assertEquals(GenderVerdict.Unknown, recordGenderVerdict(listOf(person("M"), person(null), person(null))))
    }

    @Test
    fun orchestrasAndNoArtistsAreUnknown() {
        assertEquals(GenderVerdict.Unknown, recordGenderVerdict(listOf(ArtistInfo(type = "Orchestra", memberGenders = "FFFF"))))
        assertEquals(GenderVerdict.Unknown, recordGenderVerdict(emptyList()))
        assertEquals(GenderVerdict.Unknown, recordGenderVerdict(listOf(ArtistInfo())))
    }

    @Test
    fun aHandMadeVerdictWinsOnABand() {
        assertEquals(GenderVerdict.Female, recordGenderVerdict(listOf(ArtistInfo(type = "Group", gender = "F", memberGenders = "MMM"))))
    }
}
