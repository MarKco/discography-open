package com.ilsecondodasinistra.discography.core.data.discogs

import com.ilsecondodasinistra.discography.core.data.ImageTranscoder
import com.ilsecondodasinistra.discography.core.model.CatalogImages
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Downloads the images of a [FetchedRelease] and stores them as WebP under `filesDir/added/`,
 * with the same layout and sizes as the bundled catalog (full image q82, 240 px thumb q72).
 */
internal class AddedImageStore internal constructor(
    private val transcoder: ImageTranscoder,
    private val api: DiscogsApi,
) {
    /**
     * Returns [fetched] without the images that could not be downloaded (a cover-less record is fine).
     * With [retryable] a network problem or rate limit is thrown instead, so that the caller can try again
     * later rather than store the record without those images for good.
     */
    suspend fun download(fetched: FetchedRelease, retryable: Boolean = false): FetchedRelease = withContext(Dispatchers.IO) {
        suspend fun stored(path: String, thumb: String?): Boolean {
            val url = fetched.imageUrls[path] ?: return false
            val target = CatalogImages.addedFile(path) ?: return false
            return try {
                fetch(url, target, thumb?.let { CatalogImages.addedFile(it) })
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: DiscogsException) {
                if (retryable && e.reason in TRANSIENT) throw e
                false
            } catch (e: Exception) {
                false
            }
        }
        val images = fetched.record.images.filter { stored(it.path, it.thumbPath) }
        val artists = fetched.artists.map { a -> val path = a.imagePath; if (path != null && !stored(path, null)) a.copy(imagePath = null) else a }
        fetched.copy(record = fetched.record.copy(images = images), artists = artists)
    }

    /** Deletes the images of release [releaseId] (when no added copy needs them anymore). */
    suspend fun deleteRelease(releaseId: Long) = withContext(Dispatchers.IO) {
        CatalogImages.addedFile("${ReleaseFetcher.ADDED_RELEASE_IMAGES}/$releaseId")?.deleteRecursively()
        Unit
    }

    private suspend fun fetch(url: String, target: File, thumb: File?) {
        val temp = File.createTempFile("added-", ".jpg")
        try {
            api.download(url, temp)
            target.parentFile?.mkdirs()
            transcoder.toWebp(temp, target, thumb, THUMB_SIZE)
        } finally {
            temp.delete()
        }
    }

    private companion object {
        const val THUMB_SIZE = 240
        val TRANSIENT = setOf(DiscogsException.Reason.Network, DiscogsException.Reason.RateLimited)
    }
}
