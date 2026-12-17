package com.ilsecondodasinistra.discography.core.model

data class Artist(
    val id: Long,
    val name: String,
    val realName: String?,
    val profile: String?,
    val imagePath: String?,
    val members: List<String>,
    val groups: List<String>,
    val nameVariations: List<String>,
)

/** A record where the artist appears, either as main artist or in the credits. */
data class ArtistAppearance(
    val record: RecordSummary,
    val isMainArtist: Boolean,
    val roles: List<String>,
)

data class ArtistWithCount(val artist: Artist, val recordCount: Int)

/** A band and the names of its members as Discogs lists them (past ones too). */
data class ArtistMembers(val name: String, val members: List<String>)

/** Just enough to list and pick an artist. */
data class ArtistRef(val id: Long, val name: String)

/** Most present main artist and most recurring credited musician across the collection. */
data class TopArtists(val main: ArtistWithCount?, val credited: ArtistWithCount?)
