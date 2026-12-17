package com.ilsecondodasinistra.discography.feature.quiz

import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_wrong
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_unavailable
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_title
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_summary_title
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_summary_score
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_summary_review_title
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_summary_perfect
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_summary_history
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_summary_exit
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_summary_again
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_start
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_right_count
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_right_answer
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_right
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_review
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_results_title
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_results_empty
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_restore_reported
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_progress
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_percent
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_order_confirm
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_next
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_loading
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_level_mixed
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_level_medium
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_level_hard
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_level_easy
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_length
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_correct
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_button
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_answers
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_hint
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_hidden
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_finish
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_difficulty
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_categories
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_lyrics_foreign
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_lyrics_italian
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_back
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.Res
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.saveable.rememberSaveable
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.model.QuizAnswer
import com.ilsecondodasinistra.discography.core.model.LyricsOrigin
import com.ilsecondodasinistra.discography.core.model.QuizCategory
import com.ilsecondodasinistra.discography.core.model.QUIZ_ROUND_SIZES
import com.ilsecondodasinistra.discography.core.model.QuizDetail
import com.ilsecondodasinistra.discography.core.model.QuizLevel
import com.ilsecondodasinistra.discography.core.model.QuizQuestion
import com.ilsecondodasinistra.discography.core.model.QuizOrder
import com.ilsecondodasinistra.discography.core.model.QuizRef
import com.ilsecondodasinistra.discography.core.model.QuizType
import com.ilsecondodasinistra.discography.core.ui.MutedText
import com.ilsecondodasinistra.discography.core.ui.RecordCover
import com.ilsecondodasinistra.discography.core.ui.SectionTitle
import com.ilsecondodasinistra.discography.core.ui.StatTileGrid
import com.ilsecondodasinistra.discography.core.ui.StatusBarScrim
import com.ilsecondodasinistra.discography.core.ui.TileData

@Composable
internal fun QuizScreen(
    onBack: () -> Unit,
    onHistoryClick: () -> Unit,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
    onSeparationClick: (Long) -> Unit,
    autoStart: Boolean = false,
    viewModel: QuizViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // From the launcher shortcut: a round starts at once, with the settings of the last time (read when it starts, not from this screen's state).
    var pendingStart by rememberSaveable { mutableStateOf(autoStart) }
    LaunchedEffect(pendingStart) {
        if (pendingStart) {
            pendingStart = false
            viewModel.start()
        }
    }
    // The answer whose sheet is open (after the question is answered).
    var detail by remember { mutableStateOf<QuizDetail?>(null) }
    val open: (QuizRef) -> Unit = { ref ->
        when (ref) {
            is QuizRef.Record -> onRecordClick(ref.key)
            is QuizRef.Artist -> onArtistClick(ref.id)
        }
    }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AnimatedContent(
            targetState = state.phase,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "quizPhase",
        ) { phase ->
            when (phase) {
                QuizPhase.Start -> StartPage(
                    state, viewModel::toggleCategory, viewModel::toggleLyricsOrigin, viewModel::setLevel, viewModel::setRoundLength, viewModel::start, viewModel::startReview,
                    viewModel::restoreReported, onHistoryClick,
                )
                QuizPhase.Question -> QuestionPage(state, viewModel::answer, viewModel::next, open, { detail = it }, viewModel::report)
                QuizPhase.Summary -> SummaryPage(
                    state, if (state.reviewing && state.wrongCount > 0) viewModel::startReview else viewModel::start,
                    viewModel::leaveRound, onHistoryClick, onBack,
                )
            }
        }
        StatusBarScrim()
        FilledTonalIconButton(onClick = onBack, modifier = Modifier.statusBarsPadding().padding(12.dp).size(44.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.feature_quiz_back))
        }
    }
    detail?.let {
        QuizInfoSheet(it, viewModel::data, { detail = null }, onRecordClick, onArtistClick, onSeparationClick)
    }
}

