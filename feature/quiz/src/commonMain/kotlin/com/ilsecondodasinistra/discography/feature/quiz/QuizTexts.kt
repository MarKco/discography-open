package com.ilsecondodasinistra.discography.feature.quiz

import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_category_lyrics
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_lyric_verse
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_verse_song
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_verse_disc
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_year_count
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_who_produced
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_who_plays
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_which_year
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_which_first
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_what_plays
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_tracklist
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_top_musician
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_separation
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_pressing
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_ordering
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_not_member
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_not_in_record
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_nationality_share
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_nationality_genre
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_most_wanted
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_money
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_longest
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_listen_stats
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_link
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_cover_title
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_cover_artist
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_common_musician
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_collection_top
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_born_year
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_artist_origin
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_artist_count
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_artist_born
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_arrival
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_type_age
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reveal_want
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reveal_tracks
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reveal_share
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reveal_records
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reveal_rating
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reveal_plays
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reveal_never
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reveal_minutes
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reveal_main
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reveal_listens_half
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reveal_listens
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reveal_link
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reveal_last_listen
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reveal_have
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reveal_born
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_year_count
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_worth
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_who_produced
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_who_plays
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_which_year
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_which_first_two_later
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_which_first_two_earlier
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_which_first_many_later
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_which_first_many_earlier
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_which_decade
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_what_plays_single
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_what_plays_both
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_tracks_which
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_tracks_odd
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_top_musician
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_top_label
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_top_genre
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_top_decade
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_top_artist
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_separation
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_pressing_label
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_pressing_country
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_paid
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_ordering_later
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_ordering_earlier
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_not_member
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_not_in_record
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_nationality_share_italian
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_nationality_share_foreign
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_nationality_genre_italian
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_nationality_genre_foreign
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_most_wanted
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_most_tracks
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_most_owned
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_longest
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_listen_weekday
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_listen_recent
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_listen_oldest
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_listen_never
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_listen_most
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_listen_decade
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_link
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_last_bought
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_last_added
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_first_bought
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_first_added
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_cover_title
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_cover_artist
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_common_musician
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_bought_year
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_bought_shop
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_born_year
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_born_two_later
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_born_two_earlier
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_born_many_later
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_born_many_earlier
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_best_rated
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_artist_origin
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_artist_count
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_q_age
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_difficulty_medium
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_difficulty_hard
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_difficulty_easy
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_decade_old
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_decade_new
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_category_you
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_category_records
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_category_musicians
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_category_chronology
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.Res
import androidx.compose.runtime.Composable
import com.ilsecondodasinistra.discography.core.model.formatEuro
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.ilsecondodasinistra.discography.core.model.PartialDate
import com.ilsecondodasinistra.discography.core.model.QuizCategory
import com.ilsecondodasinistra.discography.core.model.QuizItem
import com.ilsecondodasinistra.discography.core.model.QuizOrder
import com.ilsecondodasinistra.discography.core.model.QuizQuestion
import com.ilsecondodasinistra.discography.core.model.QuizRef
import com.ilsecondodasinistra.discography.core.model.QuizReveal
import com.ilsecondodasinistra.discography.core.model.QuizType
import com.ilsecondodasinistra.discography.core.model.QuizVariant
import com.ilsecondodasinistra.discography.core.model.format

/*
 * The Italian wording of a question. The question itself carries no text (a type, a variant, records and options), so one read back
 * from the history is worded exactly like a new one.
 */

