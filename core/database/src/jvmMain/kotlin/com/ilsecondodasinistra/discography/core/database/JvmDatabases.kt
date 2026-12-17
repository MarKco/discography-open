package com.ilsecondodasinistra.discography.core.database

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import java.io.File
import kotlinx.coroutines.Dispatchers

/** Desktop: the four databases live in one folder, with the same file names as on Android. */
class JvmDatabases(private val folder: File) {
    init { folder.mkdirs() }

    private fun path(name: String) = File(folder, name).absolutePath

    fun catalog(): DiscographyDatabase = Room.databaseBuilder<DiscographyDatabase>(path("discography.db"))
        .configureCatalog().setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()

    fun listening(): ListeningDatabase = Room.databaseBuilder<ListeningDatabase>(path(LISTENING_DB))
        .configureListening().setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()

    fun userCatalog(): UserCatalogDatabase = Room.databaseBuilder<UserCatalogDatabase>(path(ADDED_DB))
        .configureUserCatalog().setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()

    fun lastfm(): LastfmDatabase = Room.databaseBuilder<LastfmDatabase>(path(LASTFM_DB))
        .configureLastfm().setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()
}

/** The four databases in [folder] (desktop). */
fun jvmDatabasesModule(folder: File) = org.koin.dsl.module {
    val databases = JvmDatabases(folder)
    single { databases.catalog() }
    single { databases.listening() }
    single { databases.userCatalog() }
    single { databases.lastfm() }
}
