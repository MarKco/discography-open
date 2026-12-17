package com.ilsecondodasinistra.discography.feature.quiz

import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_reported
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_report
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_open_hint
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.Res
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ilsecondodasinistra.discography.core.model.QuizCrop
import com.ilsecondodasinistra.discography.core.model.QuizDetail
import com.ilsecondodasinistra.discography.core.model.QuizItem
import com.ilsecondodasinistra.discography.core.model.QuizQuestion
import com.ilsecondodasinistra.discography.core.model.QuizRef
import com.ilsecondodasinistra.discography.core.model.QuizType
import com.ilsecondodasinistra.discography.core.model.QuizVariant
import com.ilsecondodasinistra.discography.core.model.detailOf
import com.ilsecondodasinistra.discography.core.ui.MutedText
import com.ilsecondodasinistra.discography.core.ui.RecordCover

private enum class OptionState { Idle, Correct, Wrong, Other }

/** Green for a right answer: the dynamic theme has no green (its tertiary can be purple). */
internal object QuizColors {
    val rightContainer: Color @Composable get() = if (isSystemInDarkTheme()) Color(0xFF1E4A28) else Color(0xFFD3EDD5)
    val rightContent: Color @Composable get() = if (isSystemInDarkTheme()) Color(0xFFC9ECCB) else Color(0xFF0F3D17)
}

/**
 * A question and its options. [chosen] null = still to answer ([onChoose] picks an option); otherwise the answer is shown: the right option
 * green, a wrong pick red, what each item reveals, and records and people open ([onOpen]).
 */
@Composable
internal fun QuestionBody(
    question: QuizQuestion,
    chosen: Int?,
    onChoose: (Int) -> Unit,
    onOpen: (QuizRef) -> Unit,
    modifier: Modifier = Modifier,
    /** The order being built for a [QuizType.Ordering] question (indexes of the options, top to bottom). */
    order: SnapshotStateList<Int>? = null,
    /** An answer tapped after the question is answered: what the collection says about it (a sheet). */
    onDetail: (QuizDetail) -> Unit = {},
    /** Reports the question as wrong (data is incomplete): its subject is never asked again. Null = no button. */
    onReport: (() -> Unit)? = null,
    reported: Boolean = false,
) {
    val answered = chosen != null
    Column(modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(question.wording(), style = MaterialTheme.typography.headlineSmall)
        if (question.type == QuizType.Ordering) {
            OrderingBody(question, chosen, order ?: remember(question.key) { mutableStateListOf<Int>().apply { addAll(question.options.indices) } }, onOpen)
            if (answered) ReportLine(onReport, reported)
            return@Column
        }
        Prompt(question, answered, onOpen)
        question.options.forEachIndexed { index, item ->
            val state = when {
                !answered -> OptionState.Idle
                index == question.correctIndex -> OptionState.Correct
                index == chosen -> OptionState.Wrong
                else -> OptionState.Other
            }
            OptionCard(
                item = item,
                text = question.display(item),
                state = state,
                big = question.type in BIG_OPTIONS,
                reveal = if (answered) question.revealOf(item, inPrompt = false) else null,
                onClick = {
                    if (!answered) onChoose(index)
                    else {
                        // A sheet where there is something to tell; a record opens the record.
                        val detail = question.detailOf(item)
                        if (detail != null) onDetail(detail) else item.ref?.let(onOpen)
                    }
                },
            )
        }
        if (answered && ((question.prompt + question.options).any { it.ref != null } || question.options.any { question.detailOf(it) != null })) MutedText(stringResource(Res.string.feature_quiz_open_hint))
        if (answered) ReportLine(onReport, reported)
    }
}

/** "Segnala domanda sbagliata", or what it did: the data of Discogs and MusicBrainz is not complete, so a question can be wrong. */
@Composable
private fun ReportLine(onReport: (() -> Unit)?, reported: Boolean) {
    if (onReport == null) return
    if (reported) MutedText(stringResource(Res.string.feature_quiz_reported))
    else TextButton(onClick = onReport) { Text(stringResource(Res.string.feature_quiz_report)) }
}