/** The question as asked. */
@Composable
internal fun QuizQuestion.wording(): String = when (type) {
    QuizType.WhichFirst -> {
        val earlier = variant == QuizVariant.EARLIER
        stringResource(
            when {
                options.size == 2 && earlier -> Res.string.feature_quiz_q_which_first_two_earlier
                options.size == 2 -> Res.string.feature_quiz_q_which_first_two_later
                earlier -> Res.string.feature_quiz_q_which_first_many_earlier
                else -> Res.string.feature_quiz_q_which_first_many_later
            },
        )
    }
    QuizType.CommonMusician -> stringResource(Res.string.feature_quiz_q_common_musician)
    QuizType.WhatPlays ->
        if (variant == QuizVariant.BOTH) stringResource(Res.string.feature_quiz_q_what_plays_both, prompt.firstOrNull()?.text.orEmpty())
        else stringResource(Res.string.feature_quiz_q_what_plays_single, prompt.firstOrNull()?.text.orEmpty())
    QuizType.CoverArtist -> stringResource(Res.string.feature_quiz_q_cover_artist)
    QuizType.TracklistRecord ->
        if (variant == QuizVariant.ODD) stringResource(Res.string.feature_quiz_q_tracks_odd) else stringResource(Res.string.feature_quiz_q_tracks_which)
    QuizType.YearCount -> stringResource(Res.string.feature_quiz_q_year_count, options.getOrNull(0)?.text.orEmpty(), options.getOrNull(1)?.text.orEmpty())
    QuizType.WhichYear ->
        stringResource(if (variant == QuizVariant.DECADE) Res.string.feature_quiz_q_which_decade else Res.string.feature_quiz_q_which_year)
    QuizType.WhoPlays -> stringResource(Res.string.feature_quiz_q_who_plays, prompt.getOrNull(1)?.text.orEmpty())
    QuizType.NotInRecord -> stringResource(Res.string.feature_quiz_q_not_in_record, prompt.firstOrNull()?.text.orEmpty())
    QuizType.CollectionTop -> stringResource(
        when (variant) {
            QuizVariant.GENRE -> Res.string.feature_quiz_q_top_genre
            QuizVariant.DECADE -> Res.string.feature_quiz_q_top_decade
            QuizVariant.ARTIST -> Res.string.feature_quiz_q_top_artist
            else -> Res.string.feature_quiz_q_top_label
        },
    )
    QuizType.ArtistCount -> stringResource(Res.string.feature_quiz_q_artist_count, prompt.firstOrNull()?.text.orEmpty())
    QuizType.Longest ->
        if (variant == QuizVariant.TRACKS) stringResource(Res.string.feature_quiz_q_most_tracks) else stringResource(Res.string.feature_quiz_q_longest)
    QuizType.Pressing ->
        if (variant == QuizVariant.COUNTRY) stringResource(Res.string.feature_quiz_q_pressing_country) else stringResource(Res.string.feature_quiz_q_pressing_label)
    QuizType.ArtistOrigin -> stringResource(Res.string.feature_quiz_q_artist_origin, prompt.firstOrNull()?.text.orEmpty())
    QuizType.ArtistBorn -> {
        val earlier = variant == QuizVariant.EARLIER
        stringResource(
            when {
                options.size == 2 && earlier -> Res.string.feature_quiz_q_born_two_earlier
                options.size == 2 -> Res.string.feature_quiz_q_born_two_later
                earlier -> Res.string.feature_quiz_q_born_many_earlier
                else -> Res.string.feature_quiz_q_born_many_later
            },
        )
    }
    QuizType.MostWanted -> stringResource(
        when (variant) {
            QuizVariant.WANT -> Res.string.feature_quiz_q_most_wanted
            QuizVariant.HAVE -> Res.string.feature_quiz_q_most_owned
            else -> Res.string.feature_quiz_q_best_rated
        },
    )
    QuizType.NotMember -> stringResource(Res.string.feature_quiz_q_not_member, prompt.firstOrNull()?.text.orEmpty())
    QuizType.Ordering ->
        stringResource(if (variant == QuizVariant.LATER) Res.string.feature_quiz_q_ordering_later else Res.string.feature_quiz_q_ordering_earlier)
    QuizType.AgeAtRelease -> stringResource(Res.string.feature_quiz_q_age, prompt.getOrNull(0)?.text.orEmpty(), prompt.getOrNull(1)?.text.orEmpty())
    QuizType.BornYear -> stringResource(Res.string.feature_quiz_q_born_year, prompt.firstOrNull()?.text.orEmpty())
    QuizType.Arrival -> stringResource(
        when (variant) {
            QuizVariant.LAST_ADDED -> Res.string.feature_quiz_q_last_added
            QuizVariant.FIRST_ADDED -> Res.string.feature_quiz_q_first_added
            QuizVariant.LAST_BOUGHT -> Res.string.feature_quiz_q_last_bought
            else -> Res.string.feature_quiz_q_first_bought
        },
    )
    QuizType.WhoProduced -> stringResource(Res.string.feature_quiz_q_who_produced)
    QuizType.LinkPerson -> stringResource(Res.string.feature_quiz_q_link, prompt.getOrNull(0)?.text.orEmpty(), prompt.getOrNull(1)?.text.orEmpty())
    QuizType.TopMusician -> stringResource(Res.string.feature_quiz_q_top_musician)
    QuizType.CoverTitle -> stringResource(Res.string.feature_quiz_q_cover_title)
    QuizType.LyricVerse -> stringResource(if (variant == QuizVariant.DISC) Res.string.feature_quiz_q_verse_disc else Res.string.feature_quiz_q_verse_song)
    QuizType.NationalityGenre ->
        stringResource(if (variant == QuizVariant.FOREIGN) Res.string.feature_quiz_q_nationality_genre_foreign else Res.string.feature_quiz_q_nationality_genre_italian)
    QuizType.NationalityShare ->
        stringResource(if (variant == QuizVariant.FOREIGN) Res.string.feature_quiz_q_nationality_share_foreign else Res.string.feature_quiz_q_nationality_share_italian)
    QuizType.Separation -> stringResource(Res.string.feature_quiz_q_separation, prompt.getOrNull(0)?.text.orEmpty(), prompt.getOrNull(1)?.text.orEmpty())
    QuizType.ListenStats -> stringResource(
        when (variant) {
            QuizVariant.MOST -> Res.string.feature_quiz_q_listen_most
            QuizVariant.NEVER -> Res.string.feature_quiz_q_listen_never
            QuizVariant.DECADE -> Res.string.feature_quiz_q_listen_decade
            QuizVariant.RECENT -> Res.string.feature_quiz_q_listen_recent
            QuizVariant.OLDEST -> Res.string.feature_quiz_q_listen_oldest
            else -> Res.string.feature_quiz_q_listen_weekday
        },
    )
    QuizType.Money -> stringResource(
        when (variant) {
            QuizVariant.PAID -> Res.string.feature_quiz_q_paid
            QuizVariant.WORTH -> Res.string.feature_quiz_q_worth
            QuizVariant.SHOP -> Res.string.feature_quiz_q_bought_shop
            else -> Res.string.feature_quiz_q_bought_year
        },
    )
}

