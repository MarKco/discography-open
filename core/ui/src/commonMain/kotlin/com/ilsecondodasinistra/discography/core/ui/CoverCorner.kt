package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import coil3.compose.LocalPlatformContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Brightness of the top-start corner of covers already measured, by image path (0 = black, 1 = white). */
private val corners = LruCache<String, Float>(400)

/** The share of the cover, from the top-start corner, that a label in the corner covers. */
private const val CORNER_WIDTH = 0.5f
private const val CORNER_HEIGHT = 0.2f

/**
 * How bright the top-start corner of the cover at [path] is (0 = black, 1 = white), to choose between light and dark text on a label over it;
 * null until the (small) image has been read. Measured once per cover and remembered.
 */
@Composable
fun rememberCornerBrightness(path: String?): Float? {
    val context = LocalPlatformContext.current
    var brightness by remember(path) { mutableStateOf(path?.let(corners::get)) }
    LaunchedEffect(path) {
        if (path == null || brightness != null) return@LaunchedEffect
        val request = ImageRequest.Builder(context)
            .data(catalogAssetUri(path))
            .memoryCacheKey("$path#corner")
            .size(96)
            .withoutHardwareBitmap()
            .build()
        val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult ?: return@LaunchedEffect
        brightness = withContext(Dispatchers.Default) {
            val image = result.image.toCoverPixels()
            val w = (image.width * CORNER_WIDTH).toInt().coerceAtLeast(1)
            val h = (image.height * CORNER_HEIGHT).toInt().coerceAtLeast(1)
            val pixels = IntArray(w * h) { i -> image.argb[(i / w) * image.width + i % w] }
            var sum = 0.0
            for (p in pixels) {
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                sum += (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
            }
            (sum / pixels.size).toFloat()
        }.also { corners.put(path, it) }
    }
    return brightness
}
