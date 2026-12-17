package com.ilsecondodasinistra.discography.core.data

import android.content.Context
import com.ilsecondodasinistra.discography.core.data.recognition.AndroidAudioCapture
import com.ilsecondodasinistra.discography.core.data.recognition.AudioCapture
import com.ilsecondodasinistra.discography.core.data.sync.SyncWork
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

/** What the data layer needs from Android: Context, assets, WorkManager, SAF, notifications, Bitmap. */
fun androidDataModule() = module {
    single<AppDataStores> { get<Context>().appDataStores() }
    singleOf(::AssetsCatalog) bind CatalogAssets::class
    singleOf(::SafFolderOpener) bind SyncFolderOpener::class
    singleOf(::AndroidDeviceModel) bind DeviceModel::class
    singleOf(::BitmapImageTranscoder) bind ImageTranscoder::class
    singleOf(::WorkManagerBackgroundWork) bind BackgroundWork::class
    singleOf(::SyncWork) bind PeriodicSync::class
    singleOf(::AndroidUpdateNotifier) bind UpdateNotifier::class
    singleOf(::AndroidAudioCapture) bind AudioCapture::class
}