/** The answer [index] in words: the option, or for an ordering the titles in the order given. */
@Composable
internal fun QuizQuestion.answerText(index: Int): String =
    if (type == QuizType.Ordering) QuizOrder.unrank(index, options.size).joinToString(" → ") { options[it].text } else display(options[index])

/** An option as the screen shows it: decades are the ones the data keeps as years ("1970" → "Anni ’70"), the rest is the text. */
@Composable
internal fun QuizQuestion.display(item: QuizItem): String {
    // An ISO code (MusicBrainz) as the country's name in Italian.
    if (type == QuizType.ArtistOrigin) return countryName(item.text)
    if (type == QuizType.ListenStats && variant == QuizVariant.WEEKDAY) {
        return runCatching { DayOfWeek.valueOf(item.text).getDisplayName(TextStyle.FULL, Locale.ITALIAN).replaceFirstChar { it.uppercase() } }.getOrDefault(item.text)
    }
    val decade = (type == QuizType.WhichYear || type == QuizType.CollectionTop || type == QuizType.ListenStats) && variant == QuizVariant.DECADE
    val year = item.text.toIntOrNull()
    if (!decade || year == null) return item.text
    return if (year < 2000) stringResource(Res.string.feature_quiz_decade_old, (year % 100).toString().padStart(2, '0')) else stringResource(Res.string.feature_quiz_decade_new, year)
}

