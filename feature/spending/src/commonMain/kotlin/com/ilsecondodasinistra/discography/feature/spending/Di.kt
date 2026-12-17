package com.ilsecondodasinistra.discography.feature.spending

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** The ViewModels of this module (parameters of the assisted ones come from `parametersOf` at the call site). */
fun spendingModule() = module {
    viewModel { SpendingViewModel(get(), get(), get()) }
}
