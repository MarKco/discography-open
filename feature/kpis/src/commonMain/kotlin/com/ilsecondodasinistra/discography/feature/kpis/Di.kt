package com.ilsecondodasinistra.discography.feature.kpis

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** The ViewModels of this module (parameters of the assisted ones come from `parametersOf` at the call site). */
fun kpisModule() = module {
    viewModel { KpisViewModel(get()) }
}
