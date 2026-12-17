package com.ilsecondodasinistra.discography.feature.artist

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** The ViewModels of this module (parameters of the assisted ones come from `parametersOf` at the call site). */
fun artistModule() = module {
    viewModel { p -> ArtistViewModel(p.get(), get(), get(), get(), get()) }
}
