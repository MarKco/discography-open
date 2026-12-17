package com.ilsecondodasinistra.discography.core.database

import org.koin.dsl.module

/**
 * The DAOs and the change tracker. The databases themselves come from the platform's module (`androidDatabasesModule`,
 * `jvmDatabasesModule`): they need a `Context` or a folder.
 */
fun databaseDaosModule() = module {
    single { get<UserCatalogDatabase>().addedRecordDao() }
    single { get<UserCatalogDatabase>().deletedRecordDao() }
    single { get<UserCatalogDatabase>().shopDao() }
    single { get<UserCatalogDatabase>().purchaseDao() }
    single { get<UserCatalogDatabase>().marketSnapshotDao() }
    single { get<UserCatalogDatabase>().wishlistDao() }
    single { get<UserCatalogDatabase>().liveOverrideDao() }
    single { get<UserCatalogDatabase>().moodOverrideDao() }
    single { get<UserCatalogDatabase>().addedSongTextDao() }
    single { get<UserCatalogDatabase>().syncStateDao() }
    single { get<UserCatalogDatabase>().quizAnswerDao() }
    single { get<UserCatalogDatabase>().listeningPathDao() }
    single { get<ListeningDatabase>().listenDao() }
    single { get<LastfmDatabase>().lastfmDao() }
    single { get<LastfmDatabase>().moodDao() }
    single { get<DiscographyDatabase>().collectionDao() }
    single { UserDataChanges(get(), get()) }
}
