package com.ilsecondodasinistra.discography.feature.separation

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** The ViewModels of this module (parameters of the assisted ones come from `parametersOf` at the call site). */
fun separationModule() = module {
    viewModel { p -> SeparationViewModel(p.get(), get(), get()) }
}
