package com.ilsecondodasinistra.discography.feature.detail

import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ilsecondodasinistra.discography.core.model.AnchoredNote
import com.ilsecondodasinistra.discography.core.ui.LocalNowPlaying
import com.ilsecondodasinistra.discography.core.model.NotesLayout
import com.ilsecondodasinistra.discography.core.model.SongLyrics
import com.ilsecondodasinistra.discography.core.model.SongNote
import com.ilsecondodasinistra.discography.core.model.TrackTranslation
import com.ilsecondodasinistra.discography.core.model.TranslationRow
import com.ilsecondodasinistra.discography.core.model.TranslatorNote
import com.ilsecondodasinistra.discography.core.model.rowIndexOf
import com.ilsecondodasinistra.discography.core.model.tidyTranslatedTitle
import com.ilsecondodasinistra.discography.core.model.versionChipNames
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.SegmentedButton
import com.ilsecondodasinistra.discography.core.model.translationRows
import com.ilsecondodasinistra.discography.core.model.layoutNotes
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_notes_title
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_notes_button
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_notes_on_line
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_notes_verified
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_notes_source
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_notes_general
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_notes_about
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_notes_about_more
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_notes_about_less
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_notes_show_italian
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_notes_show_original
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.ilsecondodasinistra.discography.core.ui.rememberScrollHide
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.VerticalDivider
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.ui.draw.alpha
import com.ilsecondodasinistra.discography.core.ui.ImmersiveSystemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.model.LYRICS_FONT_SIZES
import com.ilsecondodasinistra.discography.core.model.LyricLine
import com.ilsecondodasinistra.discography.core.model.currentLineIndex
import com.ilsecondodasinistra.discography.core.model.lyricsOffsetKey
import com.ilsecondodasinistra.discography.core.ui.KeepScreenOn
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.Res
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_back
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_album
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_earlier
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_hint
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_instrumental
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_larger
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_later
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_none
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_other_version
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_translation_approximate
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_translation_approximate_close
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_translation_approximate_open
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_translation_approximate_title
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_other_version_short
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_pause
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_resume
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_smaller
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_start
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_unsynced
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_font
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_fullscreen
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_fullscreen_exit
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_font_text
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_font_translation
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_translated_by
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_view_both
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_view_original
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_view_translation
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_translator_notes_button
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_translator_notes_on_line
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_translator_notes_title
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private const val OFFSET_STEP_MS = 500

/** The lyrics of one track ([position]) or, with a null position, of the whole album one after the other. */
@Composable
internal fun LyricsScreen(viewModel: LyricsViewModel, position: String?, startLine: Int?, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Wide enough (a tablet, a phone on its side) for the original and the translation to sit next to each other.
            val wide = maxWidth >= 600.dp
            var chosen by rememberSaveable { mutableStateOf<String?>(null) }
            var chosenVersion by rememberSaveable { mutableStateOf<String?>(null) }
            var fontPanel by rememberSaveable { mutableStateOf(false) }
            val ready = state as? LyricsUiState.Ready
            // Of every track the translation by the translator chosen (the first one when that translator did not do this track).
            val resolved: Map<String, TrackTranslation> = remember(ready?.translations, chosenVersion) {
                ready?.translations.orEmpty().mapValues { (_, list) -> list.firstOrNull { it.label == chosenVersion } ?: list.first() }
            }
            val shownTranslations = if (ready == null) emptyList() else if (position != null) ready.translations[position].orEmpty() else ready.translations.values.flatten()
            val hasTranslation = shownTranslations.isNotEmpty()
            val labels = shownTranslations.map { it.label }.filter { it.isNotBlank() }.distinct()
            val view = effectiveLyricsView(chosen, wide, hasTranslation)
            // The translator only matters while a translation is on screen: with the original alone the control would take room for nothing.
            val pickVersion = labels.size > 1 && view != LyricsView.Original
            val chipNames = remember(labels) { versionChipNames(labels) }
            // On a song page each version says who made it and whether it follows the lines, so the reader can pick one without trying them all
            // (on the album page a label is a different person on every track: only the names).
            val versionInfo: Map<String, VersionInfo> = if (position == null) emptyMap() else shownTranslations.associate { it.label to VersionInfo(it.credit, it.approximate) }
            val versionMenu: @Composable () -> Unit = {
                VersionMenu(labels, chipNames, versionInfo, selected = chosenVersion ?: labels.first()) { chosenVersion = it }
            }
            // Full screen: only the text (and the clock bar), edge to edge. On a short screen (a phone on its side) with a translation on it, it starts like that:
            // the bars above would leave no room for a verse. The button in the corner brings everything back.
            var fullscreen by rememberSaveable { mutableStateOf<Boolean?>(null) }
            val compactHeight = maxHeight < 520.dp
            val immersive = ready != null && (fullscreen ?: (compactHeight && view != LyricsView.Original))
            ImmersiveSystemBars(immersive)
            // On a short screen the header is one row: title, the chips, the two buttons; the rest of the room is for the text.
            val inlineChips: (@Composable () -> Unit)? = if (compactHeight && hasTranslation) {
                {
                    ViewSelector(view, wide) { chosen = it.name }
                    if (pickVersion) versionMenu()
                }
            } else null
            Column(Modifier.fillMaxSize().then(if (immersive) Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)) else Modifier.statusBarsPadding())) {
                if (!immersive) {
                val translatedTitle = position?.takeIf { view == LyricsView.Translation }?.let { p -> resolved[p]?.title?.takeIf { it.isNotBlank() }?.let(::tidyTranslatedTitle) }
                LyricsTopBar(
                    title = translatedTitle ?: position?.let { p -> ready?.tracks?.firstOrNull { it.position == p }?.title } ?: stringResource(Res.string.feature_detail_lyrics_album),
                    subtitle = ready?.let { "${it.artist} · ${it.title}" },
                    fontPanelOpen = fontPanel,
                    onToggleFontPanel = { fontPanel = !fontPanel },
                    onFullscreen = { fullscreen = true },
                    onBack = onBack,
                    inlineChips = inlineChips,
                )
                if (ready != null) {
                    AnimatedVisibility(fontPanel) {
                        val sampleTrack = (if (position != null) listOfNotNull(ready.tracks.firstOrNull { it.position == position }) else ready.tracks)
                            .firstOrNull { t -> t.lyrics?.lines?.any { it.text.isNotBlank() } == true }
                        FontPanel(
                            textStep = ready.fontStep,
                            translationStep = ready.translationFontStep,
                            showTranslation = hasTranslation && view != LyricsView.Original,
                            sample = sampleTrack?.lyrics?.lines?.firstOrNull { it.text.isNotBlank() }?.text,
                            translationSample = sampleTrack?.let { resolved[it.position] }?.chunks?.firstOrNull()?.italian?.firstOrNull(),
                            onTextStep = viewModel::setFontStep,
                            onTranslationStep = viewModel::setTranslationFontStep,
                        )
                    }
                }
                // In a song page the view shares its row with the notes buttons (SongLyricsPage); on the album page with the translator.
                if (hasTranslation && inlineChips == null && position == null) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        ViewSelector(view, wide) { chosen = it.name }
                        if (pickVersion) versionMenu()
                    }
                }
                }
                if (ready == null) {
                    if (state is LyricsUiState.NotFound) Message(stringResource(Res.string.feature_detail_lyrics_none))
                } else if (position != null) {
                    SongLyricsPage(
                        viewModel, ready, position, startLine, view, resolved[position], immersive, compactHeight,
                        viewChips = if (hasTranslation && inlineChips == null) ({ ViewSelector(view, wide) { chosen = it.name } }) else null,
                        versionRow = if (pickVersion && inlineChips == null) ({ Box(Modifier.padding(horizontal = 16.dp)) { versionMenu() } }) else null,
                    )
                } else {
                    AlbumLyricsPage(ready, view, resolved, immersive, compactHeight)
                }
            }
            if (immersive) {
                FilledTonalIconButton(
                    onClick = { fullscreen = false },
                    modifier = Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(8.dp).size(40.dp).alpha(0.7f),
                ) { Icon(Icons.Rounded.FullscreenExit, contentDescription = stringResource(Res.string.feature_detail_lyrics_fullscreen_exit)) }
            }
        }
    }
}

