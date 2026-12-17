package com.ilsecondodasinistra.discography.core.database

import androidx.room.Room
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** The four databases in the app's data directory (framework SQLite, as always: installed apps keep their files). */
fun androidDatabasesModule() = module {
    single { Room.databaseBuilder<DiscographyDatabase>(androidContext(), "discography.db").configureCatalog().build() }
    single { Room.databaseBuilder<ListeningDatabase>(androidContext(), LISTENING_DB).configureListening().build() }
    single { Room.databaseBuilder<UserCatalogDatabase>(androidContext(), ADDED_DB).configureUserCatalog().build() }
    single { Room.databaseBuilder<LastfmDatabase>(androidContext(), LASTFM_DB).configureLastfm().build() }
}
