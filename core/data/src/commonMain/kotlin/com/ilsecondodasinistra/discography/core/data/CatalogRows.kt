package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.catalog.ArtistDto
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.catalog.withCreditOverride
import com.ilsecondodasinistra.discography.core.database.ArtistEntity
import com.ilsecondodasinistra.discography.core.database.RecordArtistEntity
import com.ilsecondodasinistra.discography.core.database.RecordEntity
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Room rows for a set of catalog records: the records, their credited artists and the links. */
internal class CatalogRows(
    val records: List<RecordEntity>,
    val artists: List<ArtistEntity>,
    val links: List<RecordArtistEntity>,
) {
    companion object {
        fun build(records: List<RecordDto>, artistDetails: List<ArtistDto>, json: Json): CatalogRows {
            // The same artist can come from the catalog and from an added record: the one MusicBrainz was asked about wins.
            val known = artistDetails.groupBy { it.id }.mapNotNull { (id, same) -> same.maxByOrNull { (if (it.brainzChecked) 1 else 0) + (if (it.genderChecked) 1 else 0) }?.let { id to it } }.toMap()
            // Discogs spells a credit differently from release to release ("Herbert von/Von Karajan"): the artist's own name wins.
            val records = records.map { it.withCreditOverride() }.map { r -> r.copy(artists = r.artists.map { c -> known[c.artistId]?.name?.takeIf { it.isNotBlank() }?.let { c.copy(name = it) } ?: c }) }
            val entities = records.map { it.toEntity(json.encodeToString(it)) }
            val links = records.flatMap { record ->
                record.artists.map { RecordArtistEntity(record.instanceKey, it.artistId, role = "", isMain = true) } +
                    (record.credits + record.tracklist.flatMap { it.credits })
                        .map { RecordArtistEntity(record.instanceKey, it.artistId, it.role, isMain = false) }
            }.distinctBy { Triple(it.recordKey, it.artistId, it.role) }

            val credited = records.flatMap { r ->
                r.artists.map { it.artistId to it.name } +
                    (r.credits + r.tracklist.flatMap { it.credits }).map { it.artistId to it.name }
            }.distinctBy { it.first }
            val artists = credited.map { (id, name) ->
                known[id]?.let {
                    ArtistEntity(it.id, it.name, it.realName, it.profile, it.imagePath, it.members, it.groups, it.nameVariations, it.country, it.type, it.beginYear, it.endYear, it.ended, it.brainzChecked, it.gender, it.memberGenders, it.genderChecked)
                } ?: ArtistEntity(id, name, null, null, null, emptyList(), emptyList(), emptyList())
            }
            return CatalogRows(entities, artists, links)
        }
    }
}
