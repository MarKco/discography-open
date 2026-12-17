package com.ilsecondodasinistra.discography.feature.detail

import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.ilsecondodasinistra.discography.core.ui.LocalWishlist
import com.ilsecondodasinistra.discography.core.ui.ShareRecordButton
import com.ilsecondodasinistra.discography.core.ui.PathFromHereButton
import com.ilsecondodasinistra.discography.core.ui.LocalPathLinks
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_remove_title
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_remove_message_added
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_remove_message
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_remove_confirm
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_remove_cancel
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_remove
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_not_found
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_back
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.Res
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.designsystem.component.glass
import com.ilsecondodasinistra.discography.core.ui.LocalNowPlaying
import com.ilsecondodasinistra.discography.core.ui.NowPlayingFab
import com.ilsecondodasinistra.discography.core.ui.RecognizeFab
import com.ilsecondodasinistra.discography.core.ui.RecordDetailContent
import com.ilsecondodasinistra.discography.core.ui.rememberDiscBack
import com.ilsecondodasinistra.discography.core.ui.rememberDiscRetractor
import com.ilsecondodasinistra.discography.core.ui.rememberIsPlaying
import com.ilsecondodasinistra.discography.core.ui.SpotifyButton
import com.ilsecondodasinistra.discography.core.ui.WishlistButton
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay

@Composable
internal fun DetailScreen(
    covered: Boolean,
    viewModel: DetailViewModel,
    onBack: () -> Unit,
    onArtistClick: (Long) -> Unit,
    onRecordClick: (String) -> Unit,
    onSeparationClick: (Long) -> Unit,
    onImageClick: (Int) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haze = rememberHazeState()
    // Leaving pulls the disc back into the sleeve: with the system preview for back key and gesture, before it for the arrow.
    val discRetractor = rememberDiscRetractor()
    SideEffect { discRetractor.followExit = !covered }
    val back = rememberDiscBack(discRetractor, onBack)
    // The glass buttons don't blur while the record spins under them: the blur would be drawn again every frame.
    val playing = (state as? DetailUiState.Success)?.let { rememberIsPlaying(it.record.summary.releaseId) } ?: false
    Box(Modifier.fillMaxSize()) {
        (state as? DetailUiState.Success)?.let { success ->
            val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            RecordDetailContent(
                record = success.record,
                onArtistClick = onArtistClick,
                onRecordClick = onRecordClick,
                onSeparationClick = onSeparationClick,
                onImageClick = onImageClick,
                modifier = Modifier.hazeSource(haze),
                contentPadding = PaddingValues(top = top + 64.dp, bottom = bottom + 88.dp),
                discRetractor = discRetractor,
            )
            Row(
                Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpotifyButton(success.record.summary)
                // "Riconosci il disco" right of Spotify, left of "Metti su": the record it finds replaces the one playing.
                RecognizeFab(compact = true, currentReleaseId = success.record.summary.releaseId)
                NowPlayingFab(record = success.record.summary)
            }
        }
        if (state is DetailUiState.NotFound) RecordGone(Modifier.align(Alignment.Center))
        BackButton(back, Modifier.statusBarsPadding().padding(12.dp), haze, blur = !playing)
        val addedByUser by viewModel.addedByUser.collectAsStateWithLifecycle()
        if (state is DetailUiState.Success) {
            var confirm by rememberSaveable { mutableStateOf(false) }
            FilledTonalIconButton(
                onClick = { confirm = true },
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp).size(44.dp).clip(CircleShape).glass(haze, blur = !playing),
                colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Color.Transparent),
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(Res.string.feature_detail_remove))
            }
            // Left of the delete button: the bookmark, then the share button (which moves up when there is no bookmark).
            (state as? DetailUiState.Success)?.let { success ->
                val wishlistShown = LocalWishlist.current.enabled
                WishlistButton(
                    success.record.summary.releaseId,
                    Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 12.dp, end = 12.dp + 44.dp + 8.dp),
                    haze,
                )
                ShareRecordButton(
                    success.record.summary,
                    Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 12.dp, end = 12.dp + (44.dp + 8.dp) * (if (wishlistShown) 2 else 1)),
                    haze,
                )
                if (LocalPathLinks.current != null) {
                    PathFromHereButton(
                        success.record.summary.releaseId,
                        Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 12.dp, end = 12.dp + (44.dp + 8.dp) * (if (wishlistShown) 3 else 2)),
                        haze,
                    )
                }
            }
            if (confirm) {
                AlertDialog(
                    onDismissRequest = { confirm = false },
                    title = { Text(stringResource(Res.string.feature_detail_remove_title)) },
                    text = { Text(stringResource(if (addedByUser) Res.string.feature_detail_remove_message_added else Res.string.feature_detail_remove_message)) },
                    confirmButton = {
                        TextButton(onClick = {
                            confirm = false
                            onBack()
                            viewModel.remove()
                        }) { Text(stringResource(Res.string.feature_detail_remove_confirm)) }
                    },
                    dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(Res.string.feature_detail_remove_cancel)) } },
                )
            }
        }
    }
}

/**
 * The record isn't in the collection (any more): a widget, a quiz answer or a link pointing at one an update of the catalog took out. Shown after a pause: deleting
 * a record from this very screen also turns the state into NotFound while the screen is still sliding away.
 */
@Composable
private fun RecordGone(modifier: Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(500); visible = true }
    if (visible) {
        Text(
            stringResource(Res.string.feature_detail_not_found),
            modifier = modifier.padding(32.dp),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun BackButton(onBack: () -> Unit, modifier: Modifier, haze: dev.chrisbanes.haze.HazeState?, blur: Boolean = true) {
    FilledTonalIconButton(
        onClick = onBack,
        modifier = modifier.size(44.dp).clip(CircleShape).glass(haze, blur),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = if (haze != null) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.feature_detail_back))
    }
}
