package com.ilsecondodasinistra.discography.feature.listeningstats

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** The ViewModels of this module (parameters of the assisted ones come from `parametersOf` at the call site). */
fun listeningstatsModule() = module {
    viewModel { p -> ListeningHistoryViewModel(p.getOrNull(), get(), get(), get()) }
    viewModel { ListeningStatsViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { RecognitionHistoryViewModel(get()) }
    viewModel { p -> VinylStoryViewModel(p.get(), get(), get(), get(), get(), get(), get()) }
    viewModel { TrendViewModel(get(), get(), get(), get(), get()) }
}
