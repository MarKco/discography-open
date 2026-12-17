package com.ilsecondodasinistra.discography

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * The app-wide ViewModels (turntable, wishlist, purchases, live corrections, credit lookup) shared by Android and the desktop.
 * The notification refresher is optional: only Android binds one.
 */
fun sharedAppModule() = module {
    viewModel { CreditLookupViewModel(get()) }
    viewModel { LiveViewModel(get()) }
    viewModel { MoodViewModel(get(), get()) }
    viewModel { NowPlayingViewModel(get(), getOrNull(), get(), get(), get(), get()) }
    viewModel { PurchasesViewModel(get(), get()) }
    viewModel { RecognitionViewModel(get(), get(), get(), get()) }
    viewModel { WishlistViewModel(get(), get()) }
    viewModel { params -> TimelineViewModel(params.get(), get(), get(), get(), get(), get()) }
}