@Composable
private fun pagePadding() = Modifier
    .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp)
    .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StartPage(
    state: QuizUiState,
    onToggle: (QuizCategory) -> Unit,
    onToggleLyrics: (LyricsOrigin) -> Unit,
    onLevel: (QuizLevel) -> Unit,
    onLength: (Int) -> Unit,
    onStart: () -> Unit,
    onReview: () -> Unit,
    onRestoreReported: () -> Unit,
    onHistory: () -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).then(pagePadding())) {
        Text(stringResource(Res.string.feature_quiz_title), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(horizontal = 20.dp))
        Text(
            stringResource(Res.string.feature_quiz_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        SectionTitle(stringResource(Res.string.feature_quiz_categories))
        FlowRow(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // The lyrics have two chips, one per origin of the artist (both off = no lyric questions).
            QuizCategory.entries.filter { it != QuizCategory.Lyrics }.forEach { category ->
                val on = category in state.categories
                FilterChip(
                    selected = on,
                    onClick = { onToggle(category) },
                    label = { Text(category.label()) },
                    leadingIcon = if (on) ({ Icon(Icons.Rounded.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }) else null,
                )
            }
            LyricsOrigin.entries.forEach { origin ->
                val on = origin in state.lyricsOrigins
                FilterChip(
                    selected = on,
                    onClick = { onToggleLyrics(origin) },
                    label = { Text(stringResource(if (origin == LyricsOrigin.Italian) Res.string.feature_quiz_lyrics_italian else Res.string.feature_quiz_lyrics_foreign)) },
                    leadingIcon = if (on) ({ Icon(Icons.Rounded.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }) else null,
                )
            }
        }
        SectionTitle(stringResource(Res.string.feature_quiz_difficulty))
        FlowRow(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuizLevel.entries.forEach { level ->
                FilterChip(selected = state.level == level, onClick = { onLevel(level) }, label = { Text(level.label()) })
            }
        }
        SectionTitle(stringResource(Res.string.feature_quiz_length))
        FlowRow(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QUIZ_ROUND_SIZES.forEach { size ->
                FilterChip(selected = state.roundLength == size, onClick = { onLength(size) }, label = { Text(size.toString()) })
            }
        }
        Spacer(Modifier.height(20.dp))
        Button(onClick = onStart, enabled = !state.loading, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            if (state.loading) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(stringResource(Res.string.feature_quiz_loading), Modifier.padding(start = 10.dp))
            } else {
                Text(stringResource(Res.string.feature_quiz_start))
            }
        }
        if (state.wrongCount > 0) {
            OutlinedButton(onClick = onReview, enabled = !state.loading, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text(pluralStringResource(Res.plurals.feature_quiz_review, state.wrongCount, state.wrongCount))
            }
        }
        if (state.unavailable) {
            Text(
                stringResource(Res.string.feature_quiz_unavailable),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
        SectionTitle(stringResource(Res.string.feature_quiz_results_title))
        if (state.overall.answered == 0) {
            MutedText(stringResource(Res.string.feature_quiz_results_empty), Modifier.padding(horizontal = 20.dp))
        } else {
            StatTileGrid(
                listOf(
                    TileData(stringResource(Res.string.feature_quiz_history_answers), state.overall.answered.toString()),
                    TileData(stringResource(Res.string.feature_quiz_history_correct), stringResource(Res.string.feature_quiz_percent, state.overall.percent ?: 0)),
                ),
            )
        }
        TextButton(onClick = onHistory, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
            Text(stringResource(Res.string.feature_quiz_history_button))
        }
        if (state.reported.isNotEmpty()) {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                MutedText(pluralStringResource(Res.plurals.feature_quiz_hidden, state.reported.size, state.reported.size), Modifier.weight(1f))
                TextButton(onClick = onRestoreReported) { Text(stringResource(Res.string.feature_quiz_restore_reported)) }
            }
        }
    }
}

@Composable
private fun QuestionPage(
    state: QuizUiState,
    onAnswer: (Int) -> Unit,
    onNext: () -> Unit,
    onOpen: (QuizRef) -> Unit,
    onDetail: (QuizDetail) -> Unit,
    onReport: (QuizQuestion) -> Unit,
) {
    val question = state.question ?: return
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // The order being built for an ordering question (the options as shown, until the user moves them).
    val order = remember(question.key) { mutableStateListOf<Int>().apply { addAll(question.options.indices) } }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp)) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val right = state.round.count { it.isCorrect }
                Text(
                    stringResource(Res.string.feature_quiz_progress, state.number, state.roundSize, pluralStringResource(Res.plurals.feature_quiz_right_count, right, right)),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LinearProgressIndicator(progress = { state.number / state.roundSize.toFloat() }, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(8.dp))
            // A new question fades in; answering only recolours the options.
            AnimatedContent(targetState = question, contentKey = { it.key }, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "quizQuestion") { shown ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val chosen = state.chosen
                    if (chosen != null) {
                        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                            val right = chosen == shown.correctIndex
                            val tone = if (right) QuizColors.rightContent else MaterialTheme.colorScheme.error
                            Icon(if (right) Icons.Rounded.Check else Icons.Rounded.Close, null, tint = tone)
                            Text(
                                stringResource(if (right) Res.string.feature_quiz_right else Res.string.feature_quiz_wrong),
                                style = MaterialTheme.typography.titleLarge,
                                color = tone,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                    QuestionBody(shown, chosen, onAnswer, onOpen, order = order.takeIf { shown.key == question.key }, onDetail = onDetail, onReport = { onReport(shown) }, reported = shown.reportKey in state.reported)
                }
            }
        }
        // Under the options, not over them: the button appears once the question is answered, the room stays.
        Box(Modifier.fillMaxWidth().height(72.dp + bottom).padding(start = 20.dp, end = 20.dp, bottom = bottom), contentAlignment = Alignment.Center) {
            if (state.chosen != null) {
                Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(if (state.number >= state.roundSize) Res.string.feature_quiz_finish else Res.string.feature_quiz_next))
                }
            } else if (question.type == QuizType.Ordering) {
                Button(onClick = { onAnswer(QuizOrder.rank(order.toList())) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.feature_quiz_order_confirm)) }
            }
        }
    }
}

