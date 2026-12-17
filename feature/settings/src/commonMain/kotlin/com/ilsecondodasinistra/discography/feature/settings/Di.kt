package com.ilsecondodasinistra.discography.feature.settings

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** The ViewModels of this module (parameters of the assisted ones come from `parametersOf` at the call site). */
fun settingsModule() = module {
    viewModel { p -> SettingsViewModel(p.getOrNull(), get(), get(), get(), get(), get(), get(), getOrNull(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
}