@Composable
internal fun QuizType.label(): String = stringResource(
    when (this) {
        QuizType.WhichFirst -> Res.string.feature_quiz_type_which_first
        QuizType.CommonMusician -> Res.string.feature_quiz_type_common_musician
        QuizType.WhatPlays -> Res.string.feature_quiz_type_what_plays
        QuizType.CoverArtist -> Res.string.feature_quiz_type_cover_artist
        QuizType.TracklistRecord -> Res.string.feature_quiz_type_tracklist
        QuizType.YearCount -> Res.string.feature_quiz_type_year_count
        QuizType.Ordering -> Res.string.feature_quiz_type_ordering
        QuizType.AgeAtRelease -> Res.string.feature_quiz_type_age
        QuizType.BornYear -> Res.string.feature_quiz_type_born_year
        QuizType.Arrival -> Res.string.feature_quiz_type_arrival
        QuizType.WhoProduced -> Res.string.feature_quiz_type_who_produced
        QuizType.LinkPerson -> Res.string.feature_quiz_type_link
        QuizType.TopMusician -> Res.string.feature_quiz_type_top_musician
        QuizType.CoverTitle -> Res.string.feature_quiz_type_cover_title
        QuizType.Separation -> Res.string.feature_quiz_type_separation
        QuizType.ListenStats -> Res.string.feature_quiz_type_listen_stats
        QuizType.Money -> Res.string.feature_quiz_type_money
        QuizType.Longest -> Res.string.feature_quiz_type_longest
        QuizType.Pressing -> Res.string.feature_quiz_type_pressing
        QuizType.ArtistOrigin -> Res.string.feature_quiz_type_artist_origin
        QuizType.ArtistBorn -> Res.string.feature_quiz_type_artist_born
        QuizType.MostWanted -> Res.string.feature_quiz_type_most_wanted
        QuizType.NotMember -> Res.string.feature_quiz_type_not_member
        QuizType.WhichYear -> Res.string.feature_quiz_type_which_year
        QuizType.WhoPlays -> Res.string.feature_quiz_type_who_plays
        QuizType.NotInRecord -> Res.string.feature_quiz_type_not_in_record
        QuizType.CollectionTop -> Res.string.feature_quiz_type_collection_top
        QuizType.ArtistCount -> Res.string.feature_quiz_type_artist_count
        QuizType.NationalityGenre -> Res.string.feature_quiz_type_nationality_genre
        QuizType.NationalityShare -> Res.string.feature_quiz_type_nationality_share
        QuizType.LyricVerse -> Res.string.feature_quiz_type_lyric_verse
    },
)

@Composable
internal fun QuizCategory.label(): String = stringResource(
    when (this) {
        QuizCategory.Chronology -> Res.string.feature_quiz_category_chronology
        QuizCategory.Musicians -> Res.string.feature_quiz_category_musicians
        QuizCategory.Records -> Res.string.feature_quiz_category_records
        QuizCategory.You -> Res.string.feature_quiz_category_you
        QuizCategory.Lyrics -> Res.string.feature_quiz_category_lyrics
    },
)

@Composable
internal fun difficultyLabel(level: Int): String = stringResource(
    when (level) {
        0 -> Res.string.feature_quiz_difficulty_easy
        1 -> Res.string.feature_quiz_difficulty_medium
        else -> Res.string.feature_quiz_difficulty_hard
    },
)

private fun countryName(code: String): String =
    Locale.Builder().setRegion(code).build().getDisplayCountry(Locale.ITALIAN).ifBlank { code }

private val numbers: NumberFormat = NumberFormat.getIntegerInstance(Locale.ITALIAN)

