package com.ilsecondodasinistra.discography.desktop

import com.ilsecondodasinistra.discography.core.catalog.CatalogBundle
import com.ilsecondodasinistra.discography.core.catalog.CollectionId
import java.io.File
import java.util.Properties
import kotlinx.serialization.json.Json

/**
 * Where the desktop app keeps what. The data of each **collection** (databases, settings, images of added records, window) has a folder of its own,
 * so opening another collection's catalog (yours, a friend's) never mixes listens, purchases or added records:
 * `~/.discography/<collection>/`, with `<collection>` = the name in `<catalog>/collection.txt`, or else a short fingerprint of the catalog (its oldest record).
 *
 * Overrides: `DISCOGRAPHY_HOME` (the root instead of `~/.discography`), `DISCOGRAPHY_DATA` (one data folder, no collections), `DISCOGRAPHY_CATALOG`.
 */
object Locations {
    /** The root, `~/.discography`: the catalog link and one folder per collection live here. */
    val root: File = File(System.getenv("DISCOGRAPHY_HOME") ?: (System.getProperty("user.home") + "/.discography"))

    /** The catalog: the environment, the repository's (when run from it), or `<root>/catalog` (a copy or a link, for an installed app). */
    val catalog: File = run {
        System.getenv("DISCOGRAPHY_CATALOG")?.let { return@run File(it) }
        val repo = File("core/data/src/main/assets/catalog")
        if (File(repo, "catalog.json").isFile) repo else File(root, "catalog")
    }

    /** The data folder of the collection whose catalog is [catalog]; the flat layout of older versions is adopted by the first collection opened. */
    val data: File by lazy {
        System.getenv("DISCOGRAPHY_DATA")?.let { return@lazy File(it) }
        val name = collectionName(catalog) ?: return@lazy File(root, "default")
        val dir = File(root, name)
        adoptFlatLayout(dir)
        dir
    }

    /** Data a version before collections wrote straight in the root: it belongs to the first collection that opens, moved there once. */
    private fun adoptFlatLayout(target: File) {
        if (target.exists() || !File(root, "db").isDirectory) return
        target.mkdirs()
        for (item in listOf("db", "prefs", "files", "window.properties")) {
            File(root, item).takeIf { it.exists() }?.renameTo(File(target, item))
        }
    }

    /** `collection.txt`, else a fingerprint; null when there is no catalog (the app then explains it). */
    fun collectionName(catalog: File): String? {
        val json = File(catalog, "catalog.json")
        if (!json.isFile) return null
        File(catalog, "collection.txt").takeIf { it.isFile }?.readText()?.trim()?.let(::safe)?.takeIf { it.isNotEmpty() }?.let { return it }
        return fingerprint(json)
    }

    private fun safe(name: String) = name.replace(Regex("[^A-Za-z0-9._-]"), "_")

    /** The oldest record added (release + date added) hashed: the same across rebuilds and new records, different for another person's collection. Cached by file size and date. */
    private fun fingerprint(json: File): String {
        val cacheFile = File(root, "fingerprints.properties")
        val cache = Properties().apply { runCatching { cacheFile.inputStream().use(::load) } }
        val key = "${json.absolutePath}|${json.length()}|${json.lastModified()}"
        cache.getProperty(key)?.let { return it }
        val bundle = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogBundle>(json.readText())
        val name = "c-" + CollectionId.of(bundle.records)
        cache.setProperty(key, name)
        runCatching { root.mkdirs(); cacheFile.outputStream().use { cache.store(it, null) } }
        return name
    }
}
