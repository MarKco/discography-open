package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ilsecondodasinistra.discography.core.designsystem.component.VinylDisc
import com.ilsecondodasinistra.discography.core.model.LiveState
import com.ilsecondodasinistra.discography.core.ui.generated.resources.Res
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_cancel
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_close
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_live
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_play
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_choose_hint
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_confirm_hint
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_confirm_title
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_choose_title
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_from_album
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_heard
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_identifying
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_identifying_hint
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_listening
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_listening_again
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_listening_hint
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_no_microphone
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_no_microphone_text
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_not_in_collection
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_not_in_collection_text
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_not_recognized
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_not_recognized_text
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_rate_limited
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_rate_limited_minutes
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_rate_limited_seconds
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_rate_limited_text
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_retry
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_same_album
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_started
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_unreachable
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_unreachable_text
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_history
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_pick
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_pick_empty
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_pick_hint
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_pick_title
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_settings
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_side_only
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_side_text
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_side_title
import com.ilsecondodasinistra.discography.core.ui.generated.resources.core_ui_recognize_side_whole
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Everything "Riconosci il disco" shows over the app: the listening sheet, the sheets to pick among several records, to say whole record or one side, or to search by hand,
 * the reasons nothing was put on, and the message (with "Annulla") when the record is on. Placed once at the app root; the buttons are [RecognizeFab].
 */
