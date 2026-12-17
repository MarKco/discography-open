package com.ilsecondodasinistra.discography.core.model

/** Whether the artists of a record are men or women: a band is female when at least half of its (known) members are women. */
enum class GenderVerdict { Male, Female, Unknown }

/** One voter of the half rule: a person, a band member or the verdict of a band. */
enum class GenderVote { Male, Female, Other, Unknown }

/** Share of voters whose gender must be known for a verdict; below it the answer is [GenderVerdict.Unknown]. */
private const val KNOWN_SHARE_NUM = 2
private const val KNOWN_SHARE_DEN = 3

/**
 * The half rule: with at least 2/3 of the [votes] known, [GenderVerdict.Female] when women are at least half of the
 * known ones, else [GenderVerdict.Male] (as long as some voter is a man; "other" alone is not decidable).
 */
fun halfRule(votes: List<GenderVote>): GenderVerdict {
    val known = votes.count { it != GenderVote.Unknown }
    if (votes.isEmpty() || known * KNOWN_SHARE_DEN < votes.size * KNOWN_SHARE_NUM) return GenderVerdict.Unknown
    val women = votes.count { it == GenderVote.Female }
    return when {
        women > 0 && women * 2 >= known -> GenderVerdict.Female
        votes.any { it == GenderVote.Male } -> GenderVerdict.Male
        else -> GenderVerdict.Unknown
    }
}

/** "M"/"F"/"O" (anything else = unknown) as a vote. */
fun genderVoteOf(code: Char?): GenderVote = when (code) {
    'M' -> GenderVote.Male
    'F' -> GenderVote.Female
    'O' -> GenderVote.Other
    else -> GenderVote.Unknown
}

private fun GenderVerdict.asVote(): GenderVote = when (this) {
    GenderVerdict.Male -> GenderVote.Male
    GenderVerdict.Female -> GenderVote.Female
    GenderVerdict.Unknown -> GenderVote.Unknown
}

/**
 * How one main artist votes: its own gender (a hand-made correction wins, also on a band), the verdict of a band on its
 * members, nothing for orchestras, choirs, characters and artists MusicBrainz doesn't know.
 */
fun ArtistInfo.genderVote(): GenderVote = when {
    gender != null -> genderVoteOf(gender.firstOrNull())
    type == "Group" -> halfRule(memberGenders.map { genderVoteOf(it) }).asVote()
    else -> GenderVote.Unknown
}

/** The verdict for a record from its main artists (in any order); no artists = unknown. */
fun recordGenderVerdict(artists: List<ArtistInfo>): GenderVerdict = halfRule(artists.map { it.genderVote() })
