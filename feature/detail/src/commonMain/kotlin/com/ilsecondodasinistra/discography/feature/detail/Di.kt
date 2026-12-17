package com.ilsecondodasinistra.discography.feature.detail

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** The ViewModels of this module (parameters of the assisted ones come from `parametersOf` at the call site). */
fun detailModule() = module {
    viewModel { p -> DetailViewModel(p.get(), get(), get(), get()) }
    viewModel { p -> LyricsViewModel(p.get(), get(), get(), get(), get(), get()) }
    viewModel { p -> LyricsSearchViewModel(p.get(), get(), get()) }
}