@Composable
fun RecognitionHost(onHistoryClick: () -> Unit = {}) {
    val ui = LocalRecognition.current
    val actions = ui.actions
    val state = ui.state
    val recognize = rememberRecognizeAction()
    // One sheet from listening to identifying to the second try: no flicker between them.
    if (state is RecognitionState.Listening || state is RecognitionState.Identifying) BusySheet(state, onCancel = actions::cancel)
    if (state is RecognitionState.Choose) ChooseSheet(state, onChoose = actions::choose, onPickManually = actions::pickManually, onDismiss = actions::dismiss)
    if (state is RecognitionState.AskSide) AskSideSheet(state, onAnswer = actions::chooseSide, onDismiss = actions::dismiss)
    if (state is RecognitionState.Pick) PickSheet(state, onSearch = actions::search, onChoose = actions::choose, onDismiss = actions::dismiss)
    if (state is RecognitionState.Notice) {
        NoticeSheet(
            state,
            onRetry = recognize,
            onPickManually = actions::pickManually,
            onHistory = { actions.dismiss(); onHistoryClick() },
            onDismiss = actions::dismiss,
        )
    }
    // The record that was put on is shown by the card of what is playing (PlayingCardHost), which takes the Started state.
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BusySheet(state: RecognitionState, onCancel: () -> Unit) {
    val listening = state as? RecognitionState.Listening
    val (title, hint) = when {
        listening == null -> Res.string.core_ui_recognize_identifying to Res.string.core_ui_recognize_identifying_hint
        listening.attempt >= 2 -> Res.string.core_ui_recognize_listening_again to Res.string.core_ui_recognize_listening_hint
        else -> Res.string.core_ui_recognize_listening to Res.string.core_ui_recognize_listening_hint
    }
    val progress by animateFloatAsState(listening?.progress ?: 0f, tween(180, easing = LinearEasing), label = "recognizeProgress")
    ModalBottomSheet(onDismissRequest = onCancel, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(148.dp), contentAlignment = Alignment.Center) {
                if (listening == null) {
                    CircularProgressIndicator(Modifier.fillMaxSize(), strokeWidth = 4.dp)
                } else {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxSize(),
                        strokeWidth = 4.dp,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                }
                VinylDisc(Modifier.size(112.dp), spinning = true)
            }
            Spacer(Modifier.height(20.dp))
            AnimatedContent(title, label = "recognizeTitle") { res ->
                Text(stringResource(res), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(4.dp))
            AnimatedContent(hint, label = "recognizeHint") { res ->
                Text(
                    stringResource(res),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onCancel) { Text(stringResource(Res.string.core_ui_cancel)) }
        }
    }
}

/** The song is on several records of the collection: which one is on the platter? */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChooseSheet(state: RecognitionState.Choose, onChoose: (RecognitionChoice) -> Unit, onPickManually: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 12.dp)) {
            Column(Modifier.padding(horizontal = 24.dp)) {
                Text(
                    stringResource(Res.string.core_ui_recognize_heard).uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.6.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(6.dp))
                Text(state.song.title, style = MaterialTheme.typography.headlineSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Text(state.song.artist, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                state.song.album?.let { album ->
                    val line = listOfNotNull(stringResource(Res.string.core_ui_recognize_from_album, album), state.song.year).joinToString(" · ")
                    Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(22.dp))
            Column(Modifier.padding(horizontal = 24.dp)) {
                val confirm = state.choices.size == 1
                Text(
                    stringResource(if (confirm) Res.string.core_ui_recognize_confirm_title else Res.string.core_ui_recognize_choose_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(if (confirm) Res.string.core_ui_recognize_confirm_hint else Res.string.core_ui_recognize_choose_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.choices.forEachIndexed { index, choice ->
                    ChoiceCard(choice, songTitle = state.song.title, best = index == 0, index = index, onClick = { onChoose(choice) })
                }
            }
            Row(Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.core_ui_cancel)) }
                TextButton(onClick = onPickManually) { Text(stringResource(Res.string.core_ui_recognize_pick)) }
            }
        }
    }
}

@Composable
private fun ChoiceCard(choice: RecognitionChoice, songTitle: String, best: Boolean, index: Int, onClick: () -> Unit) {
    // The cards come in one after the other, the likeliest first.
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(70L * index + 60)
        shown = true
    }
    AnimatedVisibility(
        visible = shown,
        enter = fadeIn(tween(260)) + slideInVertically(tween(320)) { it / 3 },
        exit = fadeOut(),
    ) {
        val record = choice.record
        val colors = MaterialTheme.colorScheme
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(24.dp),
            color = if (best) colors.primaryContainer.copy(alpha = 0.55f) else colors.surfaceContainerHigh,
            border = if (best) BorderStroke(1.5.dp, colors.primary) else null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                CatalogImage(
                    path = record.cover?.thumbPath,
                    contentDescription = null,
                    modifier = Modifier.size(76.dp).clip(RoundedCornerShape(16.dp)),
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(record.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        record.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val details = listOfNotNull(record.year?.toString(), record.formatDisplay.takeIf { it.isNotBlank() }).joinToString(" · ")
                    if (details.isNotEmpty()) Text(details, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    if (!choice.trackTitle.equals(songTitle, ignoreCase = true)) {
                        Text(
                            "«${choice.trackTitle}»",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (choice.sameAlbum || record.live != LiveState.None) {
                        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (choice.sameAlbum) Tag(stringResource(Res.string.core_ui_recognize_same_album), colors.primary, colors.onPrimary)
                            if (record.live != LiveState.None) Tag(stringResource(Res.string.core_ui_live), colors.tertiaryContainer, colors.onTertiaryContainer)
                        }
                    }
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier.size(44.dp).background(if (best) colors.primary else colors.secondaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(Res.string.core_ui_play),
                        tint = if (best) colors.onPrimary else colors.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun Tag(text: String, container: androidx.compose.ui.graphics.Color, content: androidx.compose.ui.graphics.Color) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = content,
        modifier = Modifier.background(container, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** Why nothing was put on the turntable. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoticeSheet(state: RecognitionState.Notice, onRetry: () -> Unit, onPickManually: () -> Unit, onHistory: () -> Unit, onDismiss: () -> Unit) {
    val (icon, title, text) = when (state.kind) {
        RecognitionNotice.NotInCollection -> Triple(Icons.Rounded.LibraryMusic, Res.string.core_ui_recognize_not_in_collection, Res.string.core_ui_recognize_not_in_collection_text)
        RecognitionNotice.NotRecognized -> Triple(Icons.Rounded.SearchOff, Res.string.core_ui_recognize_not_recognized, Res.string.core_ui_recognize_not_recognized_text)
        RecognitionNotice.RateLimited -> {
            val seconds = state.retryAfterSeconds
            // What the server asked for, when it said: seconds up to a minute and a half, else minutes.
            val body = when {
                seconds == null || seconds <= 0 -> Res.string.core_ui_recognize_rate_limited_text
                seconds <= 90 -> Res.string.core_ui_recognize_rate_limited_seconds
                else -> Res.string.core_ui_recognize_rate_limited_minutes
            }
            Triple(Icons.Rounded.Timer, Res.string.core_ui_recognize_rate_limited, body)
        }
        RecognitionNotice.Unreachable -> Triple(Icons.Rounded.CloudOff, Res.string.core_ui_recognize_unreachable, Res.string.core_ui_recognize_unreachable_text)
        RecognitionNotice.NoMicrophone -> Triple(Icons.Rounded.MicOff, Res.string.core_ui_recognize_no_microphone, Res.string.core_ui_recognize_no_microphone_text)
    }
    val openSettings = rememberAppSettingsOpener()
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(64.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            val song = state.song
            val wait = state.retryAfterSeconds
            Text(
                when {
                    song != null -> stringResource(text, song.title, song.artist)
                    state.kind == RecognitionNotice.RateLimited && wait != null && wait > 90 -> stringResource(text, (wait + 59) / 60)
                    state.kind == RecognitionNotice.RateLimited && wait != null && wait > 0 -> stringResource(text, wait)
                    else -> stringResource(text)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.core_ui_close)) }
                // With Shazam out of reach the record can still be chosen by hand.
                if (state.kind == RecognitionNotice.NotInCollection || state.kind == RecognitionNotice.NotRecognized ||
                    state.kind == RecognitionNotice.RateLimited || state.kind == RecognitionNotice.Unreachable
                ) {
                    OutlinedButton(onClick = onPickManually) { Text(stringResource(Res.string.core_ui_recognize_pick)) }
                }
                when (state.kind) {
                    RecognitionNotice.NoMicrophone -> Button(onClick = openSettings) { Text(stringResource(Res.string.core_ui_recognize_settings)) }
                    RecognitionNotice.NotInCollection -> Unit
                    else -> Button(onClick = onRetry) { Text(stringResource(Res.string.core_ui_recognize_retry)) }
                }
            }
            TextButton(onClick = onHistory) { Text(stringResource(Res.string.core_ui_recognize_history)) }
        }
    }
}

/** The song is on a later side: the whole record goes on (that side first), or only that side. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AskSideSheet(state: RecognitionState.AskSide, onAnswer: (Boolean) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CatalogImage(
                path = state.record.cover?.thumbPath,
                contentDescription = null,
                modifier = Modifier.size(96.dp).clip(RoundedCornerShape(20.dp)),
            )
            Spacer(Modifier.height(14.dp))
            Text(stringResource(Res.string.core_ui_recognize_side_title, state.side), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(state.record.title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(state.record.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(Res.string.core_ui_recognize_side_text, state.side),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            Button(onClick = { onAnswer(true) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.core_ui_recognize_side_whole)) }
            OutlinedButton(onClick = { onAnswer(false) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.core_ui_recognize_side_only, state.side))
            }
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.core_ui_cancel)) }
        }
    }
}

/** Looking for the record by hand in the collection. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickSheet(state: RecognitionState.Pick, onSearch: (String) -> Unit, onChoose: (RecognitionChoice) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 16.dp)) {
            Text(stringResource(Res.string.core_ui_recognize_pick_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 8.dp))
            state.song?.let {
                Text(
                    "${it.title} · ${it.artist}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = state.query,
                onValueChange = onSearch,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(stringResource(Res.string.core_ui_recognize_pick_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                shape = RoundedCornerShape(24.dp),
            )
            Spacer(Modifier.height(8.dp))
            if (state.query.isNotBlank() && state.results.isEmpty()) {
                Text(
                    stringResource(Res.string.core_ui_recognize_pick_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
            LazyColumn(Modifier.heightIn(max = 460.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(state.results, key = { it.record.key }) { choice ->
                    Surface(
                        onClick = { onChoose(choice) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            CatalogImage(
                                path = choice.record.cover?.thumbPath,
                                contentDescription = null,
                                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(choice.record.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    choice.record.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(Res.string.core_ui_play))
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
