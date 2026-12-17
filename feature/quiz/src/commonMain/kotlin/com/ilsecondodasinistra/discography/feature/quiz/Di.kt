package com.ilsecondodasinistra.discography.feature.quiz

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** The ViewModels of this module (parameters of the assisted ones come from `parametersOf` at the call site). */
fun quizModule() = module {
    single { QuizDataLoader(get(), get(), get(), get(), get()) }
    viewModel { QuizHistoryViewModel(get(), get(), get()) }
    viewModel { QuizSettingsViewModel(get()) }
    viewModel { QuizViewModel(get(), get(), get(), get()) }
}
