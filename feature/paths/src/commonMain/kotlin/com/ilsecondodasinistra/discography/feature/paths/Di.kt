package com.ilsecondodasinistra.discography.feature.paths

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** The ViewModels of this module. */
fun pathsModule() = module {
    viewModel { p -> PathViewModel(p[0], p[1], p[2], p[3], p[4], get(), get(), get(), get()) }
    viewModel { p -> RadarViewModel(p[0], get(), get(), get(), get()) }
    viewModel { PathsHomeViewModel(get(), get(), get(), get(), get()) }
    viewModel { PathNextViewModel(get(), get(), get()) }
}
