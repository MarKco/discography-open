package com.ilsecondodasinistra.discography.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NationalityTest {
    @Test
    fun theMajorityOfMainArtistsDecides() {
        assertEquals(Nationality.Italian, recordNationality(listOf("IT")))
        assertEquals(Nationality.Italian, recordNationality(listOf("IT", "IT", "GB")))
        assertEquals(Nationality.Foreign, recordNationality(listOf("GB")))
        assertEquals(Nationality.Foreign, recordNationality(listOf("IT", "GB", "US")))
    }

    @Test
    fun aTieIsMixed() {
        assertEquals(Nationality.Mixed, recordNationality(listOf("IT", "GB")))
        assertEquals(Nationality.Mixed, recordNationality(listOf("IT", "IT", "FR", "US")))
    }

    @Test
    fun unknownArtistsDoNotVote() {
        assertEquals(Nationality.Unknown, recordNationality(emptyList()))
        assertEquals(Nationality.Unknown, recordNationality(listOf("", "")))
        assertEquals(Nationality.Italian, recordNationality(listOf("IT", "")))
        assertEquals(Nationality.Foreign, recordNationality(listOf("", "FR")))
    }

    @Test
    fun everyForeignCountryCountsTheSameAndHistoricOnesToo() {
        assertEquals(Nationality.Foreign, recordNationality(listOf("XE")))
        assertEquals(Nationality.Foreign, recordNationality(listOf("SU", "DD")))
        assertEquals(Nationality.Italian, recordNationality(listOf("it")))
    }

    @Test
    fun theVerdictIsCertainOnlyWhenEveryArtistIsKnown() {
        assertTrue(isNationalityCertain(listOf("IT", "GB")))
        assertFalse(isNationalityCertain(listOf("IT", "")))
        assertFalse(isNationalityCertain(emptyList()))
    }

    @Test
    fun aRecordIsSureOnlyWhenNoUnknownCountryCanChangeIt() {
        assertTrue(isNationalitySure(listOf("IT"), Nationality.Italian))
        assertTrue(isNationalitySure(listOf("IT", "IT", ""), Nationality.Italian))
        assertFalse(isNationalitySure(listOf("IT", ""), Nationality.Italian))
        assertFalse(isNationalitySure(listOf(""), Nationality.Italian))
        assertFalse(isNationalitySure(emptyList(), Nationality.Foreign))
        assertTrue(isNationalitySure(listOf("GB", "FR", "IT"), Nationality.Foreign))
        assertFalse(isNationalitySure(listOf("GB", "IT", ""), Nationality.Foreign))
    }

    @Test
    fun aRecordIsPossibleWhenSomeAnswerOfTheUnknownOnesMakesItSo() {
        assertTrue(isNationalityPossible(listOf("IT", ""), Nationality.Italian))
        assertTrue(isNationalityPossible(listOf(""), Nationality.Foreign))
        assertTrue(isNationalityPossible(emptyList(), Nationality.Italian))
        // One foreign and one unknown artist can't become Italian, whatever the unknown one is.
        assertFalse(isNationalityPossible(listOf("GB", ""), Nationality.Italian))
        assertTrue(isNationalityPossible(listOf("GB", ""), Nationality.Mixed))
        assertFalse(isNationalityPossible(listOf("GB"), Nationality.Italian))
    }

    @Test
    fun sureAlwaysImpliesTheCurrentVerdictAndPossible() {
        val cases = listOf(listOf("IT"), listOf("GB"), listOf("IT", "GB"), listOf("IT", ""), listOf("", ""), listOf("IT", "IT", "GB", ""))
        for (countries in cases) for (n in Nationality.entries) {
            if (isNationalitySure(countries, n)) {
                assertEquals(n, recordNationality(countries))
                assertTrue(isNationalityPossible(countries, n))
            }
            if (recordNationality(countries) == n) assertTrue("$countries $n", isNationalityPossible(countries, n))
        }
    }
}
