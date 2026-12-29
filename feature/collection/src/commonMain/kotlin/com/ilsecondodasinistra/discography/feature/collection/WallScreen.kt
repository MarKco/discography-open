package com.ilsecondodasinistra.discography.feature.collection

import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wall_title
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wall_back
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wall_share
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wall_copy
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wall_copied
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wall_poster
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wall_reading
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_wall_tile
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.feature_collection_count
import com.ilsecondodasinistra.discography.feature.collection.generated.resources.Res
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.LocalPlatformContext
import com.ilsecondodasinistra.discography.core.model.CoverWall
import com.ilsecondodasinistra.discography.core.model.RecordSummary
import com.ilsecondodasinistra.discography.core.ui.CatalogImage
import com.ilsecondodasinistra.discography.core.ui.ImmersiveSystemBars
import com.ilsecondodasinistra.discography.core.ui.WallTile
import com.ilsecondodasinistra.discography.core.ui.paintWall
import com.ilsecondodasinistra.discography.core.ui.rememberImageSharer
import com.ilsecondodasinistra.discography.core.ui.rememberMessageShower
import com.ilsecondodasinistra.discography.core.ui.rememberToneMeasuring
import com.ilsecondodasinistra.discography.core.ui.toPngBytes
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The painted wall, which is also the poster: as big as phones can share without trouble. */
private const val MAX_SIDE = 3_600
private const val MAX_PIXELS = 7_000_000f

/** The thumbnails are this wide: a bigger tile would only be blurred. */
private const val MAX_TILE = 240

/** At the closest zoom a cover takes this share of the shorter side. */
private const val CLOSEST = 0.6f

/** A cover smaller than this can't be aimed at. */
private val FINGERTIP = 36.dp

private val WALL = Color(0xFF0E0D10)

/** Every cover on one wall, by colour. Pinch, drag and tap to look closer; from near a tap opens the record; the whole wall can be shared as a picture. */
@Composable
internal fun WallScreen(viewModel: WallViewModel, onBack: () -> Unit, onRecordClick: (String) -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val progress = rememberToneMeasuring(state.untoned, viewModel::onTonesMeasured)
    // The whole screen for the covers (and the clock would be dark on dark with a light theme).
    ImmersiveSystemBars(true)
    val scope = rememberCoroutineScope()
    val sharer = rememberImageSharer()
    val message = rememberMessageShower()
    val copied = stringResource(Res.string.feature_collection_wall_copied)
    val posterText = stringResource(Res.string.feature_collection_wall_poster)
    val count = pluralStringResource(Res.plurals.feature_collection_count, state.records.size, state.records.size)
    val measurer = rememberTextMeasurer()
    val display = MaterialTheme.typography.displaySmall
    // The picture once every cover is on it: before that there is nothing whole to share.
    var painted by remember { mutableStateOf<ImageBitmap?>(null) }
    var sharing by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Column(Modifier.fillMaxSize().background(WALL).windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.feature_collection_wall_back)) }
                Text(stringResource(Res.string.feature_collection_wall_title), style = MaterialTheme.typography.titleLarge)
                if (!state.loading) Text(count, Modifier.padding(start = 10.dp), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
                Spacer(Modifier.weight(1f))
                IconButton(
                    enabled = painted != null && !sharing,
                    onClick = {
                        val wall = painted ?: return@IconButton
                        sharing = true
                        scope.launch {
                            val png = withContext(Dispatchers.Default) { poster(wall, "$posterText  ·  $count", measurer, display).toPngBytes() }
                            sharer.share(png, "muro.png", posterText)
                            if (sharer.copiesToClipboard) message(copied)
                            sharing = false
                        }
                    },
                ) {
                    if (sharing) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    else Icon(
                        Icons.Rounded.IosShare,
                        stringResource(if (sharer.copiesToClipboard) Res.string.feature_collection_wall_copy else Res.string.feature_collection_wall_share),
                        tint = if (painted != null) Color.White else Color.White.copy(alpha = 0.35f),
                    )
                }
            }
            when {
                state.loading -> Unit
                // One wait instead of a wall that changes places while it is looked at.
                progress != null -> Column(Modifier.fillMaxSize().padding(48.dp), verticalArrangement = Arrangement.Center) {
                    Text(stringResource(Res.string.feature_collection_wall_reading), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(16.dp))
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                }
                else -> Wall(state, onPainted = { painted = it }, onRecordClick)
            }
        }
    }
}

