package com.ilsecondodasinistra.discography.core.model

/** ISO alpha-2 code MusicBrainz gives to Italy. */
const val ITALY_CODE = "IT"

/** Whether a record is by Italian or foreign artists, decided by the majority of its main artists. */
enum class Nationality { Italian, Foreign, Mixed, Unknown }

/**
 * Each main artist votes with its country ("" = unknown, doesn't vote; a band is one vote, members are not looked at):
 * more Italian votes than foreign ones = [Nationality.Italian], the opposite = [Nationality.Foreign], a tie (an
 * Italian-foreign duo) = [Nationality.Mixed], no vote at all = [Nationality.Unknown].
 */
fun recordNationality(countries: List<String>): Nationality {
    val known = countries.filter { it.isNotEmpty() }
    if (known.isEmpty()) return Nationality.Unknown
    val italian = known.count { it.equals(ITALY_CODE, ignoreCase = true) }
    val foreign = known.size - italian
    return when {
        italian > foreign -> Nationality.Italian
        foreign > italian -> Nationality.Foreign
        else -> Nationality.Mixed
    }
}

/** Every main artist has a country: the verdict can't change when MusicBrainz answers about the others. */
fun isNationalityCertain(countries: List<String>): Boolean = countries.isNotEmpty() && countries.all { it.isNotEmpty() }

private fun List<String>.votes(): Triple<Int, Int, Int> {
    val italian = count { it.equals(ITALY_CODE, ignoreCase = true) }
    val unknown = count { it.isEmpty() }
    return Triple(italian, size - italian - unknown, unknown)
}

/**
 * [nationality] whatever the unknown countries turn out to be (Italian: more Italian votes than foreign ones even if every unknown
 * artist were foreign; Foreign likewise). Only these records can be counted without ever saying something false.
 */
fun isNationalitySure(countries: List<String>, nationality: Nationality): Boolean {
    if (countries.isEmpty()) return false
    val (italian, foreign, unknown) = countries.votes()
    return when (nationality) {
        Nationality.Italian -> italian > foreign + unknown
        Nationality.Foreign -> foreign > italian + unknown
        else -> unknown == 0 && recordNationality(countries) == nationality
    }
}

/** The record could be [nationality] once its unknown countries are known; a record without artist data could be anything. */
fun isNationalityPossible(countries: List<String>, nationality: Nationality): Boolean {
    if (countries.isEmpty()) return true
    val (italian, foreign, unknown) = countries.votes()
    return when (nationality) {
        Nationality.Italian -> italian + unknown > foreign
        Nationality.Foreign -> foreign + unknown > italian
        Nationality.Mixed -> (italian + unknown >= foreign && foreign + unknown >= italian) && italian + foreign + unknown > 0
        Nationality.Unknown -> italian + foreign == 0
    }
}
