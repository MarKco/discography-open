package com.ilsecondodasinistra.discography.core.model

import java.time.DayOfWeek

/**
 * What an answer is about, once the question is answered: tapping an option opens a sheet with what the collection says about it (the records
 * of an artist, a genre, a decade, a label, a year, a shop, the listens of a weekday, the chain of a separation…). Derived from the question and the
 * option ([QuizQuestion.detailOf]), never stored: it works for questions already in the history and the data is the collection's own at the time.
 * Options that are records have no detail: they open the record.
 */
sealed interface QuizDetail {
    /** Copies of records whose (original) year is [year]. */
    data class Year(val year: Int) : QuizDetail

    data class Decade(val decade: Int) : QuizDetail
    data class Genre(val genre: String) : QuizDetail

    /** Copies of a genre whose artists are, by majority, of this [nationality]. */
    data class GenreByNationality(val genre: String, val nationality: Nationality) : QuizDetail

    /** Copies whose first label (the one the list shows) is [label]. */
    data class Label(val label: String) : QuizDetail

    /** Copies of an artist known by the name the list shows. */
    data class ArtistNamed(val name: String) : QuizDetail

    /** Copies where the artist is a main artist, like the artist page. */
    data class ArtistRecords(val id: Long) : QuizDetail

    /** Every record where a person appears, with their roles. */
    data class Person(val id: Long) : QuizDetail

    /** A person known only by name (members of a band): found among the credited people, or nothing. */
    data class PersonNamed(val name: String) : QuizDetail

    /** The records where a person plays something without being their artist. */
    data class Player(val id: Long) : QuizDetail

    /** The records where [personId] plays [instrument]. */
    data class Instrument(val personId: Long, val instrument: String) : QuizDetail

    /** The records that have a track with this title. */
    data class Track(val title: String) : QuizDetail

    /** Records pressed by a label ([Pressing] variant label) or in a country (Discogs' words). */
    data class PressedBy(val label: String) : QuizDetail
    data class PressedIn(val country: String) : QuizDetail

    /** Records of artists from a country (ISO code, MusicBrainz). */
    data class ArtistsFrom(val country: String) : QuizDetail

    /** What was listened to from this decade, or on this weekday, with how much. */
    data class ListenedDecade(val decade: Int) : QuizDetail
    data class ListenedOn(val day: DayOfWeek) : QuizDetail

    /** Copies bought in a shop / in a year. */
    data class BoughtAt(val shop: String) : QuizDetail
    data class BoughtIn(val year: Int) : QuizDetail

    /** The chain of records between two people. */
    data class Chain(val from: Long, val to: Long) : QuizDetail
}

/** A number or text beside a record in a sheet: raw data, the screen words it. */
sealed interface QuizFigure {
    /** A release date as the catalog keeps it ("1975", "1975-09", "1975-09-12"). */
    data class Date(val raw: String) : QuizFigure

    /** Weight of listens (a full one is 1, half 0.5). */
    data class Listens(val weight: Float) : QuizFigure

    data class Euro(val cents: Int) : QuizFigure

    /** Text as it is, or [QuizReveal.MAIN] for "main artist". */
    data class Text(val value: String) : QuizFigure
}

/** A record of a sheet with the figure that explains why it is there ([extra] a second one). */
data class QuizSheetRow(val record: RecordSummary, val figure: QuizFigure? = null, val extra: QuizFigure? = null)

/**
 * The content of the sheet an answer opens. [title] is the thing asked about as data (a name, a label, "1970", "MONDAY", "IT": the screen words
 * decades, weekdays and countries), [artistId] a person or artist with a page of their own (0 = none).
 */
data class QuizSheet(val detail: QuizDetail, val title: String, val rows: List<QuizSheetRow>, val artistId: Long = 0)

/**
 * What tapping [option] says, after the answer; null for an option that is a record (it opens the record) and for a type with nothing more to say.
 * Derived from the question alone: type, variant, prompt (the person or artist the question is about) and the option.
 */
