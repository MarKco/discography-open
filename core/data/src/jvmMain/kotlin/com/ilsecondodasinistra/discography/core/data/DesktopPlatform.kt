package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.data.sync.SyncFolder
import com.ilsecondodasinistra.discography.core.data.sync.SyncFolderFile
import com.ilsecondodasinistra.discography.core.data.sync.SyncFolderUnavailableException
import com.ilsecondodasinistra.discography.core.data.sync.SyncChange
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The catalog from a folder on disk, same layout as the Android assets (`catalog.json`, `version.txt`, `images/…`). */
internal class FolderCatalog(private val folder: File) : CatalogAssets {
    override suspend fun version(): String? = withContext(Dispatchers.IO) {
        File(folder, "version.txt").takeIf { it.isFile }?.readText()?.trim()
    }

    override suspend fun catalogJson(): String = withContext(Dispatchers.IO) { File(folder, "catalog.json").readText() }

    override suspend fun lyricsReleaseIds(): List<Long> = withContext(Dispatchers.IO) {
        File(folder, "lyrics/index.txt").takeIf { it.isFile }?.readLines()?.mapNotNull { it.trim().toLongOrNull() }.orEmpty()
    }

    override suspend fun translationReleaseIds(): List<Long> = withContext(Dispatchers.IO) {
        File(folder, "translations").listFiles().orEmpty().mapNotNull { it.name.removeSuffix(".json").toLongOrNull() }
    }

    override suspend fun notesJson(releaseId: Long): String? = withContext(Dispatchers.IO) {
        File(folder, "notes/$releaseId.json").takeIf { it.isFile }?.readText()
    }

    override suspend fun notesItJson(releaseId: Long): String? = withContext(Dispatchers.IO) {
        File(folder, "notes-it/$releaseId.json").takeIf { it.isFile }?.readText()
    }

    override suspend fun bookNotesJson(releaseId: Long): String? = withContext(Dispatchers.IO) {
        File(folder, "book-notes/$releaseId.json").takeIf { it.isFile }?.readText()
    }

    override suspend fun lyricsJson(releaseId: Long): String? = withContext(Dispatchers.IO) {
        File(folder, "lyrics/$releaseId.json").takeIf { it.isFile }?.readText()
    }

    override suspend fun booksJson(): String? = withContext(Dispatchers.IO) {
        File(folder, "books/books.json").takeIf { it.isFile }?.readText()
    }

    override suspend fun translationJson(releaseId: Long): String? = withContext(Dispatchers.IO) {
        File(folder, "translations/$releaseId.json").takeIf { it.isFile }?.readText()
    }
}

/**
 * The sync folder as a plain directory (Syncthing or any other mirror). Only the files this app writes are touched. A write goes to a
 * temporary file that replaces the real one, so another device never reads half of it.
 */
internal class DirectorySyncFolder(private val directory: File) : SyncFolder {
    override suspend fun list(): List<SyncFolderFile> = withContext(Dispatchers.IO) {
        val files = directory.listFiles() ?: throw SyncFolderUnavailableException("The folder can't be read")
        files.filter { it.isFile && !it.name.startsWith(".") }.map { SyncFolderFile(it.name, it.length(), it.lastModified()) }
    }

    override suspend fun read(name: String): String? = withContext(Dispatchers.IO) {
        File(directory, name).takeIf { it.isFile }?.readText()
    }

    override suspend fun write(name: String, text: String) = withContext(Dispatchers.IO) {
        if (!directory.isDirectory) throw SyncFolderUnavailableException("The folder is gone")
        val temp = File(directory, ".$name.tmp")
        temp.writeText(text)
        Files.move(temp.toPath(), File(directory, name).toPath(), StandardCopyOption.REPLACE_EXISTING)
        Unit
    }

    override suspend fun rename(name: String, newName: String) = withContext(Dispatchers.IO) {
        val target = File(directory, newName)
        if (target.exists()) File(directory, name).delete() else Files.move(File(directory, name).toPath(), target.toPath())
        Unit
    }

    override suspend fun delete(name: String) = withContext(Dispatchers.IO) {
        File(directory, name).delete()
        Unit
    }
}

internal class DirectoryFolderOpener : SyncFolderOpener {
    override fun open(location: String): SyncFolder = DirectorySyncFolder(File(location))
}

internal class FixedDeviceName(private val name: String) : DeviceModel {
    override fun name(): String = name
}

/** No notifications on the desktop (yet). */
internal object NoUpdateNotifier : UpdateNotifier {
    override fun syncChanges(changes: List<SyncChange>) = Unit
    override fun dataUpdated(update: DataUpdate) = Unit
    override fun pricesUpdated(changed: Int, collectionDeltaCents: Long) = Unit
    override fun syncError(folderUnavailable: Boolean) = Unit
    override fun syncConflicts(count: Int) = Unit
    override fun clearSyncConflicts() = Unit
}
