package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import coil3.compose.LocalPlatformContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Accent colors extracted from a cover, already adapted to the current light/dark theme. */
@Immutable
data class CoverColors(
    val accent: Color,
    val onAccent: Color,
    val backdrop: Color,
)

/**
 * Palettes already extracted, by cover path: reopening a record (or scrolling back to a playing cover) starts with
 * its colors instead of loading the bitmap again and fading in from the theme color.
 */
private val palettes = LruCache<String, Swatches>(200)

@Composable
fun rememberCoverColors(path: String?): CoverColors {
    val context = LocalPlatformContext.current
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val fallback = CoverColors(scheme.primary, scheme.onPrimary, scheme.surfaceContainer)
    var palette by remember(path) { mutableStateOf(path?.let(palettes::get)) }
    LaunchedEffect(path) {
        if (path == null || palette != null) return@LaunchedEffect
        val request = ImageRequest.Builder(context)
            .data(catalogAssetUri(path))
            .memoryCacheKey("$path#palette")
            .size(160)
            .withoutHardwareBitmap()
            .build()
        val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult ?: return@LaunchedEffect
        palette = withContext(Dispatchers.Default) { result.image.toCoverPixels().swatches() }.also { palettes.put(path, it) }
    }
    val target = palette?.let { p ->
        val swatch = if (dark) {
            p.lightVibrant ?: p.vibrant ?: p.lightMuted ?: p.dominant
        } else {
            p.darkVibrant ?: p.vibrant ?: p.darkMuted ?: p.dominant
        }
        swatch?.let {
            val backdropSwatch = p.dominant ?: it
            val accent = Color(0xFF000000.toInt() or it)
            CoverColors(
                accent = accent,
                onAccent = if (accent.luminance() > 0.45f) Color(0xFF111111) else Color.White,
                backdrop = Color(0xFF000000.toInt() or backdropSwatch).copy(alpha = if (dark) 0.35f else 0.25f).compositeOver(scheme.background),
            )
        }
    } ?: fallback
    val spec = tween<Color>(durationMillis = 600)
    val accent by animateColorAsState(target.accent, spec, label = "accent")
    val onAccent by animateColorAsState(target.onAccent, spec, label = "onAccent")
    val backdrop by animateColorAsState(target.backdrop, spec, label = "backdrop")
    return CoverColors(accent, onAccent, backdrop)
}