fun QuizQuestion.detailOf(option: QuizItem): QuizDetail? {
    val number = option.text.toIntOrNull()
    val promptArtist = (prompt.firstOrNull()?.ref as? QuizRef.Artist)?.id
    return when (type) {
        QuizType.CommonMusician, QuizType.WhoPlays, QuizType.WhoProduced, QuizType.LinkPerson ->
            (option.ref as? QuizRef.Artist)?.let { QuizDetail.Person(it.id) }
        QuizType.TopMusician -> (option.ref as? QuizRef.Artist)?.let { QuizDetail.Player(it.id) }
        QuizType.AgeAtRelease -> promptArtist?.let { QuizDetail.ArtistRecords(it) }
        QuizType.WhatPlays -> promptArtist?.let { QuizDetail.Instrument(it, option.text) }
        QuizType.CoverArtist, QuizType.ArtistBorn ->
            (option.ref as? QuizRef.Artist)?.let { QuizDetail.ArtistRecords(it.id) } ?: QuizDetail.ArtistNamed(option.text)
        QuizType.TracklistRecord -> if (variant == QuizVariant.ODD) QuizDetail.Track(option.text) else null
        // Every option is a record (a song is tapped through its record): the ref opens it.
        QuizType.LyricVerse -> null
        QuizType.YearCount -> number?.let { QuizDetail.Year(it) }
        QuizType.WhichYear -> number?.let { if (variant == QuizVariant.DECADE) QuizDetail.Decade(it) else QuizDetail.Year(it) }
        QuizType.CollectionTop -> when (variant) {
            QuizVariant.GENRE -> QuizDetail.Genre(option.text)
            QuizVariant.DECADE -> number?.let { QuizDetail.Decade(it) }
            QuizVariant.ARTIST -> QuizDetail.ArtistNamed(option.text)
            else -> QuizDetail.Label(option.text)
        }
        QuizType.NationalityGenre, QuizType.NationalityShare ->
            QuizDetail.GenreByNationality(option.text, if (variant == QuizVariant.FOREIGN) Nationality.Foreign else Nationality.Italian)
        QuizType.ArtistCount -> promptArtist?.let { QuizDetail.ArtistRecords(it) }
        QuizType.Pressing ->
            if (variant == QuizVariant.COUNTRY) QuizDetail.PressedIn(option.text) else QuizDetail.PressedBy(option.text)
        QuizType.ArtistOrigin -> QuizDetail.ArtistsFrom(option.text)
        QuizType.NotMember -> QuizDetail.PersonNamed(option.text)
        QuizType.ListenStats -> when (variant) {
            QuizVariant.DECADE -> number?.let { QuizDetail.ListenedDecade(it) }
            QuizVariant.WEEKDAY -> runCatching { DayOfWeek.valueOf(option.text) }.getOrNull()?.let { QuizDetail.ListenedOn(it) }
            else -> null
        }
        QuizType.Money -> when (variant) {
            QuizVariant.SHOP -> QuizDetail.BoughtAt(option.text)
            QuizVariant.BOUGHT_YEAR -> number?.let { QuizDetail.BoughtIn(it) }
            else -> null
        }
        QuizType.Separation -> {
            val from = promptArtist
            val to = (prompt.getOrNull(1)?.ref as? QuizRef.Artist)?.id
            if (from != null && to != null) QuizDetail.Chain(from, to) else null
        }
        // The options are records: they open the record.
        QuizType.WhichFirst, QuizType.Ordering, QuizType.Longest, QuizType.MostWanted, QuizType.NotInRecord,
        QuizType.BornYear, QuizType.Arrival, QuizType.CoverTitle,
        -> null
    }
}

