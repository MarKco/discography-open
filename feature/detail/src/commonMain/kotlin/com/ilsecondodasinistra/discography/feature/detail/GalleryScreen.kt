package com.ilsecondodasinistra.discography.feature.detail

import com.ilsecondodasinistra.discography.feature.detail.generated.resources.feature_detail_image_position
import com.ilsecondodasinistra.discography.feature.detail.generated.resources.Res
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ilsecondodasinistra.discography.core.ui.CatalogImage
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch
import net.engawapg.lib.zoomable.rememberZoomState
import net.engawapg.lib.zoomable.zoomable

/** Full screen, zoomable gallery of all the images of a record. */
@Composable
internal fun GalleryScreen(
    viewModel: DetailViewModel,
    initialIndex: Int,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val record = (state as? DetailUiState.Success)?.record
    // A keyboard (the desktop app): the arrows turn the pages. The box takes the focus when it opens.
    val focus = remember { FocusRequester() }
    var turn by remember { mutableStateOf<((Int) -> Unit)?>(null) }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .focusRequester(focus)
            .onPreviewKeyEvent { event ->
                val by = when (event.key) {
                    Key.DirectionRight, Key.PageDown -> 1
                    Key.DirectionLeft, Key.PageUp -> -1
                    else -> return@onPreviewKeyEvent false
                }
                if (event.type == KeyEventType.KeyDown) turn?.invoke(by)
                turn != null
            }
            .focusable(),
    ) {
        if (record != null && record.images.isNotEmpty()) {
            val images = record.images
            val pager = rememberPagerState(initialPage = initialIndex.coerceIn(images.indices)) { images.size }
            val scope = rememberCoroutineScope()
            val currentPager by rememberUpdatedState(pager)
            SideEffect {
                turn = { by ->
                    val target = (currentPager.targetPage + by).coerceIn(0, images.lastIndex)
                    scope.launch { currentPager.animateScrollToPage(target) }
                }
            }
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize(),
                key = { images[it].path },
                beyondViewportPageCount = 1,
            ) { page ->
                val offset = (pager.currentPage - page + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                val zoom = rememberZoomState(maxScale = 6f)
                // Leaving a page resets its zoom, so coming back shows the whole image.
                LaunchedEffect(pager.settledPage) { if (pager.settledPage != page) zoom.reset() }
                CatalogImage(
                    path = images[page].path,
                    placeholderPath = images[page].thumbPath,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val scale = lerp(1f, 0.88f, offset)
                            scaleX = scale
                            scaleY = scale
                            alpha = lerp(1f, 0.4f, offset)
                        }
                        .zoomable(zoom),
                )
            }
            Text(
                stringResource(Res.string.feature_detail_image_position, pager.currentPage + 1, images.size),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 22.dp),
            )
            val strip = rememberLazyListState()
            LaunchedEffect(pager.currentPage) { strip.animateScrollToItem((pager.currentPage - 2).coerceAtLeast(0)) }
            Surface(
                color = Color.Black.copy(alpha = 0.45f),
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            ) {
                LazyRow(
                    state = strip,
                    modifier = Modifier.navigationBarsPadding().padding(vertical = 12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(images, key = { _, image -> image.path }) { index, image ->
                        val selected = index == pager.currentPage
                        val alpha by animateFloatAsState(if (selected) 1f else 0.5f, label = "thumbAlpha")
                        CatalogImage(
                            path = image.thumbPath,
                            contentDescription = null,
                            modifier = Modifier
                                .height(56.dp)
                                .aspectRatio(image.aspectRatio.coerceIn(0.5f, 2f))
                                .graphicsLayer { this.alpha = alpha }
                                .clip(RoundedCornerShape(8.dp))
                                .then(if (selected) Modifier.border(2.dp, Color.White, RoundedCornerShape(8.dp)) else Modifier)
                                .clickable { scope.launch { pager.animateScrollToPage(index) } },
                        )
                    }
                }
            }
        }
        BackButton(onBack, Modifier.statusBarsPadding().padding(12.dp), haze = null)
    }
}
