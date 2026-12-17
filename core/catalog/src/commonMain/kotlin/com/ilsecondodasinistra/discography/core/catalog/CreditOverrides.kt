package com.ilsecondodasinistra.discography.core.catalog

/**
 * Releases whose main artists are replaced by hand, by release id (so every copy and every collection gets it).
 * Discogs credits "Over-Nite Sensation" and "The Grand Wazoo" to the band alone ("The Mothers"), here they
 * are shown as albums of two artists like "One Size Fits All". Hand-made data: extend it like the shop table; the cover text
 * (`artistsDisplay`) is left alone. Applied at runtime by `CatalogRows.build`, so changing it needs a DB version bump.
 */
private val ZAPPA_AND_THE_MOTHERS = listOf(
    ArtistCreditDto(92623, "Frank Zappa", join = "And"),
    ArtistCreditDto(286086, "The Mothers", anv = "The Mothers Of Invention"),
)

private val CREDIT_OVERRIDES: Map<Long, List<ArtistCreditDto>> = mapOf(
    8890266L to ZAPPA_AND_THE_MOTHERS, // Over-Nite Sensation
    5002942L to ZAPPA_AND_THE_MOTHERS, // The Grand Wazoo
)

/** The record with the hand-made main artists of [CREDIT_OVERRIDES], or unchanged. */
fun RecordDto.withCreditOverride(): RecordDto = CREDIT_OVERRIDES[releaseId]?.let { copy(artists = it) } ?: this