/** Listens as words: "Mai ascoltato", "3 ascolti", "3,5 ascolti". */
@Composable
internal fun listensText(weight: Float): String = when {
    weight == 0f -> stringResource(Res.string.feature_quiz_reveal_never)
    weight % 1f == 0f -> pluralStringResource(Res.plurals.feature_quiz_reveal_listens, weight.toInt(), weight.toInt())
    else -> stringResource(Res.string.feature_quiz_reveal_listens_half, "%.1f".format(Locale.ITALIAN, weight))
}

/** What an item says once the question is answered (its [QuizItem.reveal] is raw data): a date, a count, what a person plays. Null = nothing. */
@Composable
internal fun QuizQuestion.revealOf(item: QuizItem, inPrompt: Boolean): String? {
    if (item.reveal.isBlank()) return null
    return when (type) {
        QuizType.WhichFirst, QuizType.WhichYear, QuizType.Ordering, QuizType.BornYear, QuizType.Arrival -> PartialDate.parse(item.reveal)?.format() ?: item.reveal
        QuizType.AgeAtRelease ->
            if (item.ref is QuizRef.Artist) stringResource(Res.string.feature_quiz_reveal_born, item.reveal) else PartialDate.parse(item.reveal)?.format() ?: item.reveal
        QuizType.WhoProduced -> if (item.reveal == QuizReveal.MAIN) stringResource(Res.string.feature_quiz_reveal_main) else item.reveal
        QuizType.LinkPerson -> stringResource(Res.string.feature_quiz_reveal_link, item.reveal)
        QuizType.TopMusician ->
            item.reveal.toIntOrNull()?.let { pluralStringResource(Res.plurals.feature_quiz_reveal_records, it, it) } ?: item.reveal
        QuizType.YearCount, QuizType.CollectionTop, QuizType.NationalityGenre ->
            item.reveal.toIntOrNull()?.let { pluralStringResource(Res.plurals.feature_quiz_reveal_records, it, it) } ?: item.reveal
        QuizType.NationalityShare -> item.reveal.toIntOrNull()?.let { stringResource(Res.string.feature_quiz_reveal_share, it) } ?: item.reveal
        QuizType.LyricVerse -> item.reveal
        QuizType.NotInRecord -> if (item.reveal == QuizReveal.MAIN) stringResource(Res.string.feature_quiz_reveal_main) else item.reveal
        QuizType.Longest ->
            if (variant == QuizVariant.TRACKS) item.reveal.toIntOrNull()?.let { pluralStringResource(Res.plurals.feature_quiz_reveal_tracks, it, it) } ?: item.reveal
            else item.reveal.toLongOrNull()?.let { stringResource(Res.string.feature_quiz_reveal_minutes, (it / 60_000).toInt()) } ?: item.reveal
        QuizType.ListenStats ->
            if (variant == QuizVariant.RECENT || variant == QuizVariant.OLDEST) {
                PartialDate.parse(item.reveal)?.format()?.let { stringResource(Res.string.feature_quiz_reveal_last_listen, it) } ?: item.reveal
            } else {
                item.reveal.toFloatOrNull()?.let { listensText(it) } ?: item.reveal
            }
        QuizType.Money -> when (variant) {
            QuizVariant.PAID, QuizVariant.WORTH -> item.reveal.toIntOrNull()?.let(::formatEuro) ?: item.reveal
            else -> PartialDate.parse(item.reveal)?.format() ?: item.reveal
        }
        QuizType.MostWanted -> when (variant) {
            QuizVariant.RATING -> stringResource(Res.string.feature_quiz_reveal_rating, item.reveal.replace('.', ','))
            else -> item.reveal.toIntOrNull()?.let {
                pluralStringResource(if (variant == QuizVariant.WANT) Res.plurals.feature_quiz_reveal_want else Res.plurals.feature_quiz_reveal_have, it, numbers.format(it))
            } ?: item.reveal
        }
        QuizType.CommonMusician, QuizType.WhatPlays -> if (inPrompt) stringResource(Res.string.feature_quiz_reveal_plays, item.reveal) else item.reveal
        else -> item.reveal
    }
}
