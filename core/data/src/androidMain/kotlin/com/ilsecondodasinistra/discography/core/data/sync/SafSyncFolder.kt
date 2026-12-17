package com.ilsecondodasinistra.discography.core.data.sync

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.FileNotFoundException
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A folder picked with the system file picker (`OpenDocumentTree`; the permission is persistent), shared with the other devices by
 * Syncthing or anything else that mirrors a folder. Only the files this app writes are touched, never the rest of the folder.
 *
 * Reads and writes are blocking `ContentResolver` calls: all on `Dispatchers.IO`. A write is not atomic (`"wt"`): a reader that sees a
 * half-written file discards it and tries again later (see [SyncFile.decode]).
 */
internal class SafSyncFolder(context: Context, private val tree: Uri) : SyncFolder {
    private val resolver = context.contentResolver
    private val rootId = DocumentsContract.getTreeDocumentId(tree)
    private val rootUri = DocumentsContract.buildDocumentUriUsingTree(tree, rootId)
    private val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, rootId)

    /** Document ids of the files seen by the last [list], by name. */
    private var ids = emptyMap<String, String>()

    override suspend fun list(): List<SyncFolderFile> = withContext(Dispatchers.IO) {
        val found = ArrayList<SyncFolderFile>()
        val byName = HashMap<String, String>()
        try {
            val cursor = resolver.query(childrenUri, COLUMNS, null, null, null)
                ?: throw SyncFolderUnavailableException("The folder can't be read")
            cursor.use {
                while (it.moveToNext()) {
                    if (it.getString(3) == DocumentsContract.Document.MIME_TYPE_DIR) continue
                    val name = it.getString(1) ?: continue
                    byName[name] = it.getString(0)
                    found += SyncFolderFile(name, if (it.isNull(2)) 0 else it.getLong(2), if (it.isNull(4)) 0 else it.getLong(4))
                }
            }
        } catch (e: SecurityException) {
            throw SyncFolderUnavailableException("The permission on the folder was revoked", e)
        } catch (e: IllegalArgumentException) {
            throw SyncFolderUnavailableException("The folder is gone", e)
        }
        ids = byName
        found
    }

    override suspend fun read(name: String): String? = withContext(Dispatchers.IO) {
        // A name that was never listed (a fresh instance): list once before saying it isn't there.
        val id = ids[name] ?: run { list(); ids[name] } ?: return@withContext null
        try {
            resolver.openInputStream(DocumentsContract.buildDocumentUriUsingTree(tree, id))?.bufferedReader()?.use { it.readText() }
        } catch (e: FileNotFoundException) {
            // Gone since the listing (Syncthing replaced it): the next round sees the new one.
            null
        } catch (e: SecurityException) {
            throw SyncFolderUnavailableException("The permission on the folder was revoked", e)
        }
    }

    override suspend fun write(name: String, text: String) = withContext(Dispatchers.IO) {
        try {
            val uri = ids[name]?.let { DocumentsContract.buildDocumentUriUsingTree(tree, it) }
                // An explicit MIME type: a generic one makes some providers add `.bin` to the name.
                ?: DocumentsContract.createDocument(resolver, rootUri, "application/json", name)
                ?: throw IOException("Can't create $name")
            val out = resolver.openOutputStream(uri, "wt") ?: throw IOException("Can't write $name")
            out.bufferedWriter().use { it.write(text) }
        } catch (e: SecurityException) {
            throw SyncFolderUnavailableException("The permission on the folder was revoked", e)
        }
        Unit
    }

    override suspend fun rename(name: String, newName: String) = withContext(Dispatchers.IO) {
        val id = ids[name] ?: return@withContext
        try {
            DocumentsContract.renameDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(tree, id), newName)
                ?: throw IOException("Can't rename $name")
        } catch (e: SecurityException) {
            throw SyncFolderUnavailableException("The permission on the folder was revoked", e)
        }
        Unit
    }

    override suspend fun delete(name: String) = withContext(Dispatchers.IO) {
        val id = ids[name] ?: return@withContext
        try {
            DocumentsContract.deleteDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(tree, id))
        } catch (e: SecurityException) {
            throw SyncFolderUnavailableException("The permission on the folder was revoked", e)
        }
        Unit
    }

    private companion object {
        val COLUMNS = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
    }
}
