package com.ilsecondodasinistra.discography.feature.random

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.ilsecondodasinistra.discography.core.ui.rememberScrollHide
import com.ilsecondodasinistra.discography.core.ui.LocalWishlist
import com.ilsecondodasinistra.discography.core.ui.ShareRecordButton
import com.ilsecondodasinistra.discography.feature.random.generated.resources.feature_random_title
import com.ilsecondodasinistra.discography.feature.random.generated.resources.feature_random_quiz
import com.ilsecondodasinistra.discography.feature.random.generated.resources.feature_random_progress
import com.ilsecondodasinistra.discography.feature.random.generated.resources.feature_random_next
import com.ilsecondodasinistra.discography.feature.random.generated.resources.Res
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.designsystem.component.LocalHazeState
import com.ilsecondodasinistra.discography.core.designsystem.component.VinylDisc
import com.ilsecondodasinistra.discography.core.designsystem.component.glass
import com.ilsecondodasinistra.discography.core.designsystem.theme.OverlineStyle
import com.ilsecondodasinistra.discography.core.ui.NowPlayingFab
import com.ilsecondodasinistra.discography.core.ui.RecognizeFab
import com.ilsecondodasinistra.discography.core.ui.SpotifyButton
import com.ilsecondodasinistra.discography.core.ui.WishlistButton
import com.ilsecondodasinistra.discography.core.ui.rememberIsPlaying
import com.ilsecondodasinistra.discography.core.ui.RecordDetailContent
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

@Composable
fun RandomScreen(
    viewModel: RandomViewModel,
    onArtistClick: (Long) -> Unit,
    onRecordClick: (String) -> Unit,
    onSeparationClick: (Long) -> Unit,
    onQuizClick: () -> Unit,
    onImageClick: (recordKey: String, index: Int) -> Unit,
    contentPadding: PaddingValues,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haze = LocalHazeState.current
    val scope = rememberCoroutineScope()
    val spin = remember { Animatable(0f) }
    val threshold = with(LocalDensity.current) { 96.dp.toPx() }
    val next: () -> Unit = {
        viewModel.next()
        scope.launch {
            spin.snapTo(0f)
            spin.animateTo(720f, tween(900, easing = FastOutSlowInEasing))
        }
    }

    // "Riconosci il disco" slips away while the page is scrolled down and peeks back when it is scrolled up (and with each new record).
    val fabHide = rememberScrollHide()
    LaunchedEffect(state.record?.summary?.key) { fabHide.show() }
    Box(Modifier.fillMaxSize().nestedScroll(fabHide.connection)) {
        AnimatedContent(
            targetState = state,
            contentKey = { it.record?.summary?.key },
            transitionSpec = {
                val forward = targetState.direction >= 0
                (slideInHorizontally(tween(450)) { if (forward) it else -it } + fadeIn()) togetherWith
                    (slideOutHorizontally(tween(450)) { if (forward) -it / 3 else it / 3 } + fadeOut() + scaleOut(targetScale = 0.92f))
            },
            label = "randomRecord",
            modifier = Modifier
                .fillMaxSize()
                .then(if (haze != null) Modifier.hazeSource(haze) else Modifier)
                .pointerInput(Unit) {
                    var total = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = {
                            when {
                                total < -threshold -> next()
                                total > threshold -> viewModel.previous()
                            }
                        },
                        onHorizontalDrag = { _, amount -> total += amount },
                    )
                },
        ) { current ->
            val record = current.record ?: return@AnimatedContent
            val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            RecordDetailContent(
                record = record,
                onArtistClick = onArtistClick,
                onRecordClick = onRecordClick,
                onSeparationClick = onSeparationClick,
                onImageClick = { onImageClick(record.summary.key, it) },
                contentPadding = PaddingValues(top = top + 56.dp, bottom = contentPadding.calculateBottomPadding() + 140.dp),
                coverSharedKey = null,
            )
        }
        if (state.total > 0) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                modifier = Modifier.statusBarsPadding().padding(12.dp).align(Alignment.TopCenter),
            ) {
                // No blur over the record on the turntable: its spinning disc would make the blur be drawn again every frame.
                val playing = state.record?.let { rememberIsPlaying(it.summary.releaseId) } ?: false
                Row(
                    Modifier.glass(blur = !playing).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(Res.string.feature_random_title).uppercase(), style = OverlineStyle)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(Res.string.feature_random_progress, state.position, state.total),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        FilledTonalIconButton(
            onClick = onQuizClick,
            modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp).size(44.dp),
        ) {
            Icon(Icons.Rounded.Quiz, stringResource(Res.string.feature_random_quiz))
        }
        state.record?.let { record ->
            WishlistButton(record.summary.releaseId, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp))
            ShareRecordButton(record.summary, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 12.dp, end = 12.dp + (44.dp + 8.dp) * (if (LocalWishlist.current.enabled) 1 else 0)))
            Column(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = contentPadding.calculateBottomPadding() + 88.dp, end = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RecognizeFab(compact = true, visible = fabHide.visible, currentReleaseId = record.summary.releaseId)
                SpotifyButton(record.summary)
                NowPlayingFab(record = record.summary, compact = true)
            }
        }
        ExtendedFloatingActionButton(
            onClick = next,
            icon = { VinylDisc(Modifier.size(28.dp), rotationDegrees = { spin.value }) },
            text = { Text(stringResource(Res.string.feature_random_next)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = contentPadding.calculateBottomPadding() + 16.dp, end = 16.dp),
        )
    }
}