/** What the collection says about [detail]: the sheet an answer opens. Rows are ordered by what explains them (listens, then dates). */
fun QuizData.sheet(detail: QuizDetail): QuizSheet = when (detail) {
    is QuizDetail.Year -> byDate(detail, detail.year.toString(), artistId = 0) { (it.originalYear ?: it.year) == detail.year }
    is QuizDetail.Decade -> byDate(detail, detail.decade.toString(), artistId = 0) { it.decade == detail.decade }
    is QuizDetail.Genre -> byDate(detail, detail.genre, artistId = 0) { detail.genre in it.genres }
    is QuizDetail.GenreByNationality ->
        byDate(detail, detail.genre, artistId = 0) { detail.genre in it.genres && recordNationality(countriesOf(it)) == detail.nationality }
    is QuizDetail.Label -> byDate(detail, detail.label, artistId = 0) { it.label == detail.label }
    is QuizDetail.ArtistNamed -> {
        val artistId = copies.firstOrNull { it.artist == detail.name }?.let { mainArtists[it.releaseId].orEmpty().singleOrNull()?.first } ?: 0L
        byDate(detail, detail.name, artistId) { it.artist == detail.name }
    }
    is QuizDetail.ArtistRecords -> {
        val releases = mainReleases[detail.id].orEmpty()
        byDate(detail, names[detail.id].orEmpty(), detail.id) { it.releaseId in releases }
    }
    is QuizDetail.Person -> person(detail, detail.id)
    is QuizDetail.Player -> {
        val rows = playerReleases[detail.id].orEmpty().mapNotNull { release ->
            byRelease[release]?.let { QuizSheetRow(it, QuizFigure.Text(played(detail.id, release)), dateFigure(it)) }
        }
        QuizSheet(detail, names[detail.id].orEmpty(), rows.sortedWith(compareBy<QuizSheetRow>({ (it.extra as QuizFigure.Date).raw }, { it.record.title })), detail.id)
    }
    is QuizDetail.PersonNamed -> {
        val wanted = QuizData.normalizeTrack(detail.name)
        val id = names.entries.firstOrNull { QuizData.normalizeTrack(it.value) == wanted }?.key
        if (id != null) person(detail, id).copy(title = detail.name) else QuizSheet(detail, detail.name, emptyList())
    }
    is QuizDetail.Instrument -> {
        val key = detail.instrument.lowercase()
        val rows = instrumentReleases[detail.personId].orEmpty().mapNotNull { release ->
            val played = instruments[detail.personId]?.get(release)
            if (played == null || key !in played.keys) null
            else byRelease[release]?.let { QuizSheetRow(it, QuizFigure.Text(played.values.joinToString(", "))) }
        }
        QuizSheet(detail, names[detail.personId].orEmpty(), rows.sortedWith(dateOrder), detail.personId)
    }
    is QuizDetail.Track -> {
        val owners = trackOwners[QuizData.normalizeTrack(detail.title)].orEmpty()
        QuizSheet(detail, detail.title, owners.mapNotNull { byRelease[it] }.map { QuizSheetRow(it, dateFigure(it)) }.sortedWith(dateOrder))
    }
    is QuizDetail.PressedBy -> byDate(detail, detail.label, artistId = 0) { r -> factsByRelease[r.releaseId]?.labels?.any { it.equals(detail.label, ignoreCase = true) } == true }
    is QuizDetail.PressedIn -> byDate(detail, detail.country, artistId = 0) { r -> factsByRelease[r.releaseId]?.country == detail.country }
    is QuizDetail.ArtistsFrom -> {
        val releases = artistEntries.values.filter { it.info.country == detail.country }.flatMapTo(HashSet()) { mainReleases[it.id].orEmpty() }
        byDate(detail, detail.country, artistId = 0) { it.releaseId in releases }
    }
    is QuizDetail.ListenedDecade -> {
        val rows = listenWeight.mapNotNull { (release, weight) -> byRelease[release]?.takeIf { it.decade == detail.decade }?.let { QuizSheetRow(it, QuizFigure.Listens(weight)) } }
        QuizSheet(detail, detail.decade.toString(), rows.sortedWith(compareByDescending<QuizSheetRow> { (it.figure as QuizFigure.Listens).weight }.thenBy { it.record.title }))
    }
    is QuizDetail.ListenedOn -> {
        val perRelease = listens.filter { it.releaseId in byRelease && it.startTime(zone).dayOfWeek == detail.day }.groupBy { it.releaseId }
        val rows = perRelease.map { (release, l) -> QuizSheetRow(byRelease.getValue(release), QuizFigure.Listens(l.sumOf { it.weight.toDouble() }.toFloat())) }
        QuizSheet(detail, detail.day.name, rows.sortedWith(compareByDescending<QuizSheetRow> { (it.figure as QuizFigure.Listens).weight }.thenBy { it.record.title }))
    }
    is QuizDetail.BoughtAt -> purchases(detail, detail.shop, showShop = false) { it.shop?.name == detail.shop }
    is QuizDetail.BoughtIn -> purchases(detail, detail.year.toString(), showShop = true) { it.date?.year == detail.year }
    is QuizDetail.Chain -> {
        val result = separation.find(detail.from, detail.to)
        val rows = result?.hops?.mapIndexedNotNull { i, hop ->
            byRelease[hop.releaseId]?.let { QuizSheetRow(it, QuizFigure.Text("${result.people[i].name} → ${result.people[i + 1].name}")) }
        }.orEmpty()
        QuizSheet(detail, "${names[detail.from].orEmpty()} → ${names[detail.to].orEmpty()}", rows, artistId = detail.from)
    }
}

