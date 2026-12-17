package com.ilsecondodasinistra.discography.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "records")
data class RecordEntity(
    @PrimaryKey val key: String,
    val releaseId: Long,
    val title: String,
    val artist: String,
    val year: Int?,
    val originalYear: Int?,
    val label: String,
    val catalogNumber: String,
    val formatDisplay: String,
    val formatCategory: String,
    val discCount: Int,
    val rating: Int?,
    val folder: String,
    val genres: List<String>,
    val styles: List<String>,
    val dateAdded: String,
    val released: String?,
    /** Date of the first release (`YYYY[-MM[-DD]]`); [released] is that of the pressing. */
    val originalReleased: String?,
    val coverPath: String?,
    val coverThumbPath: String?,
    val coverWidth: Int,
    val coverHeight: Int,
    val searchText: String,
    val trackTitles: List<String>,
    val creditNames: List<String>,
    val mediaCondition: String?,
    /** [com.ilsecondodasinistra.discography.core.model.LiveState] name: None, Partial or Live (what the catalog says; a person's correction is applied on top, in `added.db`). */
    @ColumnInfo(defaultValue = "None") val live: String = "None",
    /** Full catalog entry (tracklist, credits, images…), serialized JSON. */
    val detailJson: String,
)

/** Every column of [RecordEntity] except the heavy [RecordEntity.detailJson]. */
data class RecordSummaryRow(
    val key: String,
    val releaseId: Long,
    val title: String,
    val artist: String,
    val year: Int?,
    val originalYear: Int?,
    val label: String,
    val catalogNumber: String,
    val formatDisplay: String,
    val formatCategory: String,
    val discCount: Int,
    val rating: Int?,
    val folder: String,
    val genres: List<String>,
    val styles: List<String>,
    val dateAdded: String,
    val released: String?,
    /** Date of the first release (`YYYY[-MM[-DD]]`); [released] is that of the pressing. */
    val originalReleased: String?,
    val coverPath: String?,
    val coverThumbPath: String?,
    val coverWidth: Int,
    val coverHeight: Int,
    val searchText: String,
    val trackTitles: List<String>,
    val creditNames: List<String>,
    val mediaCondition: String?,
    @ColumnInfo(defaultValue = "None") val live: String = "None",
)

@Entity(tableName = "artists")
data class ArtistEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val realName: String?,
    val profile: String?,
    val imagePath: String?,
    val members: List<String>,
    val groups: List<String>,
    val nameVariations: List<String>,
    val country: String? = null,
    val type: String? = null,
    val beginYear: Int? = null,
    val endYear: Int? = null,
    @ColumnInfo(defaultValue = "0") val ended: Boolean = false,
    @ColumnInfo(defaultValue = "0") val brainzChecked: Boolean = false,
    /** "M", "F" or "O" for a person (a hand-made verdict for a band); null = unknown. */
    val gender: String? = null,
    /** One character per member of a band (M, F, O or `?`). */
    @ColumnInfo(defaultValue = "''") val memberGenders: String = "",
    /** Gender and band members were asked of MusicBrainz. */
    @ColumnInfo(defaultValue = "0") val genderChecked: Boolean = false,
)

data class ArtistNameRow(val id: Long, val name: String)

@Entity(
    tableName = "record_artists",
    primaryKeys = ["recordKey", "artistId", "role"],
    indices = [Index("artistId")],
)
data class RecordArtistEntity(
    val recordKey: String,
    val artistId: Long,
    /** Empty for the main artist, otherwise the credit role ("Guitar", "Producer"…). */
    val role: String,
    @ColumnInfo(defaultValue = "0") val isMain: Boolean,
)

data class ArtistFactRow(
    val id: Long,
    val country: String?,
    val type: String?,
    val beginYear: Int?,
    val endYear: Int?,
    val ended: Boolean,
    val gender: String?,
    val memberGenders: String,
)

/** A band (or any artist with members listed) and who is in it, for the quiz. */
data class ArtistMembersRow(val id: Long, val name: String, val members: List<String>)

/** One main artist of one copy, with what decides its gender (null columns = the artist has no MusicBrainz data). */
data class RecordArtistGenderRow(val releaseId: Long, val recordKey: String, val type: String?, val gender: String?, val memberGenders: String?)

/** One main artist of one copy with its country (null = MusicBrainz was never asked, or has none). */
data class RecordArtistCountryRow(val releaseId: Long, val recordKey: String, val country: String?)

data class ArtistLinkRow(
    val recordKey: String,
    val isMain: Boolean,
    val role: String,
    val artistId: Long,
    val name: String,
    val members: List<String>,
)

data class SeparationLinkRow(val releaseId: Long, val isMain: Boolean, val role: String, val artistId: Long, val name: String)

data class ArtistCountRow(
    @androidx.room.Embedded val artist: ArtistEntity,
    val recordCount: Int,
)

/** What identifies a copy of the collection (the key of a duplicate, `<id>-N`, can shift when the catalog is rebuilt). */
data class CopyIdentity(val key: String, val releaseId: Long, val dateAdded: String)
