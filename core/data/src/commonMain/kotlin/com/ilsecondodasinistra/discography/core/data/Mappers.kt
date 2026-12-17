package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.catalog.ArtistCreditDto
import com.ilsecondodasinistra.discography.core.catalog.canonicalArtists
import com.ilsecondodasinistra.discography.core.catalog.shownName
import com.ilsecondodasinistra.discography.core.catalog.CreditDto
import com.ilsecondodasinistra.discography.core.catalog.RecordDto
import com.ilsecondodasinistra.discography.core.database.ArtistEntity
import com.ilsecondodasinistra.discography.core.database.RecordEntity
import com.ilsecondodasinistra.discography.core.database.RecordSummaryRow
import com.ilsecondodasinistra.discography.core.model.Artist
import com.ilsecondodasinistra.discography.core.model.ArtistCredit
import com.ilsecondodasinistra.discography.core.model.Community
import com.ilsecondodasinistra.discography.core.model.Company
import com.ilsecondodasinistra.discography.core.model.Credit
import com.ilsecondodasinistra.discography.core.model.Format
import com.ilsecondodasinistra.discography.core.model.FormatCategory
import com.ilsecondodasinistra.discography.core.model.Identifier
import com.ilsecondodasinistra.discography.core.model.LabelCredit
import com.ilsecondodasinistra.discography.core.catalog.OriginalRelease
import com.ilsecondodasinistra.discography.core.model.LiveState
import com.ilsecondodasinistra.discography.core.model.Record
import com.ilsecondodasinistra.discography.core.model.RecordImage
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.model.Track
import com.ilsecondodasinistra.discography.core.model.TrackType

internal fun RecordDto.toEntity(detailJson: String): RecordEntity {
    val cover = images.firstOrNull()
    val credited = credits.map { it.anv ?: it.name } + tracklist.flatMap { t -> t.credits.map { it.anv ?: it.name } }
    // The name printed on the cover stays searchable although the list shows the main name.
    val coverNames = artists.mapNotNull { it.anv }
    val haystack = listOf(artistsDisplay, title, labelDisplay, catalogNumber, folder) +
        labels.map { it.name } + artists.map { it.name } + coverNames + credited + tracklist.map { it.title } + genres + styles
    return RecordEntity(
        key = instanceKey,
        releaseId = releaseId,
        title = title,
        artist = canonicalArtists(),
        year = year,
        originalYear = originalYear,
        label = labels.firstOrNull()?.name ?: labelDisplay.substringBefore(",").trim(),
        catalogNumber = catalogNumber,
        formatDisplay = formatDisplay,
        formatCategory = FormatCategory.fromFormat(formatDisplay, discCount).name,
        discCount = discCount,
        rating = rating,
        folder = folder,
        genres = genres,
        styles = styles,
        dateAdded = dateAdded,
        released = released,
        // Records added before this field existed: what the pressing itself tells (a background job asks the rest).
        originalReleased = originalReleased ?: OriginalRelease.resolve(originalYear ?: year, released),
        coverPath = cover?.path,
        coverThumbPath = cover?.thumbPath,
        coverWidth = cover?.width ?: 0,
        coverHeight = cover?.height ?: 0,
        searchText = SearchNormalizer.normalize(haystack.distinct().joinToString(" ")),
        trackTitles = tracklist.filter { it.type == "track" }.map { it.title },
        creditNames = credited.distinct(),
        mediaCondition = mediaCondition,
        live = live.name,
        detailJson = detailJson,
    )
}

internal fun RecordSummaryRow.toModel() = RecordSummary(
    key = key,
    releaseId = releaseId,
    title = title,
    artist = artist,
    year = year,
    originalYear = originalYear,
    label = label,
    catalogNumber = catalogNumber,
    formatDisplay = formatDisplay,
    formatCategory = FormatCategory.valueOf(formatCategory),
    discCount = discCount,
    rating = rating,
    folder = folder,
    genres = genres,
    styles = styles,
    dateAdded = dateAdded,
    released = released,
    originalReleased = originalReleased,
    cover = coverPath?.let { RecordImage(it, coverThumbPath ?: it, coverWidth, coverHeight) },
    searchText = searchText,
    trackTitles = trackTitles,
    creditNames = creditNames,
    mediaCondition = mediaCondition,
    live = LiveState.of(live),
)

internal fun RecordEntity.toSummaryRow() = RecordSummaryRow(
    key, releaseId, title, artist, year, originalYear, label, catalogNumber, formatDisplay, formatCategory,
    discCount, rating, folder, genres, styles, dateAdded, released, originalReleased, coverPath, coverThumbPath, coverWidth, coverHeight, searchText, trackTitles, creditNames, mediaCondition, live,
)

internal fun RecordEntity.toModel(dto: RecordDto) = Record(
    summary = toSummaryRow().toModel(),
    masterId = dto.masterId,
    artists = dto.artists.map { ArtistCredit(it.artistId, dto.shownName(it), it.join) },
    coverArtist = dto.artistsDisplay,
    released = dto.released,
    country = dto.country,
    labels = dto.labels.map { LabelCredit(it.name, it.catno) },
    formats = dto.formats.map { Format(it.name, it.qty, it.descriptions, it.text) },
    tracklist = dto.tracklist.map { t ->
        Track(
            position = t.position,
            type = when (t.type) { "heading" -> TrackType.Heading; "index" -> TrackType.Index; else -> TrackType.Track },
            title = t.title,
            duration = t.duration,
            artists = t.artists.map { it.toModel() },
            credits = t.credits.map { it.toModel() },
        )
    },
    credits = dto.credits.map { it.toModel() },
    companies = dto.companies.map { Company(it.name, it.role, it.catno) },
    identifiers = dto.identifiers.map { Identifier(it.type, it.value, it.description) },
    images = dto.images.map { RecordImage(it.path, it.thumbPath, it.width, it.height) },
    releaseNotes = dto.releaseNotes,
    community = Community(dto.communityRating, dto.communityRatingCount, dto.communityHave, dto.communityWant),
    mediaCondition = dto.mediaCondition,
    sleeveCondition = dto.sleeveCondition,
    collectionNotes = dto.collectionNotes,
    estimatedWeight = dto.estimatedWeight,
)

private fun ArtistCreditDto.toModel() = ArtistCredit(artistId, anv ?: name, join)

private fun CreditDto.toModel() = Credit(artistId, anv ?: name, role, tracks, mb, main)

internal fun ArtistEntity.toModel() = Artist(id, name, realName, profile, imagePath, members, groups, nameVariations)
