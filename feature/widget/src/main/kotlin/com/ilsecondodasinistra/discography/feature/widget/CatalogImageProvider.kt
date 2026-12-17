package com.ilsecondodasinistra.discography.feature.widget

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException

/**
 * Serves the catalog images, bundled or added from the app (read-only) to the launcher, so widgets pass a URI
 * instead of bitmaps (RemoteViews have a strict memory budget for bitmaps).
 */
class CatalogImageProvider : ContentProvider() {

    override fun onCreate() = true

    override fun openAssetFile(uri: Uri, mode: String): AssetFileDescriptor {
        if (mode != "r") throw SecurityException("Read-only")
        val context = context ?: throw FileNotFoundException(uri.toString())
        val path = uri.path?.trimStart('/').orEmpty()
        if (".." in path) throw FileNotFoundException(path)
        if (path.startsWith("added/")) {
            val file = File(context.filesDir, path).takeIf { it.isFile } ?: throw FileNotFoundException(path)
            return AssetFileDescriptor(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY), 0, file.length())
        }
        if (!path.startsWith("images/")) throw FileNotFoundException(path)
        return context.assets.openFd("catalog/$path")
    }

    override fun getType(uri: Uri) = "image/webp"
    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0

    companion object {
        fun uri(context: Context, path: String): Uri =
            Uri.parse("content://${context.packageName}.catalogimages/$path")
    }
}
