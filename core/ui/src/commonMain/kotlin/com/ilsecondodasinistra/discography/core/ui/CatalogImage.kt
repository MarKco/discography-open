package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.LocalPlatformContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.ilsecondodasinistra.discography.core.designsystem.component.VinylDisc
import com.ilsecondodasinistra.discography.core.model.CatalogImages
import com.ilsecondodasinistra.discography.core.model.RecordImage

/**
 * Images are bundled with the app (`catalog/<path>` inside the Android assets, or in the catalog folder on the desktop), except those of
 * added releases, which are files in the app's own folder.
 */
fun catalogAssetUri(path: String): String =
    // The cover of an album only streamed is an address on the web (Last.fm), loaded when it is shown and kept in Coil's disk cache.
    if (path.startsWith("https://")) path else (CatalogImages.addedFile(path) ?: CatalogImages.bundledFile(path))?.let { "file://${it.absolutePath}" } ?: "file:///android_asset/catalog/$path"

@Composable
fun CatalogImage(
    path: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholderPath: String? = null,
    crossfade: Boolean = true,
) {
    if (path == null) {
        CoverPlaceholder(modifier)
        return
    }
    val context = LocalPlatformContext.current
    val request = remember(path, placeholderPath) {
        ImageRequest.Builder(context)
            .data(catalogAssetUri(path))
            .memoryCacheKey(path)
            .placeholderMemoryCacheKey(placeholderPath?.let(MemoryCache::Key))
            .crossfade(crossfade)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
    )
}

/** Cover of a record, or a vinyl when Discogs has no image. */
@Composable
fun RecordCover(
    cover: RecordImage?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    thumbnail: Boolean = false,
) {
    CatalogImage(
        path = if (thumbnail) cover?.thumbPath else cover?.path,
        placeholderPath = if (thumbnail) null else cover?.thumbPath,
        contentDescription = contentDescription,
        // While the image loads (fast scrolling) a cover is a plain tile, not a hole showing the page through its shadow.
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
    )
}

@Composable
fun CoverPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        VinylDisc(Modifier.fillMaxSize().padding(12.dp))
    }
}