@Composable
private fun Wall(state: WallUiState, onPainted: (ImageBitmap?) -> Unit, onRecordClick: (String) -> Unit) {
    val context = LocalPlatformContext.current
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val wall = remember(state.records, state.tones, width, height) {
            CoverWall.of(state.records, width / height) { record -> record.cover?.let { state.tones[it.thumbPath] } }
        }
        if (wall.tiles.isEmpty()) return@BoxWithConstraints
        val pixels = remember(wall) {
            minOf(MAX_SIDE / maxOf(wall.columns, wall.rows), sqrt(MAX_PIXELS / (wall.columns * wall.rows)).toInt(), MAX_TILE).coerceAtLeast(8)
        }
        val picture = remember(wall) { ImageBitmap(wall.columns * pixels, wall.rows * pixels) }
        // Read while drawing: the bitmap is painted in place and nothing else would tell that it changed.
        var strokes by remember(wall) { mutableIntStateOf(0) }
        LaunchedEffect(wall) {
            onPainted(null)
            paintWall(context, picture, wall.tiles.map { WallTile(it.item.cover?.thumbPath, it.column * pixels, it.row * pixels) }, pixels) { strokes++ }
            onPainted(picture)
        }

        // Size of a tile when the whole wall fits.
        val fit = minOf(width / wall.columns, height / wall.rows)
        val maxZoom = (minOf(width, height) * CLOSEST / fit).coerceAtLeast(1f)
        // Saved, so coming back from a record finds the same corner of the wall. The offset is that of the wall's middle from the screen's, in pixels.
        var zoom by rememberSaveable { mutableFloatStateOf(1f) }
        var panX by rememberSaveable { mutableFloatStateOf(0f) }
        var panY by rememberSaveable { mutableFloatStateOf(0f) }
        fun move(centroid: Offset, pan: Offset, by: Float) {
            val next = (zoom * by).coerceIn(1f, maxZoom)
            val real = next / zoom
            // What is under the fingers stays under them.
            val cx = centroid.x - width / 2
            val cy = centroid.y - height / 2
            val roomX = ((wall.columns * fit * next - width) / 2).coerceAtLeast(0f)
            val roomY = ((wall.rows * fit * next - height) / 2).coerceAtLeast(0f)
            panX = (cx - (cx - panX) * real + pan.x).coerceIn(-roomX, roomX)
            panY = (cy - (cy - panY) * real + pan.y).coerceIn(-roomY, roomY)
            zoom = next
        }
        val scope = rememberCoroutineScope()
        // Zooms to [target] around [at], in a moment: a jump would lose the place.
        fun glide(at: Offset, target: Float) {
            scope.launch { animate(zoom, target.coerceIn(1f, maxZoom), animationSpec = tween(300)) { value, _ -> move(at, Offset.Zero, value / zoom) } }
        }
        val fingertip = with(LocalDensity.current) { FINGERTIP.toPx() }
        fun left() = width / 2 + panX - wall.columns * fit * zoom / 2
        fun top() = height / 2 + panY - wall.rows * fit * zoom / 2

        val description = stringResource(Res.string.feature_collection_wall_tile)
        Canvas(
            Modifier.fillMaxSize().semantics { contentDescription = description }
                .pointerInput(wall) { detectTransformGestures { centroid, pan, by, _ -> move(centroid, pan, by) } }
                .pointerInput(wall) {
                    detectTapGestures(
                        onDoubleTap = { glide(it, if (zoom > 1.01f) 1f else maxZoom / 2) },
                        onTap = { at ->
                            val tile = fit * zoom
                            // From afar a cover is smaller than a fingertip: the tap would open one at random, so it goes closer instead.
                            if (tile < fingertip && zoom < maxZoom) {
                                glide(at, maxZoom / 2)
                                return@detectTapGestures
                            }
                            val column = kotlin.math.floor((at.x - left()) / tile).toInt()
                            val row = kotlin.math.floor((at.y - top()) / tile).toInt()
                            wall.at(column, row)?.let { onRecordClick(it.key) }
                        },
                    )
                }
                // The wheel of a mouse zooms, on the desktop.
                .pointerInput(wall) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type != PointerEventType.Scroll) continue
                            val change = event.changes.first()
                            move(change.position, Offset.Zero, if (change.scrollDelta.y < 0) 1.15f else 1 / 1.15f)
                            change.consume()
                        }
                    }
                },
        ) {
            strokes
            drawImage(
                picture, dstOffset = IntOffset(left().roundToInt(), top().roundToInt()),
                dstSize = IntSize((wall.columns * fit * zoom).roundToInt(), (wall.rows * fit * zoom).roundToInt()), filterQuality = FilterQuality.Medium,
            )
        }

        // Looked at closely, the covers in view are drawn again from their own files: the painted ones would be blurred.
        val near by remember(wall) {
            derivedStateOf {
                val tile = fit * zoom
                if (tile < pixels * 1.3f) emptyList() else {
                    val columns = ((-left() / tile).toInt()..((width - left()) / tile).toInt())
                    val rows = ((-top() / tile).toInt()..((height - top()) / tile).toInt())
                    rows.flatMap { row -> columns.mapNotNull { column -> wall.at(column, row)?.let { CoverWall.Tile(it, column, row) } } }
                }
            }
        }
        val density = LocalDensity.current
        near.forEach { tile -> key(tile.item.key) { NearCover(tile, { fit * zoom }, ::left, ::top, density) } }
    }
}

@Composable
private fun NearCover(tile: CoverWall.Tile<RecordSummary>, side: () -> Float, left: () -> Float, top: () -> Float, density: Density) {
    val size = with(density) { side().toDp() }
    CatalogImage(
        // The full cover only when the thumbnail would not be enough.
        if (side() > MAX_TILE * 1.2f) tile.item.cover?.path else tile.item.cover?.thumbPath,
        null,
        Modifier.offset { IntOffset((left() + tile.column * side()).roundToInt(), (top() + tile.row * side()).roundToInt()) }.size(size),
        placeholderPath = tile.item.cover?.thumbPath,
        crossfade = false,
    )
}

/** The wall with a line under it that says what it is. */
private fun poster(wall: ImageBitmap, caption: String, measurer: TextMeasurer, style: TextStyle): ImageBitmap {
    val margin = (minOf(wall.width, wall.height) * 0.03f).roundToInt()
    val band = (minOf(wall.width, wall.height) * 0.09f).roundToInt()
    val result = ImageBitmap(wall.width + margin * 2, wall.height + margin + band)
    val size = Size(result.width.toFloat(), result.height.toFloat())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(result), size) {
        drawRect(WALL)
        drawImage(wall, Offset(margin.toFloat(), margin.toFloat()))
        val text = measurer.measure(caption, style.copy(fontSize = (band * 0.38f).sp, lineHeight = (band * 0.5f).sp, color = Color(0xFFF1E7D0)), density = Density(1f))
        drawText(text, topLeft = Offset((size.width - text.size.width) / 2, wall.height + margin + (band - text.size.height) / 2f))
    }
    return result
}
