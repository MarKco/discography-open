package com.ilsecondodasinistra.discography.feature.quiz

import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_order_yours
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_order_hint_later
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_order_hint_earlier
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.feature_quiz_order_drag
import com.ilsecondodasinistra.discography.feature.quiz.generated.resources.Res
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.ilsecondodasinistra.discography.core.model.QuizItem
import com.ilsecondodasinistra.discography.core.model.QuizOrder
import com.ilsecondodasinistra.discography.core.model.QuizQuestion
import com.ilsecondodasinistra.discography.core.model.QuizRef
import com.ilsecondodasinistra.discography.core.model.QuizVariant
import com.ilsecondodasinistra.discography.core.ui.MutedText
import com.ilsecondodasinistra.discography.core.ui.RecordCover

private val RowHeight = 80.dp
private val RowGap = 8.dp

/**
 * The records of an [QuizType.Ordering] question. Before the answer ([chosen] null) the rows are dragged by their handle into the order the user
 * believes ([order] holds the option indexes top to bottom; the first row is the oldest, or the newest, as the question says). After it the
 * rows are in the right order with their dates, green where the user had the right record in that place, red where not (and where they put it).
 */
@Composable
internal fun OrderingBody(question: QuizQuestion, chosen: Int?, order: SnapshotStateList<Int>, onOpen: (QuizRef) -> Unit) {
    if (chosen == null) {
        MutedText(stringResource(if (question.variant == QuizVariant.LATER) Res.string.feature_quiz_order_hint_later else Res.string.feature_quiz_order_hint_earlier))
        DragList(question, order)
    } else {
        Answered(question, chosen, onOpen)
    }
}

@Composable
private fun DragList(question: QuizQuestion, order: SnapshotStateList<Int>) {
    var dragging by remember { mutableStateOf<Int?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    // The rows and the gap between them: one step of the drag.
    val stepPx = with(LocalDensity.current) { (RowHeight + RowGap).toPx() }
    Column(verticalArrangement = Arrangement.spacedBy(RowGap)) {
        // Never trust the indexes blindly: while a question fades out the list may still be the one of the next question.
        order.toList().filter { it in question.options.indices }.forEachIndexed { position, optionIndex ->
            key(optionIndex) {
                val item = question.options[optionIndex]
                val isDragging = dragging == optionIndex
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(RowHeight)
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer { translationY = if (isDragging) offset else 0f }
                        .then(if (isDragging) Modifier.shadow(8.dp, RoundedCornerShape(16.dp)) else Modifier),
                ) {
                    Row(Modifier.padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        PositionBadge(position + 1)
                        Spacer(Modifier.width(10.dp))
                        RecordLine(item, Modifier.weight(1f))
                        Icon(
                            Icons.Rounded.DragHandle,
                            contentDescription = stringResource(Res.string.feature_quiz_order_drag, item.text),
                            modifier = Modifier
                                .size(48.dp)
                                .padding(10.dp)
                                .pointerInput(optionIndex) {
                                    detectDragGestures(
                                        onDragStart = { dragging = optionIndex; offset = 0f },
                                        onDragEnd = { dragging = null; offset = 0f },
                                        onDragCancel = { dragging = null; offset = 0f },
                                    ) { change, amount ->
                                        change.consume()
                                        offset += amount.y
                                        val index = order.indexOf(optionIndex)
                                        val to = when {
                                            offset > stepPx / 2 && index < order.lastIndex -> index + 1
                                            offset < -stepPx / 2 && index > 0 -> index - 1
                                            else -> index
                                        }
                                        if (to != index) {
                                            order.add(to, order.removeAt(index))
                                            offset -= (to - index) * stepPx
                                        }
                                    }
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Answered(question: QuizQuestion, chosen: Int, onOpen: (QuizRef) -> Unit) {
    val n = question.options.size
    val right = QuizOrder.unrank(question.correctIndex, n)
    val given = QuizOrder.unrank(chosen, n)
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(RowGap)) {
        right.forEachIndexed { position, optionIndex ->
            val item = question.options[optionIndex]
            val placed = given.indexOf(optionIndex)
            val inPlace = placed == position
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (inPlace) QuizColors.rightContainer else colors.errorContainer,
                contentColor = if (inPlace) QuizColors.rightContent else colors.onErrorContainer,
                modifier = Modifier.fillMaxWidth().then(item.ref?.let { ref -> Modifier.clickable { onOpen(ref) } } ?: Modifier),
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PositionBadge(position + 1)
                    Spacer(Modifier.width(10.dp))
                    RecordLine(
                        item,
                        Modifier.weight(1f),
                        reveal = question.revealOf(item, inPrompt = false),
                        note = if (inPlace) null else stringResource(Res.string.feature_quiz_order_yours, placed + 1),
                    )
                }
            }
        }
    }
}

@Composable
private fun PositionBadge(number: Int) {
    Box(Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        Text(number.toString(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}

/** Cover, title and artist, and under them what the answer says about the record. */
@Composable
private fun RecordLine(item: QuizItem, modifier: Modifier = Modifier, reveal: String? = null, note: String? = null) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        RecordCover(item.cover, null, Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)), thumbnail = true)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.text, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (item.secondary.isNotBlank()) Text(item.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (reveal != null) Text(reveal, style = MaterialTheme.typography.bodyMedium)
            if (note != null) Text(note, style = MaterialTheme.typography.bodySmall)
        }
    }
}
