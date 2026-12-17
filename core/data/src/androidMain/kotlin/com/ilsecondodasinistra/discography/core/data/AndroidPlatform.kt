package com.ilsecondodasinistra.discography.core.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import com.ilsecondodasinistra.discography.core.data.sync.SafSyncFolder
import com.ilsecondodasinistra.discography.core.data.sync.SyncFolder
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The catalog in the APK assets (`assets/catalog/…`). */
internal class AssetsCatalog constructor(private val context: Context) : CatalogAssets {
    override suspend fun version(): String? = withContext(Dispatchers.IO) {
        context.assets.open("catalog/version.txt").bufferedReader().use { it.readText().trim() }
    }

    override suspend fun catalogJson(): String = withContext(Dispatchers.IO) {
        context.assets.open("catalog/catalog.json").bufferedReader().use { it.readText() }
    }

    override suspend fun lyricsReleaseIds(): List<Long> = withContext(Dispatchers.IO) {
        try {
            context.assets.open("catalog/lyrics/index.txt").bufferedReader().use { r -> r.readLines().mapNotNull { it.trim().toLongOrNull() } }
        } catch (_: java.io.FileNotFoundException) {
            emptyList()
        }
    }

    override suspend fun translationReleaseIds(): List<Long> = withContext(Dispatchers.IO) {
        context.assets.list("catalog/translations").orEmpty().mapNotNull { it.removeSuffix(".json").toLongOrNull() }
    }

    override suspend fun notesJson(releaseId: Long): String? = withContext(Dispatchers.IO) {
        try {
            context.assets.open("catalog/notes/$releaseId.json").bufferedReader().use { it.readText() }
        } catch (_: java.io.FileNotFoundException) {
            null
        }
    }

    override suspend fun booksJson(): String? = withContext(Dispatchers.IO) {
        try {
            context.assets.open("catalog/books/books.json").bufferedReader().use { it.readText() }
        } catch (_: java.io.FileNotFoundException) {
            null
        }
    }

    override suspend fun translationJson(releaseId: Long): String? = withContext(Dispatchers.IO) {
        try {
            context.assets.open("catalog/translations/$releaseId.json").bufferedReader().use { it.readText() }
        } catch (_: java.io.FileNotFoundException) {
            null
        }
    }

    override suspend fun notesItJson(releaseId: Long): String? = withContext(Dispatchers.IO) {
        try {
            context.assets.open("catalog/notes-it/$releaseId.json").bufferedReader().use { it.readText() }
        } catch (_: java.io.FileNotFoundException) {
            null
        }
    }

    override suspend fun bookNotesJson(releaseId: Long): String? = withContext(Dispatchers.IO) {
        try {
            context.assets.open("catalog/book-notes/$releaseId.json").bufferedReader().use { it.readText() }
        } catch (_: java.io.FileNotFoundException) {
            null
        }
    }

    override suspend fun lyricsJson(releaseId: Long): String? = withContext(Dispatchers.IO) {
        try {
            context.assets.open("catalog/lyrics/$releaseId.json").bufferedReader().use { it.readText() }
        } catch (_: java.io.FileNotFoundException) {
            null
        }
    }
}

/** A folder picked with the system file picker (a SAF tree address). */
internal class SafFolderOpener constructor(private val context: Context) : SyncFolderOpener {
    override fun open(location: String): SyncFolder = SafSyncFolder(context, Uri.parse(location))
}

internal class AndroidDeviceModel constructor() : DeviceModel {
    override fun name(): String = Build.MODEL.orEmpty()
}

internal class BitmapImageTranscoder constructor() : ImageTranscoder {
    override fun toWebp(source: File, target: File, thumb: File?, thumbWidth: Int) {
        val bitmap = BitmapFactory.decodeFile(source.path) ?: error("undecodable image")
        target.outputStream().use { bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 82, it) }
        if (thumb != null) {
            val scale = thumbWidth.toFloat() / bitmap.width
            val small = if (scale < 1f) Bitmap.createScaledBitmap(bitmap, thumbWidth, (bitmap.height * scale).toInt().coerceAtLeast(1), true) else bitmap
            thumb.outputStream().use { small.compress(Bitmap.CompressFormat.WEBP_LOSSY, 72, it) }
        }
    }
}

/** WorkManager jobs ([AddedImagesWork], [ArtistOriginWork]). */
internal class WorkManagerBackgroundWork constructor(private val context: Context) : BackgroundWork {
    override fun enqueueAddedImages(replace: Boolean) = AddedImagesWork.enqueue(context, replace)
    override fun enqueueArtistOrigin(replace: Boolean) = ArtistOriginWork.enqueue(context, replace)
    override fun enqueueLastfm(manual: Boolean) = LastfmWork.enqueue(context, manual)
    override fun enqueueMoods(manual: Boolean) = MoodWork.enqueue(context, manual)
    override fun keepLastfmScheduled(enabled: Boolean) = LastfmWork.keepScheduled(context, enabled)
}
