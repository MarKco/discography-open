package com.ilsecondodasinistra.discography.core.model

import java.io.File

/**
 * Where record images live. Catalog paths (`images/...`) are inside the APK assets; the ones of
 * releases added from the app (`added/...`) are files under the app's files dir ([filesRoot],
 * set once by the Application).
 */
object CatalogImages {
    private const val ADDED_PREFIX = "added/"

    @Volatile
    var filesRoot: File? = null

    /** The folder with the bundled images and catalog (`images/...`), for platforms that don't have Android assets (the desktop). Null on Android. */
    @Volatile
    var catalogRoot: File? = null

    /** The file of a bundled image when the catalog is a folder on disk, null on Android (assets). */
    fun bundledFile(path: String): File? = if (isAdded(path) || ".." in path) null else catalogRoot?.let { File(it, path) }

    fun isAdded(path: String) = path.startsWith(ADDED_PREFIX) && ".." !in path

    /** The file of an added image, or null for a bundled one. */
    fun addedFile(path: String): File? = if (isAdded(path)) filesRoot?.let { File(it, path) } else null
}
