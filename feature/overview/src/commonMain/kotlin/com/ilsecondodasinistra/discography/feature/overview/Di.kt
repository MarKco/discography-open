package com.ilsecondodasinistra.discography.feature.overview

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** The ViewModels of this module (parameters of the assisted ones come from `parametersOf` at the call site). */
fun overviewModule() = module {
    viewModel { OverviewViewModel(get(), get(), get(), get()) }
}
