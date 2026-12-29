package com.ilsecondodasinistra.discography.feature.collection

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** The ViewModels of this module (parameters of the assisted ones come from `parametersOf` at the call site). */
fun collectionModule() = module {
    viewModel { CollectionViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { p -> WallViewModel(p.get(), get(), get()) }
    viewModel { WishlistListViewModel(get(), get(), get()) }
}
