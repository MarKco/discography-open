package com.ilsecondodasinistra.discography.feature.quiz

import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_lyric_verse
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_settings_title
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_settings_reset
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_settings_never
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_settings_more
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_settings_less
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_settings_intro
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_year_count
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_who_produced
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_who_plays
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_which_year
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_which_first
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_what_plays
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_tracklist
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_top_musician
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_separation
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_pressing
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_ordering
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_not_member
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_not_in_record
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_nationality_share
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_nationality_genre
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_most_wanted
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_money
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_longest
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_listen_stats
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_link
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_cover_title
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_cover_artist
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_common_musician
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_collection_top
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_born_year
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_artist_origin
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_artist_count
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_artist_born
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_arrival
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_example_age
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_back
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.model.QUIZ_FREQUENCY_MAX
import com.ilsecondodasinistra.discography.core.model.QUIZ_NEVER
import com.ilsecondodasinistra.discography.core.model.QuizCategory
import com.ilsecondodasinistra.discography.core.model.QuizType
import com.ilsecondodasinistra.discography.core.ui.MutedText
import com.ilsecondodasinistra.discography.core.ui.SectionTitle
import com.ilsecondodasinistra.discography.core.ui.StatusBarScrim

/** Settings → Curiosità → "Impostazioni quiz": how often each type of question comes up. */
@Composable
internal fun QuizSettingsScreen(onBack: () -> Unit, viewModel: QuizSettingsViewModel = koinViewModel()) {
    val frequency by viewModel.frequency.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp,
            ),
        ) {
            item {
                Text(stringResource(Res.string.feature_quiz_settings_title), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                MutedText(stringResource(Res.string.feature_quiz_settings_intro), Modifier.padding(horizontal = 20.dp))
                if (frequency.isNotEmpty()) TextButton(onClick = viewModel::reset, modifier = Modifier.padding(horizontal = 12.dp)) { Text(stringResource(Res.string.feature_quiz_settings_reset)) }
            }
            QuizCategory.entries.forEach { category ->
                item(key = category.name) { SectionTitle(category.label()) }
                items(QuizType.entries.filter { it.category == category }, key = { it.name }) { type ->
                    FrequencyRow(type, frequency[type] ?: 0, onStep = { viewModel.step(type, it) })
                }
            }
        }
        StatusBarScrim()
        FilledTonalIconButton(onClick = onBack, modifier = Modifier.statusBarsPadding().padding(12.dp).size(44.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.feature_quiz_back))
        }
    }
}

/** A type with what it asks, and the buttons that make it come up less or more often; set away from 0 = highlighted. */
@Composable
private fun FrequencyRow(type: QuizType, level: Int, onStep: (Int) -> Unit) {
    val changed = level != 0
    val never = level == QUIZ_NEVER
    val container = when {
        never -> MaterialTheme.colorScheme.errorContainer
        changed -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
    }
    Surface(shape = RoundedCornerShape(16.dp), color = container, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(type.label(), style = MaterialTheme.typography.titleMedium)
                MutedText(type.example())
            }
            FilledTonalIconButton(onClick = { onStep(-1) }, enabled = !never, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.Remove, stringResource(Res.string.feature_quiz_settings_less))
            }
            Text(
                frequencyText(level),
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(48.dp),
            )
            FilledTonalIconButton(onClick = { onStep(1) }, enabled = level < QUIZ_FREQUENCY_MAX, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.Add, stringResource(Res.string.feature_quiz_settings_more))
            }
        }
    }
}

@Composable
private fun frequencyText(level: Int): String = when {
    level == QUIZ_NEVER -> stringResource(Res.string.feature_quiz_settings_never)
    level > 0 -> "+$level"
    level < 0 -> "−${-level}"
    else -> "0"
}

/** What a question of the type looks like. */
@Composable
private fun QuizType.example(): String = stringResource(
    when (this) {
        QuizType.WhichFirst -> Res.string.feature_quiz_example_which_first
        QuizType.CommonMusician -> Res.string.feature_quiz_example_common_musician
        QuizType.WhatPlays -> Res.string.feature_quiz_example_what_plays
        QuizType.CoverArtist -> Res.string.feature_quiz_example_cover_artist
        QuizType.TracklistRecord -> Res.string.feature_quiz_example_tracklist
        QuizType.YearCount -> Res.string.feature_quiz_example_year_count
        QuizType.Ordering -> Res.string.feature_quiz_example_ordering
        QuizType.AgeAtRelease -> Res.string.feature_quiz_example_age
        QuizType.BornYear -> Res.string.feature_quiz_example_born_year
        QuizType.Arrival -> Res.string.feature_quiz_example_arrival
        QuizType.WhoProduced -> Res.string.feature_quiz_example_who_produced
        QuizType.LinkPerson -> Res.string.feature_quiz_example_link
        QuizType.TopMusician -> Res.string.feature_quiz_example_top_musician
        QuizType.CoverTitle -> Res.string.feature_quiz_example_cover_title
        QuizType.Separation -> Res.string.feature_quiz_example_separation
        QuizType.ListenStats -> Res.string.feature_quiz_example_listen_stats
        QuizType.Money -> Res.string.feature_quiz_example_money
        QuizType.Longest -> Res.string.feature_quiz_example_longest
        QuizType.Pressing -> Res.string.feature_quiz_example_pressing
        QuizType.ArtistOrigin -> Res.string.feature_quiz_example_artist_origin
        QuizType.ArtistBorn -> Res.string.feature_quiz_example_artist_born
        QuizType.MostWanted -> Res.string.feature_quiz_example_most_wanted
        QuizType.NotMember -> Res.string.feature_quiz_example_not_member
        QuizType.WhichYear -> Res.string.feature_quiz_example_which_year
        QuizType.WhoPlays -> Res.string.feature_quiz_example_who_plays
        QuizType.NotInRecord -> Res.string.feature_quiz_example_not_in_record
        QuizType.CollectionTop -> Res.string.feature_quiz_example_collection_top
        QuizType.ArtistCount -> Res.string.feature_quiz_example_artist_count
        QuizType.NationalityGenre -> Res.string.feature_quiz_example_nationality_genre
        QuizType.NationalityShare -> Res.string.feature_quiz_example_nationality_share
        QuizType.LyricVerse -> Res.string.feature_quiz_example_lyric_verse
    },
)
