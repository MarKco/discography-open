package com.ilsecondodasinistra.discography.feature.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.designsystem.component.VinylDisc
import com.ilsecondodasinistra.discography.core.ui.CatalogImage
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.Res
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_back
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_search_clear
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_search_empty
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_search_help
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_search_hint
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_search_preparing
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_lyrics_search_title
import org.jetbrains.compose.resources.stringResource

/** Search of a phrase in the lyrics of the whole collection, answered while typing; a tap on a result opens the song at the line found, a tap on the cover the record. */
@Composable
internal fun LyricsSearchScreen(
    viewModel: LyricsSearchViewModel,
    onBack: () -> Unit,
    onRecordClick: (String) -> Unit,
    onOpen: (recordKey: String, position: String, line: Int) -> Unit,
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    // Keyboard open at once when the page starts empty (it comes from a chip meant for typing).
    LaunchedEffect(Unit) { if (ui.query.isEmpty()) runCatching { focusRequester.requestFocus() } }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.feature_detail_back)) }
                Text(stringResource(Res.string.feature_detail_lyrics_search_title), style = MaterialTheme.typography.titleLarge)
            }
            // Same look as the search of the home: a rounded, filled field without underline.
            TextField(
                value = ui.query,
                onValueChange = viewModel::setQuery,
                singleLine = true,
                placeholder = { Text(stringResource(Res.string.feature_detail_lyrics_search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (ui.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setQuery("") }) {
                            Icon(Icons.Rounded.Close, stringResource(Res.string.feature_detail_lyrics_search_clear))
                        }
                    }
                },
                shape = RoundedCornerShape(26.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { focus.clearFocus() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(52.dp).focusRequester(focusRequester),
            )
            // Feedback from the first letter: the bar is there as soon as a search is due, also while the first one builds the index.
            Box(Modifier.fillMaxWidth().height(3.dp).padding(horizontal = 24.dp)) {
                if (ui.searching || (ui.preparing && ui.query.isNotEmpty())) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            val long = ui.query.trim().length >= 3
            when {
                !long -> Hint(stringResource(if (ui.preparing) Res.string.feature_detail_lyrics_search_preparing else Res.string.feature_detail_lyrics_search_help))
                ui.results.isNotEmpty() -> LazyColumn(Modifier.fillMaxSize().navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(ui.results, key = { "${it.record.releaseId}|${it.position}" }) { r -> ResultRow(r, onRecordClick, onOpen) }
                }
                ui.searching || ui.preparing -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 40.dp)) {
                        // The record of the app, spinning at 33⅓ rpm while the lyrics are read (it starts and stops like a turntable).
                        VinylDisc(Modifier.size(96.dp), spinning = true)
                        if (ui.preparing) Hint(stringResource(Res.string.feature_detail_lyrics_search_preparing))
                    }
                }
                else -> Hint(stringResource(Res.string.feature_detail_lyrics_search_empty))
            }
        }
    }
}

/** The song first (title, then "artist – record · position"), the verse found under it with the one after. The cover opens the record, the rest the song. */
@Composable
private fun ResultRow(r: LyricsResult, onRecordClick: (String) -> Unit, onOpen: (String, String, Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onOpen(r.record.key, r.position, r.lineIndex) }.padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        CatalogImage(r.record.cover?.thumbPath, null, Modifier.size(52.dp).clip(RoundedCornerShape(6.dp)).clickable { onRecordClick(r.record.key) })
        Column(Modifier.weight(1f)) {
            Text(r.trackTitle.ifBlank { r.position }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${r.record.artist} – ${r.record.title}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(r.line, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
            r.nextLine?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp))
}
