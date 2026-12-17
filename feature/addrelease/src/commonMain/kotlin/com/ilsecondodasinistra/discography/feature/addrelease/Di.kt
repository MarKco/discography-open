package com.ilsecondodasinistra.discography.feature.addrelease

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** The ViewModels of this module (parameters of the assisted ones come from `parametersOf` at the call site). */
fun addreleaseModule() = module {
    viewModel { p -> AddReleaseViewModel(p.getOrNull(), get()) }
}