/** What the question talks about, shown above the options. */
@Composable
private fun Prompt(question: QuizQuestion, answered: Boolean, onOpen: (QuizRef) -> Unit) {
    when {
        question.type == QuizType.CoverArtist || question.type == QuizType.CoverTitle -> question.prompt.firstOrNull()?.let { item ->
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val crop = item.crop
                if (!answered && crop != null) {
                    // Only a detail of the cover: the whole one would often carry the artist's name.
                    CoverDetail(item, crop, Modifier.size(COVER_SIZE).clip(RoundedCornerShape(16.dp)))
                } else {
                    RecordCover(
                        item.cover,
                        contentDescription = if (answered) item.text else null,
                        modifier = Modifier.size(COVER_SIZE).clip(RoundedCornerShape(16.dp)).then(item.ref?.takeIf { answered }?.let { ref -> Modifier.clickable { onOpen(ref) } } ?: Modifier),
                    )
                }
                // The cover is the question: title, artist and year only after the answer.
                if (answered) {
                    Text(item.text, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    MutedText(listOf(item.secondary, question.revealOf(item, inPrompt = true).orEmpty()).filter { it.isNotBlank() }.joinToString(" · "))
                }
            }
        }
        question.type == QuizType.LyricVerse -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                Text(
                    "“" + question.prompt.first().text + "”",
                    Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    style = MaterialTheme.typography.titleLarge.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
                )
            }
            // The song and its record, once the question is answered.
            if (answered) MutedText(question.prompt.first().reveal)
        }
        question.type == QuizType.TracklistRecord && question.variant == QuizVariant.WHICH -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            question.prompt.forEach { track ->
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                    Text("♪  ${track.text}", Modifier.padding(horizontal = 16.dp, vertical = 10.dp), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        else -> question.prompt.filter { it.cover != null || it.ref is QuizRef.Record }.forEach { record ->
            RecordRow(
                item = record,
                reveal = if (answered) question.revealOf(record, inPrompt = true) else null,
                onClick = if (answered) record.ref?.let { ref -> { onOpen(ref) } } else null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private val COVER_SIZE = 300.dp

/** Types whose options are short numbers or years: shown bigger. */
private val BIG_OPTIONS = setOf(QuizType.YearCount, QuizType.WhichYear, QuizType.ArtistCount, QuizType.Separation, QuizType.AgeAtRelease)

/** The part of a cover [crop] says, enlarged to fill the box this is placed in (which must be [COVER_SIZE] square). */
@Composable
private fun CoverDetail(item: QuizItem, crop: QuizCrop, modifier: Modifier = Modifier) {
    val whole = COVER_SIZE / crop.size
    Box(modifier, contentAlignment = Alignment.TopStart) {
        // Unbounded + top-start: a plain requiredSize bigger than the box would be centred in it, shifting the window.
        RecordCover(item.cover, null, Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(whole).offset(x = -whole * crop.left, y = -whole * crop.top))
    }
}

/** A record shown as a row: cover, title, artist, and what it reveals. */
@Composable
private fun RecordRow(item: QuizItem, reveal: String?, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            RecordCover(item.cover, null, Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)), thumbnail = true)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.text, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (item.secondary.isNotBlank()) MutedText(item.secondary)
                if (reveal != null) Text(reveal, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun OptionCard(item: QuizItem, text: String, state: OptionState, big: Boolean, reveal: String?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val container = when (state) {
        OptionState.Correct -> QuizColors.rightContainer
        OptionState.Wrong -> colors.errorContainer
        OptionState.Other -> colors.surfaceContainerHigh.copy(alpha = 0.4f)
        OptionState.Idle -> colors.surfaceContainerHigh.copy(alpha = 0.72f)
    }
    val content = when (state) {
        OptionState.Correct -> QuizColors.rightContent
        OptionState.Wrong -> colors.onErrorContainer
        else -> colors.onSurface
    }
    Surface(shape = RoundedCornerShape(16.dp), color = container, contentColor = content, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = if (big) 18.dp else 10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (item.cover != null) {
                RecordCover(item.cover, null, Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)), thumbnail = true)
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text,
                    style = if (big) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.secondary.isNotBlank()) Text(item.secondary, style = MaterialTheme.typography.bodySmall, color = content.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (reveal != null) Text(reveal, style = MaterialTheme.typography.bodyMedium, color = if (state == OptionState.Other) colors.onSurfaceVariant else content)
            }
            when (state) {
                OptionState.Correct -> Icon(Icons.Rounded.Check, null, Modifier.padding(start = 8.dp))
                OptionState.Wrong -> Icon(Icons.Rounded.Close, null, Modifier.padding(start = 8.dp))
                else -> Box(Modifier.size(0.dp))
            }
        }
    }
}
