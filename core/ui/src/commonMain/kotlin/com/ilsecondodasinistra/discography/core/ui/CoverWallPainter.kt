package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import coil3.Image
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.ilsecondodasinistra.discography.core.model.CoverTone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/** Covers read at the same time; more would only fill the memory. */
private const val AT_ONCE = 16

/** Hundreds of covers go by: they must not push out of the memory cache the ones the lists are showing. */
private suspend fun loadCover(context: PlatformContext, path: String, side: Int): Image? = (
    SingletonImageLoader.get(context).execute(
        ImageRequest.Builder(context).data(catalogAssetUri(path)).size(side).memoryCachePolicy(CachePolicy.DISABLED).withoutHardwareBitmap().build(),
    ) as? SuccessResult
)?.image

/**
 * Measures the colour of the covers at [paths] (thumbnails) while this is on screen and hands them over all together, so a list sorted by them moves once.
 * Returns how far it is (0–1), null when there is nothing to do.
 */
@Composable
fun rememberToneMeasuring(paths: List<String>, onMeasured: (Map<String, CoverTone>) -> Unit): Float? {
    val context = LocalPlatformContext.current
    val done by rememberUpdatedState(onMeasured)
    var progress by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(paths) {
        if (paths.isEmpty()) {
            progress = null
            return@LaunchedEffect
        }
        progress = 0f
        val tones = HashMap<String, CoverTone>()
        paths.chunked(AT_ONCE).forEachIndexed { i, chunk ->
            val measured = withContext(Dispatchers.Default) {
                chunk.map { path -> async { loadCover(context, path, 48)?.toCoverPixels()?.let { path to CoverTone.measure(it.width, it.height, it.argb) } } }.awaitAll()
            }
            measured.forEach { pair -> pair?.second?.let { tones[pair.first] = it } }
            progress = ((i + 1) * AT_ONCE).toFloat() / paths.size
        }
        done(tones)
        progress = null
    }
    return progress
}

/** A cover to paint: the image at [path] in the square whose top left corner is [x], [y]. */
class WallTile(val path: String?, val x: Int, val y: Int)

/** Paints [tiles], [side] pixels wide, on [target]; [onPainted] runs after each handful, so the wall can be watched while it fills. */
suspend fun paintWall(context: PlatformContext, target: ImageBitmap, tiles: List<WallTile>, side: Int, onPainted: () -> Unit) = coroutineScope {
    val canvas = Canvas(target)
    val paint = Paint().apply { filterQuality = FilterQuality.Medium }
    tiles.chunked(AT_ONCE).forEach { chunk ->
        val images = chunk.map { tile -> async(Dispatchers.Default) { tile.path?.let { loadCover(context, it, side)?.toCoverBitmap() } } }.awaitAll()
        chunk.zip(images).forEach { (tile, image) ->
            if (image == null) return@forEach
            // Covers are not always square: the middle of them is.
            val crop = minOf(image.width, image.height)
            canvas.drawImageRect(
                image, IntOffset((image.width - crop) / 2, (image.height - crop) / 2), IntSize(crop, crop), IntOffset(tile.x, tile.y), IntSize(side, side), paint,
            )
        }
        onPainted()
    }
}
