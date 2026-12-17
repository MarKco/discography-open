package com.ilsecondodasinistra.discography.feature.quiz

import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_results_empty
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_percent
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_your_answer
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_title
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_rounds
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_list
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_limit
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_filter_wrong
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_filter_right
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_filter_all
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_empty
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_correct
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_by_type
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_by_difficulty
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_best_streak_note
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_best_streak
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_bar_value
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_history_answers
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_back
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.data.QuizRepository
import com.ilsecondodasinistra.discography.core.model.QuizAnswer
import com.ilsecondodasinistra.discography.core.model.QuizDetail
import com.ilsecondodasinistra.discography.core.model.QuizRef
import com.ilsecondodasinistra.discography.core.model.QuizScore
import com.ilsecondodasinistra.discography.core.ui.MutedText
import com.ilsecondodasinistra.discography.core.ui.SectionTitle
import com.ilsecondodasinistra.discography.core.ui.StatTileGrid
import com.ilsecondodasinistra.discography.core.ui.StatusBarScrim
import com.ilsecondodasinistra.discography.core.ui.TileData
import com.ilsecondodasinistra.discography.core.ui.charts.ChartBar
import com.ilsecondodasinistra.discography.core.ui.charts.HorizontalBars
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private enum class HistoryFilter { All, Right, Wrong }

private val dateFormat: DateTimeFormatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(Locale.ITALIAN)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuizHistoryScreen(
    onBack: () -> Unit,
    onRecordClick: (String) -> Unit,
    onArtistClick: (Long) -> Unit,
    onSeparationClick: (Long) -> Unit,
    viewModel: QuizHistoryViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val reportedKeys by viewModel.reported.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf(HistoryFilter.All) }
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    // The answer whose sheet is open, over the review of the question.
    var detail by remember { mutableStateOf<QuizDetail?>(null) }
    val shown = remember(state.answers, filter) {
        when (filter) {
            HistoryFilter.All -> state.answers
            HistoryFilter.Right -> state.answers.filter { it.isCorrect }
            HistoryFilter.Wrong -> state.answers.filterNot { it.isCorrect }
        }
    }
    val stats = state.stats
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp,
            ),
        ) {
            item {
                Text(stringResource(Res.string.feature_quiz_history_title), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }
            if (!state.loading && state.answers.isEmpty()) {
                item { MutedText(stringResource(Res.string.feature_quiz_results_empty), Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) }
            }
            if (state.answers.isNotEmpty()) {
                item {
                    MutedText(stringResource(Res.string.feature_quiz_history_limit, QuizRepository.HISTORY_LIMIT), Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
                    Spacer(Modifier.height(8.dp))
                    StatTileGrid(
                        listOf(
                            TileData(stringResource(Res.string.feature_quiz_history_answers), stats.total.answered.toString()),
                            TileData(stringResource(Res.string.feature_quiz_history_correct), stringResource(Res.string.feature_quiz_percent, stats.total.percent ?: 0)),
                            TileData(stringResource(Res.string.feature_quiz_history_best_streak), stats.bestStreak.toString(), stringResource(Res.string.feature_quiz_history_best_streak_note)),
                            TileData(stringResource(Res.string.feature_quiz_history_rounds), stats.sessions.size.toString()),
                        ),
                    )
                }
                item {
                    SectionTitle(stringResource(Res.string.feature_quiz_history_by_type))
                    Box(Modifier.padding(horizontal = 20.dp)) {
                        HorizontalBars(
                            bars = stats.byType.map { (type, score) -> bar(type.label(), score) },
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                item {
                    SectionTitle(stringResource(Res.string.feature_quiz_history_by_difficulty))
                    Box(Modifier.padding(horizontal = 20.dp)) {
                        HorizontalBars(
                            bars = stats.byDifficulty.map { (level, score) -> bar(difficultyLabel(level), score) },
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
                item {
                    SectionTitle(stringResource(Res.string.feature_quiz_history_list))
                    Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HistoryFilter.entries.forEach { option ->
                            FilterChip(
                                selected = filter == option,
                                onClick = { filter = option },
                                leadingIcon = if (filter == option) ({ Icon(Icons.Rounded.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }) else null,
                                label = {
                                    Text(
                                        stringResource(
                                            when (option) {
                                                HistoryFilter.All -> Res.string.feature_quiz_history_filter_all
                                                HistoryFilter.Right -> Res.string.feature_quiz_history_filter_right
                                                HistoryFilter.Wrong -> Res.string.feature_quiz_history_filter_wrong
                                            },
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
                if (shown.isEmpty()) item { MutedText(stringResource(Res.string.feature_quiz_history_empty), Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) }
                items(shown, key = { it.id }) { answer ->
                    AnswerRow(
                        answer,
                        Modifier.fillMaxWidth().clickable { openId = answer.id }.padding(horizontal = 20.dp, vertical = 8.dp),
                        trailing = Instant.ofEpochMilli(answer.askedAt).atZone(ZoneId.systemDefault()).format(dateFormat),
                    )
                }
            }
        }
        StatusBarScrim()
        FilledTonalIconButton(onClick = onBack, modifier = Modifier.statusBarsPadding().padding(12.dp).size(44.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.feature_quiz_back))
        }
    }
    val opened = state.answers.firstOrNull { it.id == openId }
    if (opened != null) {
        ModalBottomSheet(onDismissRequest = { openId = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            AnswerReview(opened, onDetail = { detail = it }, reported = opened.question.reportKey in reportedKeys, onReport = { viewModel.report(opened.question.reportKey) }) { ref ->
                openId = null
                when (ref) {
                    is QuizRef.Record -> onRecordClick(ref.key)
                    is QuizRef.Artist -> onArtistClick(ref.id)
                }
            }
        }
    }
    detail?.let {
        QuizInfoSheet(
            it, viewModel::data, { detail = null },
            onRecordClick = { key -> openId = null; onRecordClick(key) },
            onArtistClick = { id -> openId = null; onArtistClick(id) },
            onSeparationClick = { id -> openId = null; onSeparationClick(id) },
        )
    }
}

/** An answered question as it was: what was picked and what was right. */
@Composable
private fun AnswerReview(answer: QuizAnswer, onDetail: (QuizDetail) -> Unit, reported: Boolean, onReport: () -> Unit, onOpen: (QuizRef) -> Unit) {
    Column(
        Modifier.padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        QuestionBody(answer.question, answer.chosen, onChoose = {}, onOpen = onOpen, onDetail = onDetail, onReport = onReport, reported = reported)
        MutedText(
            stringResource(Res.string.feature_quiz_history_your_answer, answer.question.answerText(answer.chosen)),
            Modifier.padding(horizontal = 20.dp),
        )
    }
}

@Composable
private fun bar(label: String, score: QuizScore) = ChartBar(
    label = label,
    value = (score.percent ?: 0).toFloat(),
    valueText = stringResource(Res.string.feature_quiz_history_bar_value, score.percent ?: 0, score.correct, score.answered),
)
