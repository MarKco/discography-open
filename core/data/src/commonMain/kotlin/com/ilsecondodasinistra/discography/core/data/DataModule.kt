package com.ilsecondodasinistra.discography.core.data

import com.ilsecondodasinistra.discography.core.data.backup.ListeningBackupManager
import com.ilsecondodasinistra.discography.core.data.discogs.AddedImageStore
import com.ilsecondodasinistra.discography.core.data.recognition.RecognitionHistory
import com.ilsecondodasinistra.discography.core.data.recognition.SongRecognizer
import com.ilsecondodasinistra.shazam.ShazamClient
import com.ilsecondodasinistra.discography.core.data.discogs.DiscogsApi
import com.ilsecondodasinistra.discography.core.data.discogs.MusicBrainzApi
import com.ilsecondodasinistra.discography.core.data.discogs.ReleaseAdder
import com.ilsecondodasinistra.discography.core.data.discogs.ReleaseFetcher
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmApi
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmAutoUpdate
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmManager
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmStats
import com.ilsecondodasinistra.discography.core.data.lastfm.LastfmSync
import com.ilsecondodasinistra.discography.core.data.moods.MoodManager
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingController
import com.ilsecondodasinistra.discography.core.data.listening.NowPlayingListener
import com.ilsecondodasinistra.discography.core.data.listening.RoomListeningRepository
import com.ilsecondodasinistra.discography.core.data.sync.AddedSyncSource
import com.ilsecondodasinistra.discography.core.data.sync.DeviceSettings
import com.ilsecondodasinistra.discography.core.data.sync.ListenSyncSource
import com.ilsecondodasinistra.discography.core.data.sync.LiveOverrideSyncSource
import com.ilsecondodasinistra.discography.core.data.sync.MoodOverrideSyncSource
import com.ilsecondodasinistra.discography.core.data.sync.PathSyncSource
import com.ilsecondodasinistra.discography.core.data.sync.MarketSyncSource
import com.ilsecondodasinistra.discography.core.data.sync.PurchaseSyncSource
import com.ilsecondodasinistra.discography.core.data.sync.QuizSyncSource
import com.ilsecondodasinistra.discography.core.data.sync.RemovedSyncSource
import com.ilsecondodasinistra.discography.core.data.sync.SettingsSyncSource
import com.ilsecondodasinistra.discography.core.data.sync.SyncController
import com.ilsecondodasinistra.discography.core.data.sync.SyncManager
import com.ilsecondodasinistra.discography.core.data.sync.SyncSettingsRepository
import com.ilsecondodasinistra.discography.core.data.sync.WishlistSyncSource
import com.ilsecondodasinistra.discography.core.data.songtexts.AddedSongTexts
import com.ilsecondodasinistra.discography.core.data.songtexts.TranslationFinder
import com.ilsecondodasinistra.discography.core.data.songtexts.TranslationLog
import com.ilsecondodasinistra.discography.core.data.songtexts.SongTextsFetcher
import com.ilsecondodasinistra.discography.core.data.songtexts.SongTextsHttp
import com.ilsecondodasinistra.discography.core.data.paths.PathRepository
import com.ilsecondodasinistra.discography.core.data.paths.PathService
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * The data layer. What needs the platform (`AppDataStores`, `CatalogAssets`, `BackgroundWork`, `SyncFolderOpener`, `PeriodicSync`, `DeviceModel`,
 * `ImageTranscoder`, `UpdateNotifier`) and the databases (see `databaseDaosModule`) come from the platform's modules.
 * Listeners of "Metti su" are any definitions bound to [NowPlayingListener] (none is fine).
 */
fun dataModule() = module {
    singleOf(::OfflineCollectionRepository) bind CollectionRepository::class
    singleOf(::DataStoreUserPreferencesRepository) bind UserPreferencesRepository::class
    singleOf(::RoomListeningRepository) bind ListeningRepository::class
    singleOf(::AddedRecordsRepository)
    singleOf(::CatalogSeeder)
    singleOf(::LiveOverrideRepository)
    singleOf(::LyricsRepository)
    singleOf(::NotesRepository)
    singleOf(::TranslationRepository)
    singleOf(::MarketRepository)
    singleOf(::PurchaseRepository)
    singleOf(::QuizRepository)
    singleOf(::PathRepository)
    singleOf(::PathService)
    singleOf(::WishlistRepository)
    singleOf(::ListeningBackupManager)
    singleOf(::AddedRecordsMaintenance)
    singleOf(::BookTranslations)
    singleOf(::TranslationFinder)
    singleOf(::AddedSongTexts)
    singleOf(::SongTextsFetcher)
    singleOf(::SongTextsHttp)

    singleOf(::DiscogsApi)
    singleOf(::MusicBrainzApi)
    singleOf(::ReleaseFetcher)
    singleOf(::AddedImageStore)
    singleOf(::ReleaseAdder)

    single<Set<NowPlayingListener>> { getAll<NowPlayingListener>().toSet() }
    singleOf(::NowPlayingController)
    single { LastfmApi() }
    single { LastfmSync(get(), get<LastfmApi>()) }
    singleOf(::LastfmStats)
    singleOf(::LastfmManager)
    single { MoodManager(get(), get(), get(), get()) }
    singleOf(::LastfmAutoUpdate)
    single { ShazamClient() }
    single { SongRecognizer(get(), get(), get()) }
    single { RecognitionHistory(get()) }
    single { CoverToneRepository(get()) }
    singleOf(::TranslationLog)

    singleOf(::SyncSettingsRepository)
    singleOf(::DeviceSettings)
    singleOf(::SyncManager)
    singleOf(::SyncController)
    singleOf(::AddedSyncSource)
    singleOf(::RemovedSyncSource)
    singleOf(::PurchaseSyncSource)
    singleOf(::ListenSyncSource)
    singleOf(::WishlistSyncSource)
    singleOf(::LiveOverrideSyncSource)
    singleOf(::MoodOverrideSyncSource)
    singleOf(::QuizSyncSource)
    singleOf(::PathSyncSource)
    singleOf(::MarketSyncSource)
    singleOf(::SettingsSyncSource)
}