@Composable
private fun LyricsTopBar(title: String, subtitle: String?, fontPanelOpen: Boolean, onToggleFontPanel: () -> Unit, onFullscreen: () -> Unit, onBack: () -> Unit, inlineChips: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = if (inlineChips != null) 0.dp else 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.feature_detail_back)) }
        Column(if (inlineChips != null) Modifier.widthIn(max = 190.dp) else Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        }
        if (inlineChips != null) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { inlineChips() }
        }
        IconButton(onClick = onFullscreen) { Icon(Icons.Rounded.Fullscreen, contentDescription = stringResource(Res.string.feature_detail_lyrics_fullscreen)) }
        IconButton(onClick = onToggleFontPanel) {
            Icon(
                Icons.Rounded.TextFields,
                contentDescription = stringResource(Res.string.feature_detail_lyrics_font),
                tint = if (fontPanelOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The panel that folds away under the top bar: − and + for the size of the lyrics and of the translation, each with a line shown at that size. */
@Composable
private fun FontPanel(
    textStep: Int,
    translationStep: Int,
    showTranslation: Boolean,
    sample: String?,
    translationSample: String?,
    onTextStep: (Int) -> Unit,
    onTranslationStep: (Int) -> Unit,
) {
    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FontRow(stringResource(Res.string.feature_detail_lyrics_font_text), textStep, sample ?: "Aa", onTextStep)
            if (showTranslation) FontRow(stringResource(Res.string.feature_detail_lyrics_font_translation), translationStep, translationSample ?: "Aa", onTranslationStep)
        }
    }
}

@Composable
private fun FontRow(label: String, step: Int, sample: String, onStep: (Int) -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            IconButton(onClick = { onStep(step - 1) }, enabled = step > 0) {
                Icon(Icons.Rounded.Remove, contentDescription = stringResource(Res.string.feature_detail_lyrics_smaller))
            }
            Text("${LYRICS_FONT_SIZES[step.coerceIn(0, LYRICS_FONT_SIZES.lastIndex)]}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.widthIn(min = 28.dp), textAlign = TextAlign.Center)
            IconButton(onClick = { onStep(step + 1) }, enabled = step < LYRICS_FONT_SIZES.lastIndex) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(Res.string.feature_detail_lyrics_larger))
            }
        }
        // The preview: a line of the song at the size chosen, changing as the buttons are pressed.
        Text(
            sample,
            fontSize = LYRICS_FONT_SIZES[step.coerceIn(0, LYRICS_FONT_SIZES.lastIndex)].sp,
            lineHeight = LYRICS_FONT_SIZES[step.coerceIn(0, LYRICS_FONT_SIZES.lastIndex)].sp * 1.35f,
            maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 6.dp),
        )
    }
}

/** What the menu of the translators says of a version: who made it (the credit line of the source), and whether it follows the lines one by one. */
private class VersionInfo(val credit: String?, val approximate: Boolean)

/**
 * When a track has been translated by more than one person: which translation is shown. One button with the version on screen (a translate icon, so it
 * doesn't look like the view selector next to it) and a menu listing them all, each with its credit line and a mark when it is approximate.
 */