@Composable
private fun SummaryPage(state: QuizUiState, onAgain: () -> Unit, onLeave: () -> Unit, onHistory: () -> Unit, onExit: () -> Unit) {
    val right = state.round.count { it.isCorrect }
    val perfect = state.round.size >= PERFECT_MIN && right == state.round.size
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp)) {
            Text(
                stringResource(if (perfect) Res.string.feature_quiz_summary_perfect else if (state.reviewing) Res.string.feature_quiz_summary_review_title else Res.string.feature_quiz_summary_title),
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Text(
                stringResource(Res.string.feature_quiz_summary_score, right, state.round.size),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.round.sortedBy { it.askedAt }.forEach { AnswerRow(it, Modifier.fillMaxWidth()) }
            }
        }
        // Always in view, under the list of ten answers: the round ends here.
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottom + 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onAgain, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.feature_quiz_summary_again)) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onHistory, modifier = Modifier.weight(1f)) { Text(stringResource(Res.string.feature_quiz_summary_history)) }
                FilledTonalButton(onClick = { onLeave(); onExit() }, modifier = Modifier.weight(1f)) { Text(stringResource(Res.string.feature_quiz_summary_exit)) }
            }
        }
    }
    if (perfect) Confetti(Modifier.fillMaxSize())
    }
}

/** A round with at least this many questions, all right, is "perfect". */
private const val PERFECT_MIN = 5

@Composable
private fun QuizLevel.label(): String = stringResource(
    when (this) {
        QuizLevel.Mixed -> Res.string.feature_quiz_level_mixed
        QuizLevel.Easy -> Res.string.feature_quiz_level_easy
        QuizLevel.Medium -> Res.string.feature_quiz_level_medium
        QuizLevel.Hard -> Res.string.feature_quiz_level_hard
    },
)

/** One answered question: right or wrong, the question, and the right answer. */
@Composable
internal fun AnswerRow(answer: QuizAnswer, modifier: Modifier = Modifier, trailing: String? = null) {
    val question = answer.question
    val color = if (answer.isCorrect) QuizColors.rightContent else MaterialTheme.colorScheme.error
    // The record the question is about, when it has a cover: the cover question's wording alone says nothing about which one.
    val cover = (question.prompt + if (question.type == QuizType.Ordering) question.options else listOf(question.options[question.correctIndex])).firstNotNullOfOrNull { it.cover }
    Row(modifier, verticalAlignment = Alignment.Top) {
        Icon(if (answer.isCorrect) Icons.Rounded.Check else Icons.Rounded.Close, null, tint = color, modifier = Modifier.padding(top = 2.dp).size(20.dp))
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(question.wording(), style = MaterialTheme.typography.bodyLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
            MutedText(stringResource(Res.string.feature_quiz_right_answer, question.answerText(question.correctIndex)))
            if (trailing != null) MutedText(trailing)
        }
        if (cover != null) RecordCover(cover, null, Modifier.padding(start = 10.dp).size(44.dp).clip(RoundedCornerShape(6.dp)), thumbnail = true)
    }
}