/** What [person] plays on [release], as Discogs words it. */
private fun QuizData.played(person: Long, release: Long): String = instruments[person]?.get(release)?.values?.joinToString(", ").orEmpty()

private fun dateFigure(r: RecordSummary) = QuizFigure.Date(r.originalReleased ?: (r.originalYear ?: r.year)?.toString().orEmpty())

/** Oldest first (a date known only to the year before the same year's months), then by title. */
private val dateOrder = compareBy<QuizSheetRow>({ (it.figure as? QuizFigure.Date)?.raw ?: it.record.originalReleased ?: (it.record.originalYear ?: it.record.year)?.toString().orEmpty() }, { it.record.title })

private fun QuizData.byDate(detail: QuizDetail, title: String, artistId: Long, keep: (RecordSummary) -> Boolean): QuizSheet =
    QuizSheet(detail, title, copies.filter(keep).map { QuizSheetRow(it, dateFigure(it)) }.sortedWith(dateOrder), artistId)

/** Every record where [id] appears: main artist ([QuizReveal.MAIN]) or the roles of the credit. */
private fun QuizData.person(detail: QuizDetail, id: Long): QuizSheet {
    val rows = releasesOf[id].orEmpty().mapNotNull { release ->
        byRelease[release]?.let { record ->
            val roles = if (release in mainReleases[id].orEmpty()) QuizReveal.MAIN else credits[id]?.get(release)?.joinToString(", ").orEmpty()
            QuizSheetRow(record, QuizFigure.Text(roles), dateFigure(record))
        }
    }
    return QuizSheet(detail, names[id].orEmpty(), rows.sortedWith(compareBy<QuizSheetRow>({ (it.extra as QuizFigure.Date).raw }, { it.record.title })), id)
}

/**
 * The copies whose purchase [matches], oldest purchase first (undated last): the price and, beside it, the date or the shop ([showShop]).
 */
private fun QuizData.purchases(detail: QuizDetail, title: String, showShop: Boolean, matches: (Purchase) -> Boolean): QuizSheet {
    val rows = copies.mapNotNull { record ->
        val purchase = money[record.key]?.purchase?.takeIf(matches) ?: return@mapNotNull null
        val price = purchase.priceCents?.takeIf { purchase.kind == PurchaseKind.Purchased }?.let { QuizFigure.Euro(it) }
        val extra = if (showShop) purchase.shop?.name?.let { QuizFigure.Text(it) } else purchase.date?.let { QuizFigure.Date(it.toString()) }
        Triple(purchase.date?.toString() ?: "9999", record.title, QuizSheetRow(record, price, extra))
    }
    return QuizSheet(detail, title, rows.sortedWith(compareBy({ it.first }, { it.second })).map { it.third })
}