@Composable
private fun VersionMenu(labels: List<String>, names: Map<String, String>, info: Map<String, VersionInfo>, selected: String, onChange: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val translatedBy = stringResource(Res.string.feature_detail_lyrics_translated_by)
    Box {
        androidx.compose.material3.OutlinedButton(
            onClick = { open = true },
            contentPadding = PaddingValues(start = 12.dp, end = 6.dp),
            modifier = Modifier.height(36.dp).semantics { contentDescription = "$translatedBy ${names[selected] ?: selected}" },
        ) {
            Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(names[selected] ?: selected, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 180.dp))
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        androidx.compose.material3.DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Text(translatedBy, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            labels.forEach { label ->
                val about = info[label]
                androidx.compose.material3.DropdownMenuItem(
                    leadingIcon = { if (label == selected) Icon(Icons.Rounded.Check, contentDescription = null) else Spacer(Modifier.size(24.dp)) },
                    text = {
                        Column(Modifier.widthIn(max = 300.dp).padding(vertical = 4.dp)) {
                            Text(names[label] ?: label, style = MaterialTheme.typography.bodyLarge)
                            about?.credit?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
                            if (about?.approximate == true) Text(stringResource(Res.string.feature_detail_translation_approximate_title), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                        }
                    },
                    onClick = { onChange(label); open = false },
                )
            }
        }
    }
}

private fun Modifier.semanticsLabel(label: String) = semantics { contentDescription = label }

@Composable
private fun Message(text: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

/** One track: the lines, and when they have times, the controls that make them follow the song. [view] says whether the Italian translation is shown (when there is one). */
@Composable
private fun SongLyricsPage(viewModel: LyricsViewModel, state: LyricsUiState.Ready, position: String, startLine: Int?, view: LyricsView, translation: TrackTranslation?, immersive: Boolean, compact: Boolean, viewChips: (@Composable () -> Unit)? = null, versionRow: (@Composable () -> Unit)? = null) {
    val track = state.tracks.firstOrNull { it.position == position }
    val lyrics = track?.lyrics
    val songNotes = state.notes[position].orEmpty()
    if (lyrics == null || lyrics.instrumental) {
        val hint = stringResource(if (lyrics == null) Res.string.feature_detail_lyrics_none else Res.string.feature_detail_lyrics_instrumental)
        // Nothing to sing, but Genius has notes on the song: they are the page.
        if (songNotes.isEmpty()) Message(hint) else NotesOnlyPage(hint, songNotes)
        return
    }
    val fontSize = LYRICS_FONT_SIZES[state.fontStep].sp
    val offsetMs = state.offsets[lyricsOffsetKey(state.releaseId, position)] ?: 0
    val clock = rememberLyricsClock()
    val listState = rememberLazyListState()
    // The clock bar slips away while the text is scrolled down by hand and comes back on the way up (an automatic scroll does not count).
    val barHide = rememberScrollHide()
    // The Genius notes: placed on the lines they comment on, the others kept as notes of the whole song.
    val layout = remember(lyrics, state.notes[position]) { layoutNotes(lyrics.lines, state.notes[position].orEmpty()) }
    val shown = if (translation == null) LyricsView.Original else view
    // The translation as rows (one row = some lines of the original and the Italian passage that translates them); the list holds rows when it is shown.
    val rows = remember(lyrics, translation) { translationRows(lyrics.lines.size, translation) }
    val translatorNotes = remember(translation, rows) { translatorNotesOf(translation, rows) }
    var notesAtLine by remember { mutableStateOf<List<AnchoredNote>?>(null) }
    var translatorSheet by remember { mutableStateOf<List<SongNote>?>(null) }
    var allTranslatorNotes by remember { mutableStateOf(false) }
    // The description card is the first item of the list: every line (or row) is one place further.
    val approximate = view != LyricsView.Original && translation?.approximate == true
    // Full screen is only the text: the "Sul brano" card would fill a phone on its side by itself.
    val about = layout.description?.takeIf { !immersive }
    val lead = (if (approximate) 1 else 0) + (if (about != null) 1 else 0)
    fun itemOf(line: Int) = lead + if (shown == LyricsView.Original) line else rowIndexOf(rows, line).coerceAtLeast(0)
    // The other way round: the first line of the item at [item] (0 above the text, the last line on the spacer after it).
    fun lineOfItem(item: Int): Int {
        val k = item - lead
        if (k <= 0) return 0
        return if (shown == LyricsView.Original) k.coerceAtMost(lyrics.lines.lastIndex) else rows.getOrNull(k)?.from ?: lyrics.lines.lastIndex
    }
    var allNotes by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val current by remember(lyrics, offsetMs) { derivedStateOf { if (lyrics.synced) currentLineIndex(lyrics.lines, clock.positionMs, offsetMs.toLong()) else -1 } }
    // Coming from the search: the line found is shown (and marked) until the clock is started.
    val searched = startLine?.takeIf { !clock.running && clock.positionMs == 0L && it in lyrics.lines.indices }
    LaunchedEffect(startLine) { if (startLine != null && startLine in lyrics.lines.indices) listState.animateScrollToLine(itemOf(startLine)) }
    // Switching between original, translation and side by side (or translator, or full screen) changes what every item of the list is: the reader
    // stays on the verse they were reading instead of landing wherever the same item number now falls.
    var topLine by remember { mutableStateOf(0) }
    LaunchedEffect(shown, rows, lead) {
        if (topLine > 0 && !clock.running) listState.scrollToItem(itemOf(topLine))
        androidx.compose.runtime.snapshotFlow { listState.firstVisibleItemIndex }.collect { topLine = lineOfItem(it) }
    }
    // The record on the platter was recognised and this song is playing now: the clock starts where the record is, so the line sung is already the right one.
    val playing = LocalNowPlaying.current.nowPlaying
    LaunchedEffect(position, playing?.startedAt, playing?.releaseId) {
        val now = System.currentTimeMillis()
        val track = playing?.takeIf { it.releaseId == state.releaseId }?.trackAt(now)
        if (lyrics.synced && track != null && track.position == position && startLine == null && !clock.running && clock.positionMs == 0L) {
            clock.start((now - (playing.startedAt + track.startMs)).coerceAtLeast(0L) + offsetMs)
        }
    }
    KeepScreenOn(lyrics.synced && clock.running)
    LaunchedEffect(current, clock.running, shown) {
        if (clock.running && current >= 0) listState.animateScrollToLine(itemOf(current))
    }
    Column(Modifier.fillMaxSize()) {
        // The words come from a version of another length, or the translation does not follow the lines: said first, where it can't be missed.
        val showTranslatorNotes = shown != LyricsView.Original && translatorNotes.isNotEmpty()
        val showGeniusNotes = shown != LyricsView.Translation && !layout.isEmpty
        // A short screen: with a clock bar the notes buttons move into it (icon and count), so no line of their own is left above the text.
        val notesInBar = compact && lyrics.synced
        val notesIcons: @Composable () -> Unit = {
            if (showTranslatorNotes) {
                TextButton(onClick = { allTranslatorNotes = true }) {
                    Icon(Icons.Rounded.Translate, contentDescription = stringResource(Res.string.feature_detail_translator_notes_title), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${translatorNotes.size}")
                }
            }
            if (showGeniusNotes) {
                TextButton(onClick = { allNotes = true }) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = stringResource(Res.string.feature_detail_notes_button, layout.anchored.size + layout.general.size), tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${layout.anchored.size + layout.general.size}")
                }
            }
        }
        val notesButtons: @Composable () -> Unit = {
            if (showTranslatorNotes) {
                TextButton(onClick = { allTranslatorNotes = true }) {
                    Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(Res.string.feature_detail_translator_notes_button, translatorNotes.size))
                }
            }
            if (showGeniusNotes) {
                TextButton(onClick = { allNotes = true }) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(Res.string.feature_detail_notes_button, layout.anchored.size + layout.general.size))
                }
            }
        }
        if (!immersive) {
            if (compact) {
                // One line: the warning (short) and the notes buttons. The approximate translation has its own folded warning on top of the text already.
                if (lyrics.otherVersion || (!notesInBar && (showTranslatorNotes || showGeniusNotes))) {
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            if (lyrics.otherVersion) NoticeLine(stringResource(Res.string.feature_detail_lyrics_other_version_short))
                        }
                        if (!notesInBar) notesButtons()
                    }
                }
            } else {
                if (lyrics.otherVersion) {
                    Surface(
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.Info, contentDescription = null)
                            Text(stringResource(Res.string.feature_detail_lyrics_other_version), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (viewChips != null) {
                    // Portrait: the view chips and the notes buttons share one row: the buttons with their words when they fit, only icon and count when not.
                    ChipsAndNotes(
                        chips = { Row(Modifier.padding(start = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { viewChips() } },
                        full = { Row { notesButtons() } },
                        short = { Row { notesIcons() } },
                        hasNotes = showTranslatorNotes || showGeniusNotes,
                    )
                    versionRow?.invoke()
                } else if (showTranslatorNotes || showGeniusNotes) Row(Modifier.align(Alignment.End).padding(end = 8.dp)) { notesButtons() }
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().nestedScroll(barHide.connection), state = listState, contentPadding = lyricsPadding(immersive, top = 24.dp)) {
            if (approximate) item(key = "approximate") { ApproximateWarning() }
            about?.let { item(key = "about") { AboutCard(it, position) } }
            val sung = searched ?: if (lyrics.synced) current else -1
            if (shown == LyricsView.Original) {
                items(lyrics.lines.size) { index ->
                    val line = lyrics.lines[index]
                    val here = layout.notesAt(index)
                    LyricLineText(line, fontSize, highlighted = index == sung, dimmed = lyrics.synced && clock.running && index != current, noted = here.isNotEmpty(), onNotes = { notesAtLine = here }) {
                        // "We are here": the clock goes to this line (as shifted by the offset) and runs from there.
                        line.timeMs?.let { clock.start(it + offsetMs) }
                    }
                }
            } else {
                items(rows.size) { index ->
                    val row = rows[index]
                    TranslatedRow(
                        row = row,
                        lines = lyrics.lines,
                        view = shown,
                        fontSize = fontSize,
                        translationSize = LYRICS_FONT_SIZES[state.translationFontStep].sp,
                        sungLine = sung,
                        dimmed = lyrics.synced && clock.running,
                        genius = layout,
                        onGeniusNotes = { notesAtLine = it },
                        onTranslatorNotes = { translatorSheet = it },
                    ) {
                        (row.from..row.last).firstNotNullOfOrNull { lyrics.lines[it].timeMs }?.let { clock.start(it + offsetMs) }
                    }
                }
            }
            item { Spacer(Modifier.height(160.dp)) }
        }
        notesAtLine?.let { here -> NotesSheet(here.map { it.note }, general = false, onDismiss = { notesAtLine = null }) }
        translatorSheet?.let { here -> NotesSheet(here, general = false, translator = true, onDismiss = { translatorSheet = null }) }
        if (allNotes) {
            NotesSheet(
                notes = layout.all,
                general = true,
                onDismiss = { allNotes = false },
                onNoteClick = { note ->
                    layout.anchored.firstOrNull { it.note === note }?.let { a -> allNotes = false; scope.launch { listState.animateScrollToLine(itemOf(a.firstLine)) } }
                },
            )
        }
        if (allTranslatorNotes) {
            NotesSheet(
                notes = translatorNotes.map { it.first },
                general = true,
                translator = true,
                onDismiss = { allTranslatorNotes = false },
                onNoteClick = { note ->
                    translatorNotes.firstOrNull { it.first === note }?.second?.takeIf { it >= 0 }?.let { r -> allTranslatorNotes = false; scope.launch { listState.animateScrollToLine(lead + r) } }
                },
            )
        }
        if (lyrics.synced) {
            AnimatedVisibility(barHide.visible, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            SyncBar(
                clock = clock,
                offsetMs = offsetMs,
                onOffset = { viewModel.setOffset(state.releaseId, position, it) },
                compact = immersive || compact,
                extra = if (notesInBar && !immersive) {
                    { notesIcons() }
                } else null,
            )
            }
        } else if (!lyrics.otherVersion) {
            Text(
                stringResource(Res.string.feature_detail_lyrics_unsynced),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.navigationBarsPadding().padding(16.dp),
            )
        }
    }
}

/** The translator's notes of a track as the sheets list them (the ones of the whole song first), each with the row it sits on (-1 = none). */
private fun translatorNotesOf(translation: TrackTranslation?, rows: List<TranslationRow>): List<Pair<SongNote, Int>> {
    if (translation == null) return emptyList()
    return translation.notes.map { it.asSongNote() to -1 } + rows.flatMapIndexed { i, r -> r.notes.map { it.asSongNote() to i } }
}

private fun TranslatorNote.asSongNote() = SongNote(fragment = on, text = text)

/**
 * One row of a translated song. Translation only: the Italian passage (the original, paler, where nothing translates it). Side by side: the original lines
 * on the left, the Italian on the right; both are cells of the same row, so they scroll as one and stay level whatever the number of lines.
 */
@Composable
private fun TranslatedRow(
    row: TranslationRow,
    lines: List<LyricLine>,
    view: LyricsView,
    fontSize: androidx.compose.ui.unit.TextUnit,
    translationSize: androidx.compose.ui.unit.TextUnit,
    sungLine: Int,
    dimmed: Boolean,
    genius: NotesLayout,
    onGeniusNotes: (List<AnchoredNote>) -> Unit,
    onTranslatorNotes: (List<SongNote>) -> Unit,
    onClick: () -> Unit,
) {
    val here = sungLine in row
    val italian = if (row.isTranslated) {
        @Composable {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    row.italian.joinToString("\n"),
                    fontSize = translationSize,
                    lineHeight = translationSize * 1.35f,
                    fontWeight = if (here) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        here -> MaterialTheme.colorScheme.primary
                        dimmed -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.weight(1f).padding(vertical = 5.dp),
                )
                if (row.notes.isNotEmpty()) {
                    IconButton(onClick = { onTranslatorNotes(row.notes.map { it.asSongNote() }) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Translate, contentDescription = stringResource(Res.string.feature_detail_translator_notes_on_line), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    } else null
    if (view == LyricsView.Translation) {
        if (italian != null) {
            Box(Modifier.fillMaxWidth().clickable(onClick = onClick)) { italian() }
        } else {
            // Nothing translates these lines: they stay as they are, paler, so the song is whole.
            val text = (row.from..row.last).joinToString("\n") { lines[it].text }.trim()
            if (text.isEmpty()) {
                Spacer(Modifier.height((translationSize.value * 0.9f).dp).fillMaxWidth().clickable(onClick = onClick))
            } else {
                // Paler, but the line being sung still stands out: a chorus the translator wrote once is sung again here.
                Text(
                    text,
                    fontSize = translationSize,
                    lineHeight = translationSize * 1.35f,
                    fontWeight = if (here) FontWeight.Bold else FontWeight.Normal,
                    color = if (here) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 5.dp),
                )
            }
        }
    } else if (row.isTranslated && row.italian.size == row.count) {
        // Line by line (the usual case): each verse sits level with its own translation, even when one of the two wraps onto a second line.
        Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
            for (k in 0 until row.count) {
                val index = row.from + k
                val notes = genius.notesAt(index)
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.Top) {
                    Box(Modifier.weight(1f)) {
                        LyricLineText(lines[index], fontSize, highlighted = index == sungLine, dimmed = dimmed && index != sungLine, noted = notes.isNotEmpty(), onNotes = { onGeniusNotes(notes) }, onClick = onClick)
                    }
                    VerticalDivider(Modifier.padding(horizontal = 12.dp).fillMaxHeight(), color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            row.italian[k],
                            fontSize = translationSize,
                            lineHeight = translationSize * 1.35f,
                            fontWeight = if (index == sungLine) FontWeight.Bold else FontWeight.Normal,
                            color = when {
                                index == sungLine -> MaterialTheme.colorScheme.primary
                                dimmed -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.weight(1f).padding(vertical = 5.dp),
                        )
                        // The translator's notes of the passage hang on its last line.
                        if (k == row.count - 1 && row.notes.isNotEmpty()) {
                            IconButton(onClick = { onTranslatorNotes(row.notes.map { it.asSongNote() }) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Translate, contentDescription = stringResource(Res.string.feature_detail_translator_notes_on_line), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    } else {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).clickable(onClick = onClick), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                for (index in row.from..row.last) {
                    val notes = genius.notesAt(index)
                    LyricLineText(lines[index], fontSize, highlighted = index == sungLine, dimmed = dimmed && index != sungLine, noted = notes.isNotEmpty(), onNotes = { onGeniusNotes(notes) }, onClick = onClick)
                }
            }
            // A thin line between the two columns tells the texts apart; the rows touch, so it runs unbroken from the first line to the last.
            VerticalDivider(Modifier.padding(horizontal = 12.dp).fillMaxHeight(), color = MaterialTheme.colorScheme.outlineVariant)
            Box(Modifier.weight(1f)) { italian?.invoke() }
        }
    }
}

/** The chips on the left and the notes buttons on the right of one row: [full] when both fit, else [short]. */
@Composable
private fun ChipsAndNotes(chips: @Composable () -> Unit, full: @Composable () -> Unit, short: @Composable () -> Unit, hasNotes: Boolean) {
    androidx.compose.ui.layout.SubcomposeLayout(Modifier.fillMaxWidth().padding(end = 8.dp)) { constraints ->
        val loose = androidx.compose.ui.unit.Constraints()
        val chipsP = subcompose("chips", chips).map { it.measure(loose) }
        val chipsW = chipsP.maxOfOrNull { it.width } ?: 0
        var notesP = emptyList<androidx.compose.ui.layout.Placeable>()
        if (hasNotes) {
            val fullP = subcompose("full", full).map { it.measure(loose) }
            notesP = if (chipsW + (fullP.maxOfOrNull { it.width } ?: 0) <= constraints.maxWidth) fullP else subcompose("short", short).map { it.measure(loose) }
        }
        val h = maxOf(chipsP.maxOfOrNull { it.height } ?: 0, notesP.maxOfOrNull { it.height } ?: 0)
        layout(constraints.maxWidth, h) {
            chipsP.forEach { it.placeRelative(0, (h - it.height) / 2) }
            notesP.forEach { it.placeRelative(constraints.maxWidth - it.width, (h - it.height) / 2) }
        }
    }
}

/** Original, translation and (when the screen is wide enough) both side by side: one segmented control, a choice of how to read, not a filter. */
@Composable
private fun ViewSelector(view: LyricsView, wide: Boolean, onChange: (LyricsView) -> Unit) {
    val options = LyricsView.entries.filter { wide || it != LyricsView.Both }
    androidx.compose.material3.SingleChoiceSegmentedButtonRow(Modifier.height(36.dp)) {
        options.forEachIndexed { i, option ->
            SegmentedButton(
                selected = option == view,
                onClick = { onChange(option) },
                shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(i, options.size),
                icon = {},
            ) {
                Text(
                    stringResource(
                        when (option) {
                            LyricsView.Original -> Res.string.feature_detail_lyrics_view_original
                            LyricsView.Translation -> Res.string.feature_detail_lyrics_view_translation
                            LyricsView.Both -> Res.string.feature_detail_lyrics_view_both
                        },
                    ),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/** What to show for a track that may have a translation: nothing chosen = both side by side when the screen is wide, else the original. */
internal fun effectiveLyricsView(chosen: String?, wide: Boolean, hasTranslation: Boolean): LyricsView {
    if (!hasTranslation) return LyricsView.Original
    val picked = LyricsView.entries.firstOrNull { it.name == chosen }
    return when {
        picked == null -> if (wide) LyricsView.Both else LyricsView.Original
        picked == LyricsView.Both && !wide -> LyricsView.Translation
        else -> picked
    }
}

internal enum class LyricsView { Original, Translation, Both }

private suspend fun LazyListState.animateScrollToLine(index: Int) {
    // The sung line sits a third of the way down, so the next ones are visible.
    animateScrollToItem(index, scrollOffset = -layoutInfo.viewportSize.height / 3)
}

@Composable
private fun LyricLineText(line: LyricLine, fontSize: androidx.compose.ui.unit.TextUnit, highlighted: Boolean, dimmed: Boolean, noted: Boolean = false, onNotes: () -> Unit = {}, onClick: () -> Unit = {}) {
    if (line.text.isBlank()) {
        Spacer(Modifier.height((fontSize.value * 0.9f).dp).clickable(onClick = onClick).fillMaxWidth())
        return
    }
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
    Text(
        line.text,
        fontSize = fontSize,
        lineHeight = fontSize * 1.35f,
        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
        color = when {
            highlighted -> MaterialTheme.colorScheme.primary
            dimmed -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            else -> MaterialTheme.colorScheme.onSurface
        },
        modifier = Modifier.weight(1f).padding(vertical = 5.dp),
    )
    if (noted) {
        IconButton(onClick = onNotes, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.Lightbulb, contentDescription = stringResource(Res.string.feature_detail_notes_on_line), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
    }
    }
}

/** "Fai partire con la canzone", then pause/resume, the elapsed time and the − / + that shift the lyrics by half a second. */
@Composable
private fun SyncBar(clock: LyricsClock, offsetMs: Int, onOffset: (Int) -> Unit, compact: Boolean = false, extra: (@Composable () -> Unit)? = null) {
    Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = if (compact) 4.dp else 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // The start button takes the room the offset controls leave: on a narrow phone its words end with "…" instead of pushing the + off the edge.
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!clock.running && clock.positionMs == 0L) {
                        FilledTonalButton(onClick = { clock.start(0) }, contentPadding = PaddingValues(start = 12.dp, end = 16.dp)) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(stringResource(Res.string.feature_detail_lyrics_start), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    } else {
                        FilledTonalButton(onClick = { if (clock.running) clock.pause() else clock.start() }, contentPadding = PaddingValues(start = 12.dp, end = 16.dp)) {
                            Icon(if (clock.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(stringResource(if (clock.running) Res.string.feature_detail_lyrics_pause else Res.string.feature_detail_lyrics_resume), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                        Text(formatClock(clock.positionMs), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    }
                }
                extra?.invoke()
                IconButton(onClick = { onOffset(offsetMs - OFFSET_STEP_MS) }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Remove, contentDescription = stringResource(Res.string.feature_detail_lyrics_earlier))
                }
                Text(formatOffset(offsetMs), style = MaterialTheme.typography.labelLarge, modifier = Modifier.widthIn(min = 44.dp), textAlign = TextAlign.Center, maxLines = 1)
                IconButton(onClick = { onOffset(offsetMs + OFFSET_STEP_MS) }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(Res.string.feature_detail_lyrics_later))
                }
            }
            if (!compact) Text(stringResource(Res.string.feature_detail_lyrics_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

internal fun formatClock(ms: Long): String {
    val total = ms / 1000
    return "${total / 60}:${(total % 60).toString().padStart(2, '0')}"
}

/** "+0,5 s", "−1,5 s", "0 s" (Italian decimal comma). */
internal fun formatOffset(ms: Int): String {
    if (ms == 0) return "0 s"
    val abs = kotlin.math.abs(ms)
    return (if (ms > 0) "+" else "−") + "${abs / 1000},${abs % 1000 / 100} s"
}

/** What the album page shows of one track: its text (if any), its Genius notes and where they sit on the lines, and its translation when there is one. */
private class AlbumEntry(val track: LyricsTrack, val layout: NotesLayout, val translation: TrackTranslation?, val view: LyricsView, immersive: Boolean) {
    /** The "Sul brano" card: not in full screen, which is only the text. */
    val about: SongNote? = layout.description?.takeIf { !immersive }
    val lyrics: SongLyrics? = track.lyrics
    val rows: List<TranslationRow> = if (view == LyricsView.Original || lyrics == null || lyrics.instrumental) emptyList() else translationRows(lyrics.lines.size, translation)
    val translatorNotes: List<Pair<SongNote, Int>> = if (view == LyricsView.Original) emptyList() else translatorNotesOf(translation, rows)
    val geniusButton get() = view != LyricsView.Translation && !layout.isEmpty
    val translatorButton get() = translatorNotes.isNotEmpty()

    val warning get() = view != LyricsView.Original && translation?.approximate == true

    /** How many list items the track takes: header, the warning, "Sul brano" card, the row of the "Note" buttons, the lines or rows, a spacer. */
    val itemCount: Int
        get() = 1 + (if (warning) 1 else 0) + (if (about != null) 1 else 0) + (if (geniusButton || translatorButton) 1 else 0) +
            (lyrics?.let { if (it.instrumental) 1 else if (view == LyricsView.Original) it.lines.size else rows.size } ?: 0) + 1
}

/**
 * Every track one after the other, titled by position, with what Genius says about it (the "Sul brano" card, a button with all the notes and an icon on the
 * commented lines); a bar at the top jumps to a track and highlights the one on screen, scrolling itself to keep it in view. Without timing: it is a page to read.
 * Tracks that have a translation follow [view] (the others stay as they are).
 */
@Composable
private fun AlbumLyricsPage(state: LyricsUiState.Ready, view: LyricsView, translations: Map<String, TrackTranslation>, immersive: Boolean, compact: Boolean = false) {
    val fontSize = LYRICS_FONT_SIZES[state.fontStep].sp
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // Tracks that have a text or notes; each remembers its notes placed on its lines.
    val entries = remember(state.tracks, state.notes, translations, view, immersive) {
        state.tracks.filter { it.lyrics != null || state.notes[it.position].orEmpty().isNotEmpty() }
            .map {
                val translation = translations[it.position]
                AlbumEntry(it, layoutNotes(it.lyrics?.lines.orEmpty(), state.notes[it.position].orEmpty()), translation, if (translation == null) LyricsView.Original else view, immersive)
            }
    }
    // The list index of every header, for the jump bar and to know which track is on screen.
    val headerIndex = remember(entries) {
        var next = 0
        entries.map { e -> next.also { next += e.itemCount } }
    }
    val current by remember(headerIndex) {
        derivedStateOf {
            val first = listState.firstVisibleItemIndex
            headerIndex.indexOfLast { it <= first }.coerceAtLeast(0)
        }
    }
    var sheet by remember { mutableStateOf<SheetRequest?>(null) }
    Column(Modifier.fillMaxSize()) {
        // The tracks as tabs (an index of the page, unlike the chips and buttons above): the tab row scrolls by itself to keep the track being read in view.
        if (!immersive && entries.isNotEmpty()) {
            androidx.compose.material3.SecondaryScrollableTabRow(
                selectedTabIndex = current.coerceIn(0, entries.lastIndex),
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.background,
                minTabWidth = 72.dp,
            ) {
                entries.forEachIndexed { i, e ->
                    androidx.compose.material3.Tab(
                        selected = i == current,
                        onClick = { scope.launch { listState.animateScrollToItem(headerIndex[i]) } },
                        text = { Text(e.title(), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 220.dp)) },
                    )
                }
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState, contentPadding = lyricsPadding(immersive, top = 16.dp)) {
            entries.forEach { e ->
                val t = e.track
                item(key = "h-${t.position}") {
                    Column(Modifier.padding(top = 20.dp, bottom = 8.dp)) {
                        Text(e.title(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        // Side by side the original title stays too: the title in Italian is a line of its own.
                        e.translation?.title?.takeIf { e.view == LyricsView.Both && it.isNotBlank() && !it.equals(t.title, ignoreCase = true) }?.let {
                            Text(tidyTranslatedTitle(it), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (e.warning) item(key = "w-${t.position}") { ApproximateWarning() }
                e.about?.let { about -> item(key = "a-${t.position}") { AboutCard(about, t.position) } }
                // The two kinds of notes side by side: one row, not two.
                if (e.translatorButton || e.geniusButton) {
                    item(key = "n-${t.position}") {
                        Row(Modifier.padding(bottom = 4.dp)) {
                            if (e.translatorButton) {
                                TextButton(onClick = { sheet = SheetRequest(e.translatorNotes.map { it.first }, general = true, translator = true) }) {
                                    Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(Res.string.feature_detail_translator_notes_button, e.translatorNotes.size))
                                }
                            }
                            if (e.geniusButton) {
                                TextButton(onClick = { sheet = SheetRequest(e.layout.all, general = true) }) {
                                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(Res.string.feature_detail_notes_button, e.layout.anchored.size + e.layout.general.size))
                                }
                            }
                        }
                    }
                }
                val lyrics = e.lyrics
                if (lyrics != null) {
                    if (lyrics.instrumental) {
                        item(key = "i-${t.position}") {
                            Text(stringResource(Res.string.feature_detail_lyrics_instrumental), fontSize = fontSize, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else if (e.view == LyricsView.Original) {
                        items(lyrics.lines.size, key = { "l-${t.position}-$it" }) { i ->
                            val here = e.layout.notesAt(i)
                            LyricLineText(lyrics.lines[i], fontSize, highlighted = false, dimmed = false, noted = here.isNotEmpty(), onNotes = { sheet = SheetRequest(here.map { it.note }, general = false) })
                        }
                    } else {
                        items(e.rows.size, key = { "r-${t.position}-$it" }) { i ->
                            TranslatedRow(
                                row = e.rows[i],
                                lines = lyrics.lines,
                                view = e.view,
                                fontSize = fontSize,
                                translationSize = LYRICS_FONT_SIZES[state.translationFontStep].sp,
                                sungLine = -1,
                                dimmed = false,
                                genius = e.layout,
                                onGeniusNotes = { here -> sheet = SheetRequest(here.map { it.note }, general = false) },
                                onTranslatorNotes = { notes -> sheet = SheetRequest(notes, general = false, translator = true) },
                                onClick = {},
                            )
                        }
                    }
                }
                item(key = "e-${t.position}") { Spacer(Modifier.height(8.dp)) }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(48.dp)) }
        }
    }
    sheet?.let { s -> NotesSheet(s.notes, s.general, translator = s.translator, onDismiss = { sheet = null }) }
}

/** A one-line warning for a short screen: a small icon and a line of text. */
@Composable
private fun NoticeLine(text: String) {
    Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

/** Above a translation made from a text that does not fit the lyrics line by line: some lines may be missing or out of place. */
@Composable
private fun ApproximateWarning() {
    // Always starts folded: one line; the reader opens it if they care.
    var open by rememberSaveable { mutableStateOf(false) }
    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        onClick = { open = !open },
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(Res.string.feature_detail_translation_approximate_title), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = stringResource(if (open) Res.string.feature_detail_translation_approximate_close else Res.string.feature_detail_translation_approximate_open))
            }
            if (open) Text(stringResource(Res.string.feature_detail_translation_approximate), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

/** The notes a sheet is asked to show: [translator] = the translator's, not Genius'. */
private class SheetRequest(val notes: List<SongNote>, val general: Boolean, val translator: Boolean = false)

/** The title a track is listed with: its Italian title when only the translation is shown. */
private fun AlbumEntry.title() = if (view == LyricsView.Translation) translation?.title?.takeIf { it.isNotBlank() }?.let(::tidyTranslatedTitle) ?: track.title else track.title

/** The room around the text: in full screen the right edge leaves space for the button that leaves it, so the icons at the end of the lines stay tappable. */
private fun lyricsPadding(immersive: Boolean, top: androidx.compose.ui.unit.Dp) =
    PaddingValues(start = 24.dp, end = if (immersive) 64.dp else 24.dp, top = top, bottom = 24.dp)


/** A song without lyrics that has notes: what is known about it, from Genius. */
@Composable
private fun NotesOnlyPage(hint: String, notes: List<SongNote>) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        var original by rememberSaveable { mutableStateOf(false) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.feature_detail_notes_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            OriginalToggle(notes, original) { original = it }
        }
        NotesList(notes.sortedByDescending { it.description }, general = true, onNoteClick = null, original = original)
    }
}

/** The notes of a song or of a line, from Genius: the words they comment on, the note, a mark when the artist wrote it. [onNoteClick] jumps to the line of a note. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun NotesSheet(notes: List<SongNote>, general: Boolean, onDismiss: () -> Unit, onNoteClick: ((SongNote) -> Unit)? = null, translator: Boolean = false) {
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Every sheet opens in Italian; the small button next to the title shows the notes as Genius has them, for this sheet only.
            var original by remember { mutableStateOf(false) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(if (translator) Res.string.feature_detail_translator_notes_title else Res.string.feature_detail_notes_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                OriginalToggle(notes, original) { original = it }
            }
            NotesList(notes, general, onNoteClick, original, source = !translator)
        }
    }
}

@Composable
private fun NotesList(notes: List<SongNote>, general: Boolean, onNoteClick: ((SongNote) -> Unit)?, original: Boolean, source: Boolean = true) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        notes.forEach { note ->
            Column(
                Modifier.fillMaxWidth().then(if (onNoteClick != null && note.fragment.isNotBlank()) Modifier.clickable { onNoteClick(note) } else Modifier),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (note.fragment.isNotBlank()) {
                    Text("“" + note.fragment.trim().replace("\n ", "\n") + "”", style = MaterialTheme.typography.bodyMedium.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic), color = MaterialTheme.colorScheme.primary)
                } else if (note.source != null) {
                    Text(note.source.orEmpty(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                } else if (note.description) {
                    Text(stringResource(Res.string.feature_detail_notes_about), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                } else if (general) {
                    Text(stringResource(Res.string.feature_detail_notes_general), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(if (original) note.text else note.textIt ?: note.text, style = MaterialTheme.typography.bodyMedium)
                if (note.verified) Text(stringResource(Res.string.feature_detail_notes_verified), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
            }
        }
        if (source && notes.any { it.source == null }) Text(stringResource(Res.string.feature_detail_notes_source), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}


/** The button "Originale" / "Italiano" of a sheet of notes: only when some note of it is translated. */
@Composable
private fun OriginalToggle(notes: List<SongNote>, original: Boolean, onChange: (Boolean) -> Unit) {
    if (notes.none { it.textIt != null }) return
    TextButton(onClick = { onChange(!original) }) {
        Text(stringResource(if (original) Res.string.feature_detail_notes_show_italian else Res.string.feature_detail_notes_show_original), style = MaterialTheme.typography.labelMedium)
    }
}

/** The description of the song (Genius' "About"): three lines, a tap shows all of it; in Italian when translated, the button shows the original. */
@Composable
private fun AboutCard(note: SongNote, key: String) {
    var open by androidx.compose.runtime.saveable.rememberSaveable(key) { mutableStateOf(false) }
    var original by androidx.compose.runtime.saveable.rememberSaveable(key, "original") { mutableStateOf(false) }
    val text = if (original) note.text else note.textIt ?: note.text
    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp).clickable { open = !open },
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(Res.string.feature_detail_notes_about), style = MaterialTheme.typography.labelLarge)
            Text(text, style = MaterialTheme.typography.bodyMedium, maxLines = if (open) Int.MAX_VALUE else 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(if (open) Res.string.feature_detail_notes_about_less else Res.string.feature_detail_notes_about_more), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                if (note.textIt != null) {
                    TextButton(onClick = { original = !original }) {
                        Text(stringResource(if (original) Res.string.feature_detail_notes_show_italian else Res.string.feature_detail_notes_show_original))
                    }
                }
            }
        }
    }
}
